package dev.letterpress.core.font;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.ConfigCodec;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultsTest {
    private final Catalog catalog = new Catalog(Arrays.asList(new FontEntry("Inter Regular", "Inter", null, false, false),
            new FontEntry("Inter Bold", "Inter", null, true, false)));

    @Test
    void aLayerThatHasItsDefaultsIsItsOwnDefault() {
        for (String font : new String[] {"Inter", "Inter Regular", "Not Installed", ""}) {
            Layer layer = new Layer(font);
            assertSame(layer, Defaults.of(layer, catalog), font);
        }
    }

    @Test
    void theDefaultsOfALayerKeepItsFamilyItsCharactersAndItsId() {
        Layer layer = new Layer("Inter Bold", Tuning.DEFAULT.withSize(12f).withColor(0xFF0000), Collections.singletonList(new Range('a', 'z')));
        Layer reset = Defaults.of(layer, catalog);
        assertEquals(new Layer("Inter Regular", Tuning.DEFAULT, layer.ranges), reset);
        assertEquals(layer.id, reset.id);
    }

    @Test
    void theDefaultsOfTheConfigKeepTheFontsTheKeysAndWhatIsBlocked() {
        Config config = new Config(false, Arrays.asList(new Layer("Inter Bold"), new Layer("Gone").withTuning(Tuning.DEFAULT.withWeight(5))),
                false, Collections.singletonList("Gone"), "F8", "F7");
        Config expected = new Config(false, Arrays.asList(new Layer("Inter Regular"), new Layer("Gone")), true,
                Collections.singletonList("Gone"), "F8", "F7");
        assertEquals(expected, Defaults.of(config, catalog));
    }

    @Test
    void aValueThatIsNotUnderstoodStaysInTheFileUntilThatSettingChanges() {
        Config read = ConfigCodec.decode("{\"layers\": [{\"font\": \"Inter\", \"size\": 40, \"weight\": \"heavy\"}]}", problem -> { });
        String json = ConfigCodec.encode(Defaults.of(read, catalog));
        assertTrue(json.contains("\"size\": 9"), json);
        assertTrue(json.contains("\"weight\": \"heavy\""), json);
    }
}
