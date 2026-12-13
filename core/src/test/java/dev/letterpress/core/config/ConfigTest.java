package dev.letterpress.core.config;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigTest {
    private static Config config(String... fonts) {
        List<Layer> layers = new ArrayList<Layer>();
        for (String font : fonts) layers.add(new Layer(font));
        return Config.defaults().withLayers(layers);
    }

    private static List<String> fonts(Config config) {
        List<String> fonts = new ArrayList<String>();
        for (Layer layer : config.layers) fonts.add(layer.font);
        return fonts;
    }

    @Test
    void aLayerKeepsItsIdThroughEveryChangeAndMove() {
        Config config = config("A", "B", "C");
        int id = config.layers.get(1).id;
        Config changed = config.withLayer(1, config.layers.get(1).withFont("D").withTuning(Tuning.DEFAULT.withSize(12f)));
        assertEquals(1, changed.indexOf(id));
        assertEquals(2, changed.withLayerMoved(1, 2).indexOf(id));
        assertEquals(2, changed.withLayerAdded(0, new Layer("E")).indexOf(id));
        assertEquals(-1, changed.withoutLayer(1).indexOf(id));
        assertNotEquals(config.layers.get(0).id, id);
        assertEquals(new Layer("A"), new Layer("A"), "the id is no setting");
    }

    @Test
    void layersAreAddedMovedAndTakenAway() {
        Config config = config("A", "B", "C");
        assertEquals(Arrays.asList("D", "A", "B", "C"), fonts(config.withLayerAdded(0, new Layer("D"))));
        assertEquals(Arrays.asList("B", "C", "A"), fonts(config.withLayerMoved(0, 2)));
        assertEquals(Arrays.asList("C", "A", "B"), fonts(config.withLayerMoved(2, 0)));
        assertEquals(Arrays.asList("A", "C"), fonts(config.withoutLayer(1)));
        Config full = config("1", "2", "3", "4", "5", "6", "7", "8");
        assertSame(full, full.withLayerAdded(0, new Layer("9")), "a full list does not lose its last font");
    }

    @Test
    void aFileThatIsReadAgainGivesItsLayersTheIdsOfBefore() {
        Config before = config("A", "B", "B", "C");
        Config read = config("New", "B", "C", "A", "B").withLayer(1, new Layer("B").withTuning(Tuning.DEFAULT.withSize(12f)));
        Config known = read.withIdsOf(before);
        assertEquals(read, known);
        assertEquals(-1, before.indexOf(known.layers.get(0).id));
        assertEquals(2, before.indexOf(known.layers.get(1).id), "the equal layer takes its id first");
        assertEquals(3, before.indexOf(known.layers.get(2).id));
        assertEquals(0, before.indexOf(known.layers.get(3).id));
        assertEquals(1, before.indexOf(known.layers.get(4).id));
    }

    @Test
    void theCharactersOfALimitedFontAreReadable() {
        List<Range> ranges = Arrays.asList(new Range(0, 0x24F), new Range(0x41, 0x41), new Range(0x1F600, 0x1F64F));
        assertEquals("U+0000-024F, U+0041, U+1F600-1F64F", new Layer("A", Tuning.DEFAULT, ranges).characters());
        assertEquals("", new Layer("A").characters());
    }

    @Test
    void aLimitThatIsNotUnderstoodShowsToo() {
        assertEquals("U+0041, latin", charactersOf("[\"latin\", \"41\"]"));
        assertEquals("latin", charactersOf("\"latin\""));
    }

    private static String charactersOf(String ranges) {
        return ConfigCodec.decode("{\"layers\": [{\"font\": \"A\", \"ranges\": " + ranges + "}]}", problem -> { }).layers.get(0).characters();
    }

    @Test
    void unblockingIgnoresTheCaseOfTheNames() {
        Config config = config("A").withBlocked(Arrays.asList("A", "Other", "a.ttf"));
        assertEquals(Collections.singletonList("Other"), config.withUnblocked(Arrays.asList("a", "A.TTF")).blocked);
    }

    @Test
    void anotherKeyKeepsWhatTheFileSaysAboutOtherKeys() {
        Config config = ConfigCodec.decode("{\"keys\": {\"settings\": \"F6\", \"toggle\": \"??\", \"next\": \"F7\"}}", problem -> { });
        String file = ConfigCodec.encode(config.withToggleKey("F5"));
        Config again = ConfigCodec.decode(file, problem -> { });
        assertEquals("F6", again.settingsKey);
        assertEquals("F5", again.toggleKey);
        assertEquals(config.withToggleKey("F5"), again);
        assertTrue(file.contains("\"next\": \"F7\""), file);
    }
}
