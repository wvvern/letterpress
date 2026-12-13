import contextlib
import unittest

from tools.harness import protocol, rundir, script
from tools.harness.script import compose
from tools.report import ToolError
from tools.tests.fixtures import FABRIC_1_16_5, FABRIC_1_20_1, FABRIC_26_3, FORGE_1_17_1, LEGACY_1_8_9, LEGACY_1_12_2, temp_dir

NEWEST = FABRIC_26_3
BEFORE_TEXT_NAMES = FABRIC_1_20_1
BEFORE_NEW_GROUND = FORGE_1_17_1
NAMED = 'run summon armor_stand 0.5 4 -1.5 {CustomName:"A name tag",CustomNameVisible:1b}'
SHOTS = script.suite_file("shots")
BOOT = script.suite_file("boot")
OPEN_WORLD = f"{protocol.WORLD} {rundir.TEST_WORLD}"


class ComposeTest(unittest.TestCase):
    def test_the_newest_version_runs_the_lines_as_they_are(self):
        lines = ["# a comment", "run setblock 8 -60 -4 smooth_stone", NAMED, "ui realclick Copy", "run tp @p ~ ~ ~ 90 0", "wait 5"]
        self.assertEqual(lines, compose(lines, NEWEST))

    def test_the_hook_counters_are_logged_before_each_quit(self):
        self.assertEqual(["wait 5", "hooks", "quit"], compose(["wait 5", "quit"], NEWEST))
        self.assertEqual(["hooks", "quit "], compose(["quit "], LEGACY_1_8_9))

    def test_a_line_of_one_build_runs_only_there(self):
        lines = ["modern: key F6", "legacy: key F9", "key A"]
        self.assertEqual(["key F6", "key A"], compose(lines, NEWEST))
        self.assertEqual(["key F9", "key A"], compose(lines, LEGACY_1_8_9))

    def test_a_line_with_several_prefixes_runs_where_all_of_them_hold(self):
        lines = [">=1.17: <1.20: key A", "forge: key B", "modern: fabric: >=26.3: key C"]
        self.assertEqual(["key A", "key B"], compose(lines, FORGE_1_17_1))
        self.assertEqual(["key C"], compose(lines, NEWEST))
        self.assertEqual(["key B"], compose(lines, LEGACY_1_8_9))

    def test_a_legacy_target_clicks_with_no_real_click(self):
        self.assertEqual(["ui click + Add font"], compose(["ui realclick + Add font"], LEGACY_1_12_2))

    def test_the_name_of_an_entity_is_json_before_1_21_5(self):
        quoted = "run summon armor_stand 0.5 4 -1.5 {CustomName:'\"A name tag\"',CustomNameVisible:1b}"
        self.assertEqual([quoted], compose([NAMED], BEFORE_TEXT_NAMES))
        self.assertEqual([NAMED], compose([NAMED], LEGACY_1_8_9))
        self.assertEqual(['type CustomName:"x"'], compose(['type CustomName:"x"'], BEFORE_TEXT_NAMES))

    def test_a_quote_inside_the_json_name_of_an_entity_is_escaped(self):
        self.assertEqual(
            ["""run summon pig ~ ~ ~ {CustomName:'"The player\\'s tag"'}"""],
            compose(["""run summon pig ~ ~ ~ {CustomName:"The player's tag"}"""], BEFORE_TEXT_NAMES),
        )
        self.assertEqual(
            ["""run summon pig ~ ~ ~ {CustomName:'"Say \\\\"hi\\\\""',NoAI:1b}"""],
            compose(["""run summon pig ~ ~ ~ {CustomName:"Say \\"hi\\"",NoAI:1b}"""], BEFORE_TEXT_NAMES),
        )

    def test_the_scene_moves_up_before_1_18(self):
        self.assertEqual(
            [
                "run fill -8 3 -8 8 4 8 stone hollow",
                "run setblock 7 4.5 -6 glowstone",
                "run tp @p 0.5 4 0.5 180 0",
                "run summon cow 2 4 -3 {NoAI:1b}",
                "run setblock 0 64 0 stone",
                "run time set 6000",
            ],
            compose(
                [
                    "run fill -8 -61 -8 8 -60 8 stone hollow",
                    "run setblock 7 -59.5 -6 glowstone",
                    "run tp @p 0.5 -60 0.5 180 0",
                    "run summon cow 2 -60 -3 {NoAI:1b}",
                    "run setblock 0 64 0 stone",
                    "run time set 6000",
                ],
                BEFORE_NEW_GROUND,
            ),
        )

    def test_a_tp_that_keeps_the_place_starts_from_the_player_before_1_18(self):
        self.assertEqual(["run execute as @p at @p run tp @p ~ ~ ~ 90 0"], compose(["run tp @p ~ ~ ~ 90 0"], BEFORE_NEW_GROUND))
        for target in (NEWEST, LEGACY_1_8_9):
            self.assertEqual(["run tp @p ~ ~ ~ 90 0"], compose(["run tp @p ~ ~ ~ 90 0"], target), target.name)

    def test_1_12_names_an_entity_by_its_id_and_has_no_achievements(self):
        lines = ["run achievement give * @p", "run summon Sheep 2 4 -3", "run kill @e[type=!Player]"]
        self.assertEqual(["run summon minecraft:sheep 2 4 -3", "run kill @e[type=!player]"], compose(lines, LEGACY_1_12_2))
        self.assertEqual(lines, compose(lines, LEGACY_1_8_9))

    def test_1_12_names_an_entity_of_two_words_with_an_underscore(self):
        lines = ["run summon ArmorStand 2 4 -3 {Rotation:[180f,0f]}", "run kill @e[type=ArmorStand]"]
        self.assertEqual(
            ["run summon minecraft:armor_stand 2 4 -3 {Rotation:[180f,0f]}", "run kill @e[type=armor_stand]"],
            compose(lines, LEGACY_1_12_2),
        )


class SuiteFileTest(unittest.TestCase):
    def test_each_target_has_a_scene(self):
        for target in (NEWEST, LEGACY_1_8_9):
            self.assertTrue(script.scene_file(target).is_file())

    def test_a_suite_has_its_name_with_or_without_the_file_type(self):
        self.assertEqual(SHOTS, script.suite_file("shots.txt"))
        self.assertEqual("shots", SHOTS.stem)

    def test_a_suite_of_ones_own_is_the_path_of_a_text_file(self):
        mine = temp_dir(self) / "mine.txt"
        mine.write_text("wait 5\nscene\nquit\n")
        self.assertEqual(mine.resolve(), script.suite_file(str(mine)))
        commands = script.commands_of(mine, NEWEST)
        self.assertEqual(("wait 5", ["hooks", "quit"]), (commands[0], commands[-2:]))
        self.assertIn(OPEN_WORLD, commands)

    def test_a_path_in_the_current_folder_is_a_suite_of_ones_own(self):
        folder = temp_dir(self)
        (folder / "shots.txt").write_text("quit\n")
        with contextlib.chdir(folder):
            self.assertEqual((folder / "shots.txt").resolve(), script.suite_file("./shots.txt"))
            self.assertEqual(SHOTS, script.suite_file("shots.txt"))
            with self.assertRaisesRegex(ToolError, "no suite file ./boot.txt"):
                script.suite_file("./boot.txt")

    def test_an_unknown_suite_is_an_error(self):
        for name in ("no-such-suite", "folder/no-such-suite.txt"):
            with self.assertRaises(ToolError, msg=name):
                script.suite_file(name)


class SuitesTest(unittest.TestCase):
    def test_the_scene_line_is_the_scene_of_the_build(self):
        self.assertIn("run fill -3 -61 -3 3 -56 3 smooth_stone hollow", script.commands_of(SHOTS, NEWEST))
        self.assertIn("run fill -3 3 -3 3 8 3 smooth_stone hollow", script.commands_of(SHOTS, FABRIC_1_16_5))
        self.assertIn("run fill -3 3 -3 3 8 3 minecraft:stone 0 hollow", script.commands_of(SHOTS, LEGACY_1_8_9))
        for target in (NEWEST, LEGACY_1_12_2):
            self.assertNotIn(script.SCENE, script.commands_of(SHOTS, target))
            self.assertEqual(1, script.commands_of(SHOTS, target).count("waitworld"))

    def test_a_scene_line_of_the_other_build_is_no_scene(self):
        lines = ["legacy: scene", "modern: wait 5"]
        self.assertEqual(["wait 5"], compose(script.with_scene(lines, NEWEST), NEWEST))
        self.assertIn(OPEN_WORLD, compose(script.with_scene(lines, LEGACY_1_8_9), LEGACY_1_8_9))

    def test_the_scenes_open_the_world_that_each_run_deletes(self):
        for target in (NEWEST, LEGACY_1_8_9):
            self.assertIn(OPEN_WORLD, script.commands_of(script.scene_file(target), target))

    def test_the_title_screen_of_shots_comes_before_the_world(self):
        commands = script.commands_of(SHOTS, NEWEST)
        self.assertLess(commands.index("screenshot 02-title-font"), commands.index(OPEN_WORLD))
        self.assertLess(commands.index(OPEN_WORLD), commands.index("screenshot 04-chat"))

    def test_the_boot_suite_opens_no_world_and_needs_no_font(self):
        commands = script.commands_of(BOOT, NEWEST)
        self.assertFalse([line for line in commands if line.split()[0] in ("world", "waitworld", "run", "font", "waitfonts", "framechanged")])
        self.assertEqual(["hooks", "quit"], commands[-2:])

    def test_a_scene_holds_the_whole_run_only_through_a_suite(self):
        for target in (NEWEST, LEGACY_1_8_9):
            self.assertNotIn("quit", script.commands_of(script.scene_file(target), target))

    def test_each_suite_composes_for_each_build_and_is_ascii(self):
        for suite in script.SUITES.glob("*.txt"):
            self.assertTrue(suite.read_bytes().isascii(), suite.name)
            for target in (NEWEST, BEFORE_NEW_GROUND, LEGACY_1_12_2):
                commands = script.commands_of(suite, target)
                self.assertFalse([line for line in commands if script.TARGET_PREFIX.match(line)], suite.name)


class WaitTicksTest(unittest.TestCase):
    def test_only_fixed_waits_count(self):
        self.assertEqual(260, script.wait_ticks(["wait 60", "waitfonts", "wait 200", "run say wait 5", "wait"]))

    def test_the_waits_of_the_scene_count_for_a_suite_that_has_it(self):
        self.assertGreater(script.wait_ticks(script.commands_of(SHOTS, NEWEST)), script.wait_ticks(script.commands_of(BOOT, NEWEST)))
