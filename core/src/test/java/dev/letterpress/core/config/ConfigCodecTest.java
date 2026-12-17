package dev.letterpress.core.config;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigCodecTest {
    private static final String EXAMPLE = "{\n"
            + "  \"enabled\": true,\n"
            + "  \"layers\": [\n"
            + "    {\n"
            + "      \"font\": \"Inter\",\n"
            + "      \"size\": 9,\n"
            + "      \"weight\": 0,\n"
            + "      \"slant\": 0,\n"
            + "      \"width\": 100,\n"
            + "      \"spacing\": 0,\n"
            + "      \"baseline\": 0,\n"
            + "      \"shadow\": 50,\n"
            + "      \"pixelate\": 1,\n"
            + "      \"smoothing\": 100,\n"
            + "      \"color\": \"#FFFFFF\",\n"
            + "      \"warmth\": 0,\n"
            + "      \"ranges\": [\"0000-024F\", \"2000-206F\"]\n"
            + "    }\n"
            + "  ],\n"
            + "  \"keepPackGlyphs\": true,\n"
            + "  \"blocked\": [],\n"
            + "  \"keys\": { \"toggle\": \"NONE\" }\n"
            + "}\n";

    private static Config example() {
        Layer inter = new Layer("Inter", Tuning.DEFAULT, Arrays.asList(new Range(0, 0x24F), new Range(0x2000, 0x206F)));
        return Config.defaults().withLayers(Collections.singletonList(inter));
    }

    private static String layerJson(String body) {
        return "{ \"layers\": [ { " + body + " } ] }";
    }

    private static Layer firstLayer(String body) {
        return decode(layerJson(body)).layers.get(0);
    }

    private static Config decode(String json) {
        List<String> problems = new ArrayList<String>();
        Config config = ConfigCodec.decode(json, problems::add);
        assertEquals(Collections.emptyList(), problems, json);
        return config;
    }

    private static Config assertProblems(String json, String... expected) {
        List<String> problems = new ArrayList<String>();
        Config config = ConfigCodec.decode(json, problems::add);
        assertEquals(Arrays.asList(expected), problems, json);
        assertEquals(config, ConfigCodec.decode(ConfigCodec.encode(config), ignored -> {}), "nothing is lost in a save");
        return config;
    }

    private static void assertSaved(Config config, String... parts) {
        String json = ConfigCodec.encode(config);
        for (String part : parts) assertTrue(json.contains(part), part + " is not in " + json);
    }

    private static void assertNotSaved(Config config, String... parts) {
        String json = ConfigCodec.encode(config);
        for (String part : parts) assertFalse(json.contains(part), part + " is in " + json);
    }

    private static void assertError(String expected, String json) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> decode(json), json);
        assertEquals(expected, e.getMessage(), json);
    }

    @Test
    void theExampleFileReadsAndWritesAsItIs() {
        assertEquals(example(), decode(EXAMPLE));
        assertEquals(EXAMPLE, ConfigCodec.encode(example()));
    }

    @Test
    void theDefaultsWriteEveryKeyInOrder() {
        assertEquals("{\n"
                + "  \"enabled\": true,\n"
                + "  \"layers\": [],\n"
                + "  \"keepPackGlyphs\": true,\n"
                + "  \"blocked\": [],\n"
                + "  \"keys\": { \"toggle\": \"NONE\" }\n"
                + "}\n", ConfigCodec.encode(Config.defaults()));
        assertEquals(Config.defaults(), decode(ConfigCodec.encode(Config.defaults())));
    }

    @Test
    void everyConfigRoundTrips() {
        List<Layer> eight = new ArrayList<Layer>();
        for (int i = 0; i < Config.MAX_LAYERS; i++) {
            Tuning t = new Tuning(5f + i * 1.5f, -100 + i * 25, -20 + i * 5, 50 + i * 12, -10 + i * 5, -4f + i * 0.75f, i * 14, 1 + i, 100 - i * 14,
                    0x123456 * (i + 1), -100 + i * 28);
            List<Range> ranges = i % 2 == 0 ? null : Arrays.asList(new Range(i, i), new Range(0x1F600, 0x1F64F), new Range(0, Range.MAX_CODE_POINT));
            eight.add(new Layer("Font " + i, t, ranges));
        }
        Config[] configs = {
            Config.defaults(),
            example(),
            new Config(false, eight, false, Arrays.asList("Broken Font", "Other \"quoted\" \\ name"), "KP_5"),
            new Config(true, Arrays.asList(new Layer(""), new Layer("A", Tuning.DEFAULT.withSize(9.5f).withBaseline(-0.25f), null)), true, null,
                    "f6"),
        };
        for (Config c : configs) {
            String json = ConfigCodec.encode(c);
            assertEquals(c, decode(json), json);
            assertEquals(c.hashCode(), decode(json).hashCode(), json);
            assertEquals(json, ConfigCodec.encode(decode(json)));
            assertTrue(json.endsWith("}\n") && !json.endsWith("\n\n"), json);
            assertFalse(json.contains(".0"), json);
            for (String line : json.split("\n")) assertEquals(line.replaceAll("\\s+$", ""), line);
        }
    }

    @Test
    void numbersHaveNoFractionWhenWhole() {
        String json = ConfigCodec.encode(Config.defaults().withLayers(Arrays.asList(
                new Layer("A", Tuning.DEFAULT.withSize(12f).withBaseline(-2f), null),
                new Layer("B", Tuning.DEFAULT.withSize(9.5f).withBaseline(0.25f).withColor(0x00A0FF),
                        Collections.singletonList(new Range(0x41, 0x41))))));
        assertTrue(json.contains("\"size\": 12,\n"), json);
        assertTrue(json.contains("\"baseline\": -2,\n"), json);
        assertTrue(json.contains("\"size\": 9.5,\n"), json);
        assertTrue(json.contains("\"baseline\": 0.25,\n"), json);
        assertTrue(json.contains("\"color\": \"#00A0FF\",\n"), json);
        assertTrue(json.contains("\"ranges\": [\"0041\"]\n"), json);
        assertTrue(json.contains("\"ranges\": []\n"), json);
        assertTrue(json.contains("    },\n    {\n"), json);
    }

    @Test
    void aMissingKeyTakesItsDefault() {
        assertEquals(Config.defaults(), decode("{}"));
        assertEquals(Config.defaults().withEnabled(false), decode("{ \"enabled\": false }"));
        assertEquals(new Config(true, null, true, null, "F7"), decode("{ \"keys\": { \"toggle\": \"F7\" } }"));
        assertEquals(new Config(true, null, true, null, "key.mouse.4"), decode("{ \"keys\": { \"toggle\": \"key.mouse.4\" } }"));
        Config overKeysOfAnotherKind = ConfigCodec.decode("{ \"keys\": \"F10\" }", problem -> { }).withToggleKey("J");
        assertEquals("J", decode(ConfigCodec.encode(overKeysOfAnotherKind)).toggleKey);
        assertEquals(Config.defaults(), decode("{ \"keys\": { \"settings\": \"NONE\" } }"));
        assertEquals(new Layer(""), firstLayer(""));
        assertEquals(new Layer("Inter"), firstLayer("\"font\": \"Inter\""));
        assertEquals(new Layer("Inter", Tuning.DEFAULT.withSize(11f).withWarmth(-30), null),
                firstLayer("\"warmth\": -30, \"font\": \"Inter\", \"size\": 11"));
    }

    @Test
    void whatThisVersionDoesNotUnderstandStaysThroughEdits() {
        Config read = assertProblems("{ \"theme\": { \"a\": [1, { \"b\": null }], \"big\": 12345678901234567890.50 }, \"keepPackGlyphs\": \"some\","
                + " \"layers\": [ { \"font\": \"Not Installed\", \"hinting\": true, \"color\": \"rainbow\" }, \"Inter\", { \"font\": \"B\" } ],"
                + " \"blocked\": [ \"X\", { \"font\": \"Y\" } ], \"keys\": { \"toggle\": \"F7\", \"reload\": \"F5\" } }",
                "theme: unknown setting", "keys.reload: unknown setting", "keepPackGlyphs: expected true or false",
                "layers[0].hinting: unknown setting", "layers[0].color: expected a color such as \"#FF8000\"",
                "layers[1]: expected an object", "blocked[1]: expected a string");
        assertEquals("F7", read.toggleKey);
        Layer first = read.layers.get(0), second = read.layers.get(1);
        Config edited = read.withEnabled(false).withBlocked(Collections.<String>emptyList())
                .withLayers(Arrays.asList(second, first.withTuning(first.tuning.withSize(12f)), new Layer("C")));
        assertEquals(Arrays.asList("B", "Not Installed", "C"), Arrays.asList(edited.layers.get(0).font, edited.layers.get(1).font,
                edited.layers.get(2).font));
        assertSaved(edited, "\"enabled\": false",
                "\"theme\": {\n    \"a\": [\n      1,\n      { \"b\": null }\n    ],\n    \"big\": 12345678901234567890.50",
                "\"keepPackGlyphs\": \"some\"", "\"font\": \"Not Installed\"", "\"size\": 12", "\"hinting\": true", "\"color\": \"rainbow\"",
                "    },\n    \"Inter\",\n    {", "\"font\": \"Y\"", "{ \"toggle\": \"F7\", \"reload\": \"F5\" }");
        assertNotSaved(edited.withLayers(Collections.singletonList(second)), "hinting", "rainbow");
    }

    @Test
    void aSettingThatThePlayerChangesLosesItsOldValueForGood() {
        Config read = ConfigCodec.decode("{ \"enabled\": [], \"keepPackGlyphs\": [], \"blocked\": {},"
                + " \"layers\": [ { \"font\": [], \"color\": 5 } ] }",
                ignored -> {});
        Layer layer = read.layers.get(0);
        Layer colored = layer.withFont("A").withTuning(layer.tuning.withColor(1)).withTuning(layer.tuning);
        assertEquals(Config.defaults().withLayers(Collections.singletonList(new Layer("A"))), read.withEnabled(false).withEnabled(true)
                .withKeepPackGlyphs(true).withBlocked(Collections.<String>emptyList()).withLayers(Collections.singletonList(colored)));
        Config noList = ConfigCodec.decode("{ \"layers\": { \"A\": 1 } }", ignored -> {});
        assertSaved(noList.withEnabled(false), "\"layers\": { \"A\": 1 }");
        assertEquals(Config.defaults().withLayers(Collections.singletonList(layer)), noList.withLayers(Collections.singletonList(layer)));
    }

    @Test
    void anItemThatIsNotUnderstoodKeepsItsPlaceInTheList() {
        Config read = ConfigCodec.decode("{ \"layers\": [ \"X\", { \"font\": \"A\" }, \"Y\", { \"font\": \"B\" } ] }", ignored -> {});
        List<String> places = Arrays.asList("\"X\"", "\"A\"", "\"Y\"", "\"B\"");
        assertInOrder(ConfigCodec.encode(read.withEnabled(false)), places);
        Config three = read.withLayers(Arrays.asList(read.layers.get(0), read.layers.get(1), new Layer("C")));
        assertInOrder(ConfigCodec.encode(three), Arrays.asList("\"X\"", "\"A\"", "\"Y\"", "\"B\"", "\"C\""));
        assertInOrder(ConfigCodec.encode(read.withLayers(Collections.<Layer>emptyList())), Arrays.asList("\"X\"", "\"Y\""));
    }

    private static void assertInOrder(String json, List<String> parts) {
        int at = -1;
        for (String part : parts) {
            int next = json.indexOf(part);
            assertTrue(next > at, part + " is not at its place in " + json);
            at = next;
        }
    }

    @Test
    void aLayerWhoseRangesAreNotUnderstoodTakesNoText() {
        for (String ranges : new String[]{"[\"emoji\"]", "\"emoji\""}) {
            Layer layer = ConfigCodec.decode(layerJson("\"ranges\": " + ranges), ignored -> {}).layers.get(0);
            assertFalse(layer.takes('A'), ranges);
        }
        Layer partly = ConfigCodec.decode(layerJson("\"ranges\": [\"41\", \"emoji\"]"), ignored -> {}).layers.get(0);
        assertTrue(partly.takes('A') && !partly.takes('B'));
    }

    @Test
    void aNewerFormatStaysAndTheOwnOneIsLeftOut() {
        Config newer = assertProblems("{ \"format\": 3 }",
                "format: a newer version of the mod wrote this file, and this version knows format 1");
        assertEquals(3, newer.format());
        assertSaved(newer.withEnabled(false), "\"format\": 3");
        assertEquals(Config.defaults(), decode("{ \"format\": 1 }"));
        assertEquals(1, assertProblems("{ \"format\": \"x\" }", "format: expected a number").format());
        assertEquals(1, Config.defaults().format());
        assertNotSaved(Config.defaults(), "format");
    }

    @Test
    void handEditedFilesRead() {
        Config c = decode("// my fonts\n{\n  \"enabled\": false, // off for now\n  \"blocked\": [\"A\", \"B\",],\n}\n");
        assertEquals(Config.defaults().withEnabled(false).withBlocked(Arrays.asList("A", "B")), c);
    }

    @Test
    void aByteOrderMarkBeforeTheTextIsSkipped() {
        assertEquals(Config.defaults().withEnabled(false), decode("\uFEFF{ \"enabled\": false }"));
        assertError("JSON error at line 1, column 14: expected true", "\uFEFF{ \"enabled\": tru }");
        assertError("JSON error at line 1, column 21: unexpected text after the end", "{ \"enabled\": false }\uFEFF");
    }

    @Test
    void bracketsNestMoreThanAnyConfigNeedsAndNotWithoutEnd() {
        StringBuilder open = new StringBuilder("{ \"extra\": ");
        StringBuilder close = new StringBuilder(" }");
        for (int levels = 2; levels <= 64; levels++) {
            open.append('[');
            close.insert(0, ']');
        }
        ConfigCodec.decode(open.toString() + close, ignored -> {});
        assertError("JSON error at line 1, column 75: more than 64 levels of brackets", open + "[]" + close);
        StringBuilder endless = new StringBuilder();
        for (int i = 0; i < 100000; i++) endless.append(i % 2 == 0 ? "[" : "{\"a\":");
        assertThrows(IllegalArgumentException.class, () -> decode(endless.toString()));
    }

    @Test
    void aNumberOutsideItsRangeIsMovedAndStaysInTheFile() {
        Config read = ConfigCodec.decode(layerJson("\"size\": 100, \"weight\": -1000, \"slant\": 90, \"width\": 1, \"spacing\": 1e30,"
                + " \"baseline\": -9.5, \"shadow\": 101, \"pixelate\": 0, \"smoothing\": -1, \"warmth\": 1e999"), ignored -> {});
        Layer layer = read.layers.get(0);
        assertEquals(new Tuning(Tuning.MAX_SIZE, -Tuning.MAX_WEIGHT, Tuning.MAX_SLANT, Tuning.MIN_WIDTH, Tuning.MAX_SPACING, -Tuning.MAX_BASELINE,
                100, 1, 0, 0xFFFFFF, Tuning.MAX_WARMTH), layer.tuning);
        Config edited = read.withLayer(0, layer.withTuning(layer.tuning.withWeight(5)));
        assertSaved(edited, "\"size\": 100,", "\"weight\": 5,", "\"warmth\": 1E+999,");
        assertEquals(Tuning.MIN_SIZE, assertProblems(layerJson("\"size\": -1e999"),
                "layers[0].size: this version uses 5 in place of -1E+999").layers.get(0).tuning.size);
        assertEquals(9.5f, assertProblems(layerJson("\"size\": 9.3"),
                "layers[0].size: this version uses 9.5 in place of 9.3").layers.get(0).tuning.size);
    }

    @Test
    void rangesReadInEveryForm() {
        Layer l = firstLayer("\"ranges\": [\"0000-024F\", \"U+2000-U+206F\", \"u+41\", \"1F600\", \" 30 - 39 \", \"024F-0000\", \"0-10FFFF\"]");
        assertEquals(Arrays.asList(new Range(0, 0x24F), new Range(0x2000, 0x206F), new Range(0x41, 0x41), new Range(0x1F600, 0x1F600),
                new Range(0x30, 0x39), new Range(0, 0x24F), new Range(0, Range.MAX_CODE_POINT)), l.ranges);
    }

    @Test
    void colorsRead() {
        assertEquals(0xFF8000, firstLayer("\"color\": \"#FF8000\"").tuning.color);
        assertEquals(0x00ABCD, firstLayer("\"color\": \"00abcd\"").tuning.color);
    }

    @Test
    void aWrongValueNamesItsPlace() {
        assertError("config: expected an object", "[]");
        assertProblems("{ \"enabled\": 1 }", "enabled: expected true or false");
        assertProblems("{ \"enabled\": null }", "enabled: expected true or false");
        assertProblems("{ \"keepPackGlyphs\": \"yes\" }", "keepPackGlyphs: expected true or false");
        assertProblems("{ \"layers\": {} }", "layers: expected a list");
        assertProblems("{ \"layers\": [\"Inter\"] }", "layers[0]: expected an object");
        assertProblems("{ \"layers\": [ {}, { \"size\": \"big\" } ] }", "layers[1].size: expected a number");
        assertProblems(layerJson("\"font\": 5"), "layers[0].font: expected a string");
        assertProblems(layerJson("\"baseline\": true"), "layers[0].baseline: expected a number");
        assertProblems(layerJson("\"weight\": 2.5"), "layers[0].weight: expected a whole number");
        assertProblems(layerJson("\"pixelate\": null"), "layers[0].pixelate: expected a number");
        assertProblems(layerJson("\"ranges\": \"0000-024F\""), "layers[0].ranges: expected a list");
        assertProblems("{ \"blocked\": \"Inter\" }", "blocked: expected a list");
        assertProblems("{ \"blocked\": [\"Inter\", 2] }", "blocked[1]: expected a string");
        assertProblems("{ \"keys\": [] }", "keys: expected an object");
        assertProblems("{ \"keys\": { \"settings\": 66 } }", "keys.settings: expected a string");
    }

    @Test
    void aMalformedRangeOrColorNamesItsPlace() {
        String range = ": expected a code point range such as \"0000-024F\" or \"U+2000\"";
        String[] ranges = {"", "-", "0000-", "-024F", "XYZ", "0000-024G", "0000-024F-0300", "110000", "0-110000", "0000000", "U+", "+41", "0x41"};
        for (String r : ranges) assertProblems(layerJson("\"ranges\": [\"41\", \"" + r + "\"]"), "layers[0].ranges[1]" + range);
        assertProblems(layerJson("\"ranges\": [65]"), "layers[0].ranges[0]" + range);
        String color = "layers[0].color: expected a color such as \"#FF8000\"";
        for (String c : new String[] {"", "#", "red", "#FFF", "#FFFFFFF", "#FFFFFG", "##FFFFF", "#FF FF FF"}) {
            assertProblems(layerJson("\"color\": \"" + c + "\""), color);
        }
        assertProblems(layerJson("\"color\": 16777215"), color);
    }

    @Test
    void anUnknownKeyNameNamesItsPlace() {
        assertProblems("{ \"keys\": { \"settings\": \"F20\" } }", "keys.settings: unknown key \"F20\"");
        assertProblems("{ \"keys\": { \"toggle\": \"\" } }", "keys.toggle: unknown key \"\"");
        assertEquals(new Config(true, null, true, null, " f9 "), decode("{ \"keys\": { \"toggle\": \" f9 \" } }"));
    }

    @Test
    void onlyAKeyOfTheMenuThatThePlayerChoseIsKeptForTheGame() {
        String chosen = "{ \"keys\": { \"settings\": \"F6\", \"toggle\": \"F7\" } }";
        assertEquals("F6", decode(chosen).oldMenuKey);
        assertEquals("F6", decode(ConfigCodec.encode(decode(chosen))).oldMenuKey);
        for (String other : new String[] {"F8", " f8 ", "NONE", "none"}) {
            Config config = decode(chosen.replace("F6", other));
            assertEquals(new Config(true, null, true, null, "F7"), config, other);
            assertFalse(ConfigCodec.encode(config).contains("settings"));
        }
    }

    @Test
    void layersOverTheLimitStayInTheFile() {
        StringBuilder sb = new StringBuilder("{ \"layers\": [");
        for (int i = 0; i < Config.MAX_LAYERS; i++) sb.append(i == 0 ? "{}" : ", {}");
        assertEquals(Config.MAX_LAYERS, decode(sb + "] }").layers.size());
        Config read = assertProblems(sb + ", { \"font\": \"Ninth\" }] }", "layers[8]: this version uses at most 8");
        assertEquals(Config.MAX_LAYERS, read.layers.size());
        assertSaved(read.withLayer(0, new Layer("A")), "\"font\": \"Ninth\"");
    }

    @Test
    void textThatIsNotJsonIsAnError() {
        String[] bad = {"", "{", "{ \"enabled\": tru }", "{ \"enabled\": true } x", "{ \"layers\": [ { \"font\": \"A } ] }",
            "{ \"blocked\": [\"\\u12G4\"] }", "{ \"layers\": [ { \"size\": 1.2.3 } ] }", "{ enabled: true }"};
        for (String json : bad) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> decode(json), json);
            assertTrue(e.getMessage().startsWith("JSON error at line 1, column "), e.getMessage());
        }
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> decode("{\n  \"enabled\": true\n  \"layers\": []\n}"));
        assertEquals("JSON error at line 3, column 3: expected ',' or '}'", e.getMessage());
    }

    @Test
    void fontNamesOutsideAsciiAreEscaped() {
        String name = "Noto Sans \u65e5\u672c\u8a9e \ud83d\ude00 \u00e9\t\u007f";
        Config c = Config.defaults().withLayers(Collections.singletonList(new Layer(name))).withBlocked(Collections.singletonList("\u00c4rger"));
        String json = ConfigCodec.encode(c);
        for (int i = 0; i < json.length(); i++) assertTrue(json.charAt(i) == '\n' || (json.charAt(i) >= 0x20 && json.charAt(i) < 0x7F), json);
        assertTrue(json.contains("\"font\": \"Noto Sans \\u65E5\\u672C\\u8A9E \\uD83D\\uDE00 \\u00E9\\u0009\\u007F\""), json);
        assertTrue(json.contains("\"blocked\": [\"\\u00C4rger\"]"), json);
        assertEquals(c, decode(json));
        assertEquals(name, firstLayer("\"font\": \"" + name.replace("\t", "\\t") + "\"").font);
        assertEquals("a\"b\\c/d\u00e9", firstLayer("\"font\": \"a\\\"b\\\\c\\/d\\u00e9\"").font);
    }
}
