import unittest

from tools.harness import protocol


class ProtocolTest(unittest.TestCase):
    def test_names_harness_matches_whole_folder_name(self):
        folder = "/tmp/letterpress-harness-1000/fabric-1.21.1"
        self.assertTrue(protocol.names_harness(f"java -Dletterpress.harness={folder} Main", folder))
        self.assertTrue(protocol.names_harness(f'java "-Dletterpress.harness={folder}" Main', folder))
        self.assertFalse(protocol.names_harness(f"java -Dletterpress.harness={folder}1 Main", folder))
        self.assertFalse(protocol.names_harness("java -Dletterpress.harness=/tmp/letterpress-harness-1000/forge-1.8.9", folder))

    def test_hook_ran_requires_nonzero_count_and_whole_word(self):
        line = "hooks: space=0 fontSpace=12 provider=1"
        self.assertFalse(protocol.hook_ran(line, "space"))
        self.assertTrue(protocol.hook_ran(line, "fontSpace"))
        self.assertTrue(protocol.hook_ran(line, "provider"))
        self.assertFalse(protocol.hook_ran(line, "mouseGrab"))

    def test_only_a_screenshot_writes_an_image(self):
        self.assertEqual("01-title.png", protocol.image_of("screenshot 01-title"))
        self.assertEqual("01-title.png", protocol.image_of("screenshot 01-title.png"))
        self.assertIsNone(protocol.image_of("screenshot"))
        self.assertIsNone(protocol.image_of("wait 10"))
        self.assertIsNone(protocol.image_of(""))

    def test_the_log_markers(self):
        log = ["> wait 5", "! unknown command: x", "hooks: mouseGrab=2", "> quit"]
        self.assertTrue(protocol.ran_quit(log))
        self.assertFalse(protocol.ran_quit(log[:3]))
        self.assertEqual(["! unknown command: x"], protocol.errors(log))
        self.assertEqual(["hooks: mouseGrab=2"], protocol.hook_lines(log))

    def test_a_frame_compare_has_a_result_line_whether_it_passed_or_not(self):
        log = [
            "> framechanged a",
            "framechanged a: 4.25% of the pixels changed",
            "! framechanged b: 0.00% of the pixels changed",
            "framesame c: 0.00%",
        ]
        self.assertEqual(2, protocol.frame_compare_results(log, "framechanged"))
        self.assertEqual(1, protocol.frame_compare_results(log, "framesame"))

    def test_the_verb_is_the_first_word(self):
        self.assertEqual("world", protocol.verb("world LetterpressTest"))
        self.assertEqual("quit", protocol.verb(" quit "))
        self.assertEqual("", protocol.verb("  "))
