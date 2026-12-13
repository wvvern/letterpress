import unittest
from dataclasses import replace

from tools.harness import protocol, script, verdict
from tools.harness.verdict import Evidence, Expectations, judge
from tools.tests.fixtures import FABRIC_1_21_8, FABRIC_1_21_10, FABRIC_26_3, LEGACY_1_8_9, NEOFORGE_26_3

SIZE = protocol.WINDOW_SIZE
GOOD = Evidence(
    harness_log=[
        "> screenshot 01-title",
        "saved 01-title.png",
        "> framechanged title-font",
        "framechanged title-font: 4.25% of the pixels changed (limit 0.50%)",
        "> framesame title-still",
        "framesame title-still: 0.00% of the pixels changed (limit 0.50%)",
        "> hooks",
        "hooks: mouseGrab=2 provider=1807 space=12",
        "> quit",
    ],
    game_log="[main] Letterpress ready on Fabric 26.3\n",
    taken_commands=["wait 60", "screenshot 01-title", "keepframe", "framechanged title-font", "framesame title-still", "hooks", "quit"],
    image_sizes={"01-title.png": SIZE},
    has_config=True,
)
EXPECTED = Expectations(hooks=("provider", "space"))


def with_log(*lines: str) -> Evidence:
    return replace(GOOD, harness_log=[*GOOD.harness_log, *lines])


class JudgeTest(unittest.TestCase):
    def test_a_good_run_passes(self):
        self.assertEqual([], judge(GOOD, EXPECTED))

    def test_a_run_that_left_nothing_fails_for_each_missing_part(self):
        empty = Evidence(harness_log=[], game_log="", taken_commands=[], image_sizes={}, has_config=False)
        self.assertEqual(
            [
                "the run folder does not have config/letterpress/config.json",
                "the game did not get to quit",
                "the game log does not have 'Letterpress ready'",
                "the harness log does not have a hooks line",
            ],
            judge(empty, EXPECTED),
        )

    def test_an_error_line_fails(self):
        failures = judge(with_log("! unknown command: fnt", "! waitfonts: the fonts did not load in 600 ticks"), EXPECTED)
        self.assertEqual(["harness error: ! unknown command: fnt", "harness error: ! waitfonts: the fonts did not load in 600 ticks"], failures)

    def test_a_hook_that_did_not_run_fails(self):
        log = [line.replace("provider=1807", "provider=0") for line in GOOD.harness_log]
        failures = judge(replace(GOOD, harness_log=log), EXPECTED)
        self.assertEqual(1, len(failures))
        self.assertTrue(failures[0].startswith("the hook provider did not run: hooks:"), failures[0])

    def test_a_hook_that_the_line_does_not_have_fails(self):
        failures = judge(GOOD, replace(EXPECTED, hooks=("provider", "legacy_width")))
        self.assertEqual(["the hook legacy_width did not run: hooks: mouseGrab=2 provider=1807 space=12"], failures)

    def test_a_run_with_no_required_hook_still_needs_its_hooks_line(self):
        log = [line for line in GOOD.harness_log if not line.startswith("hooks:")]
        self.assertEqual([], judge(replace(GOOD, harness_log=[*log, "hooks: mouseGrab=0"]), Expectations(hooks=())))
        self.assertEqual(["the harness log does not have a hooks line"], judge(replace(GOOD, harness_log=log), Expectations(hooks=())))

    def test_a_death_message_fails_and_command_feedback_does_not(self):
        chat = (
            "[Client thread/INFO]: [CHAT] Player187 fell out of the world\n[CHAT] [Server: Teleported Player655 to 0.5, -60, 4.5]\n"
            "[CHAT] Dev has made the advancement [Acquire Hardware]\n[CHAT] Player484 has just earned the achievement [Taking Inventory]\n"
            "[CHAT] [Server] A line of the say command\n[CHAT] The quick brown fox jumps over the lazy dog 0123456789\n"
        )
        failures = judge(replace(GOOD, game_log=GOOD.game_log + chat), EXPECTED)
        self.assertEqual(["the player died: Player187 fell out of the world"], failures)

    def test_a_command_that_the_game_cannot_parse_fails(self):
        rejected = "[Server thread/INFO]: Incorrect argument for command\n[Server thread/INFO]: ...doFireTick false<--[HERE]\n"
        self.assertEqual(
            ["the game rejected a command: [Server thread/INFO]: ...doFireTick false<--[HERE]"],
            judge(replace(GOOD, game_log=GOOD.game_log + rejected), EXPECTED),
        )

    def test_a_command_that_a_legacy_game_cannot_parse_fails(self):
        answers = (
            "Unknown command. Try /help for a list of commands",
            "Usage: /tp [target player] <destination player> OR /tp [target player] <x> <y> <z> [<yaw> <pitch>]",
            "Invalid command syntax",
            "'north' is not a valid number",
            "'maybe' is not true or false",
        )
        for answer in answers:
            game = GOOD.game_log + f"[Client thread/INFO]: [CHAT] {answer}\n"
            self.assertEqual([f"the game rejected a command: {answer}"], judge(replace(GOOD, game_log=game), EXPECTED))

    def test_a_command_that_changes_nothing_passes(self):
        feedback = (
            "[Server thread/INFO]: No entity was found\n[Server thread/INFO]: No blocks were filled\n"
            "[Client thread/INFO]: [CHAT] Selector '@e[type=!player]' found nothing\n[CHAT] <Player7> Usage: /tp is a command\n"
        )
        self.assertEqual([], judge(replace(GOOD, game_log=GOOD.game_log + feedback), EXPECTED))

    def test_missing_and_small_images_fail(self):
        self.assertEqual(["no image for: screenshot 01-title"], judge(replace(GOOD, image_sizes={}), EXPECTED))
        self.assertEqual(
            ["01-title.png is 854 x 480, expected 1600 x 900"],
            judge(replace(GOOD, image_sizes={"01-title.png": (854, 480)}), EXPECTED),
        )
        self.assertEqual(
            ["01-title.png is not a PNG, expected 1600 x 900"],
            judge(replace(GOOD, image_sizes={"01-title.png": None}), EXPECTED),
        )

    def test_an_image_that_no_command_asked_for_is_not_judged(self):
        self.assertEqual([], judge(replace(GOOD, image_sizes=GOOD.image_sizes | {"left-over.png": (10, 10)}), EXPECTED))

    def test_a_frame_compare_with_no_result_fails(self):
        commands = [*GOOD.taken_commands, "framechanged mod-off", "framesame again"]
        self.assertEqual(
            ["2 framechanged commands gave only 1 results", "2 framesame commands gave only 1 results"],
            judge(replace(GOOD, taken_commands=commands), EXPECTED),
        )

    def test_a_frame_that_did_not_change_fails_once_as_an_error(self):
        line = "! framechanged title-font: 0.00% of the pixels changed (limit 0.50%): the frame did not change"
        log = [line if entry.startswith("framechanged ") else entry for entry in GOOD.harness_log]
        self.assertEqual([f"harness error: {line}"], judge(replace(GOOD, harness_log=log), EXPECTED))

    def test_a_forced_backend_must_be_the_one_that_runs(self):
        expected = replace(EXPECTED, backend="vulkan")
        self.assertEqual(["the game log does not have 'Using graphics backend vulkan'"], judge(GOOD, expected))
        self.assertEqual([], judge(replace(GOOD, game_log=GOOD.game_log + "Using graphics backend Vulkan\n"), expected))

    def test_quilt_must_show_its_version_and_the_release_jar(self):
        quilt_jar_run = replace(EXPECTED, quilt_loader=True, release_jar=True)
        self.assertEqual(
            [
                "the game log does not have the Quilt Loader version line",
                "the mod table of the game log does not have the release jar of Letterpress",
            ],
            judge(GOOD, quilt_jar_run),
        )
        for path in ("<mods>\\letterpress-fabric-0.6.2+26.3.jar", "<mods>/letterpress-fabric-0.6.2+26.3.jar"):
            game = GOOD.game_log + f"Loading Minecraft 26.3 with Quilt Loader 0.30.2\n| letterpress | {path} |\n"
            self.assertEqual([], judge(replace(GOOD, game_log=game), quilt_jar_run), path)
        quilt_dev_game = replace(GOOD, game_log=GOOD.game_log + "with Quilt Loader 0.30.2\n")
        self.assertEqual([], judge(quilt_dev_game, replace(EXPECTED, quilt_loader=True)))


class RequiredHooksTest(unittest.TestCase):
    def test_a_run_with_no_world_and_no_font_needs_the_hooks_of_each_start(self):
        boot = ["wait 100", "settings open", "hooks", "quit"]
        self.assertEqual(("provider", "select"), verdict.required_hooks(FABRIC_26_3, boot))
        self.assertEqual(("provider", "select"), verdict.required_hooks(NEOFORGE_26_3, boot))
        self.assertEqual(("provider", "select"), verdict.required_hooks(FABRIC_1_21_10, boot))

    def test_an_older_modern_target_needs_its_provider_and_with_a_font_its_glyphs(self):
        self.assertEqual(("provider", "shadow"), verdict.required_hooks(FABRIC_1_21_8, ["wait 100", "quit"]))
        self.assertEqual(("provider", "glyph", "shadow"), verdict.required_hooks(FABRIC_1_21_8, ["wait 100", "font auto", "quit"]))

    def test_a_legacy_run_needs_its_text_hooks_only_when_it_loads_a_font(self):
        state = ("blend_on", "blend_off", "alpha_func")
        self.assertEqual(state, verdict.required_hooks(LEGACY_1_8_9, ["wait 100", "settings open", "quit"]))
        for load in ("font auto", "layer DejaVu Sans"):
            self.assertEqual((*state, "legacy_draw", "legacy_width"), verdict.required_hooks(LEGACY_1_8_9, ["wait 100", load, "quit"]), load)

    def test_a_run_that_opens_a_world_needs_the_skipped_mouse_grab_on_each_target(self):
        for target in (FABRIC_26_3, FABRIC_1_21_8, LEGACY_1_8_9):
            self.assertIn("mouseGrab", verdict.required_hooks(target, ["world LetterpressTest", "waitworld", "quit"]), target.name)
            self.assertNotIn("mouseGrab", verdict.required_hooks(target, ["run say world", "quit"]), target.name)

    def test_a_run_that_loads_a_font_needs_an_uploaded_glyph(self):
        for load in ("font auto", "layer DejaVu Sans"):
            self.assertEqual(("provider", "select", "glyph"), verdict.required_hooks(FABRIC_26_3, ["wait 100", load, "quit"]), load)

    def test_only_a_run_that_opens_the_debug_screen_of_26_3_needs_its_scale(self):
        self.assertIn("debug_scale", verdict.required_hooks(FABRIC_26_3, ["key F3", "quit"]))
        self.assertNotIn("debug_scale", verdict.required_hooks(FABRIC_26_3, ["key E", "quit"]))
        self.assertNotIn("debug_scale", verdict.required_hooks(FABRIC_1_21_10, ["key F3", "quit"]))

    def test_the_suites_of_the_repository_need_their_hooks(self):
        shots = script.commands_of(script.suite_file("shots"), FABRIC_26_3)
        self.assertEqual(("mouseGrab", "provider", "select", "glyph"), verdict.required_hooks(FABRIC_26_3, shots))
        boot = script.commands_of(script.suite_file("boot"), FABRIC_26_3)
        self.assertEqual(("provider", "select"), verdict.required_hooks(FABRIC_26_3, boot))

    def test_a_world_run_with_no_skipped_mouse_grab_fails(self):
        in_world = replace(GOOD, taken_commands=["world LetterpressTest", *GOOD.taken_commands])
        expected = Expectations(hooks=("mouseGrab",))
        self.assertEqual([], judge(in_world, expected))
        log = [line.replace("mouseGrab=2", "mouseGrab=0") for line in GOOD.harness_log]
        self.assertEqual(
            ["the hook mouseGrab did not run: hooks: mouseGrab=0 provider=1807 space=12"], judge(replace(in_world, harness_log=log), expected)
        )
