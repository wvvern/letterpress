package dev.letterpress.core.dev;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.ui.Sliders;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StackEditTest {
    private static final Config ONE = StackEdit.withFont(Config.defaults(), "Inter");

    private static String refusal(Config config, String sliderAndValue) {
        return assertThrows(IllegalArgumentException.class, () -> StackEdit.withTuned(config, sliderAndValue)).getMessage();
    }

    @Test
    void fontReplacesTheLayersAndLayerAddsOne() {
        Config two = StackEdit.withLayer(ONE.withLayer(0, ONE.layers.get(0).withTuning(Tuning.DEFAULT.withWeight(40))), "Noto Sans CJK JP");
        assertEquals(Arrays.asList("Inter", "Noto Sans CJK JP"), Arrays.asList(two.layers.get(0).font, two.layers.get(1).font));
        assertEquals(40, two.layers.get(0).tuning.weight);
        Config replaced = StackEdit.withFont(two, "Arial");
        assertEquals(Collections.singletonList(new Layer("Arial")), replaced.layers);
        assertTrue(StackEdit.withFont(two, "none").layers.isEmpty());
    }

    @Test
    void aFullStackTakesNoMoreLayers() {
        Config config = Config.defaults();
        for (int i = 0; i < Config.MAX_LAYERS; i++) config = StackEdit.withLayer(config, "Font " + i);
        Config full = config;
        assertThrows(IllegalArgumentException.class, () -> StackEdit.withLayer(full, "One more"));
    }

    @Test
    void tuneSetsEachSliderOfTheLastLayer() {
        Config config = StackEdit.withLayer(ONE, "Second");
        String[] lines = {"size 12", "weight 60", "slant -8", "width 120", "spacing 5", "baseline -0.25", "shadow 0", "pixelate 4",
            "smoothing 30", "warmth -40", "color #FFCC00"};
        StringBuilder sliders = new StringBuilder();
        for (String line : lines) {
            config = StackEdit.withTuned(config, line);
            sliders.append(sliders.length() == 0 ? "" : " ").append(line.split(" ")[0]);
        }
        assertEquals(Tuning.DEFAULT, config.layers.get(0).tuning);
        assertEquals(new Tuning(12f, 60, -8, 120, 5, -0.25f, 0, 4, 30, 0xFFCC00, -40), config.layers.get(1).tuning);
        assertEquals(sliders.toString(), StackEdit.SLIDERS, "the error text names each slider");
    }

    @Test
    void tuneRejectsWhatTheSliderDoesNotHave() {
        assertEquals("the slider weight has -100 to +100 in steps of 1/1", refusal(ONE, "weight 600"));
        assertEquals("the slider size has 5 to 16 in steps of 1/2", refusal(ONE, "size 9.3"));
        assertEquals("the slider weight has -100 to +100 in steps of 1/1", refusal(ONE, "weight 7.5"));
        assertEquals("the slider baseline has -4 to +4 in steps of 1/4", refusal(ONE, "baseline 0.33"));
        assertEquals("unknown slider: boldness; the sliders are: " + Sliders.names(), refusal(ONE, "boldness 3"));
        assertEquals("tune color <RRGGBB>", refusal(ONE, "color red"));
        assertEquals("tune <slider> <value>, where a slider is one of: " + StackEdit.SLIDERS, refusal(ONE, "weight"));
        assertEquals("tune: the stack has no layer", refusal(Config.defaults(), "weight 10"));
    }
}
