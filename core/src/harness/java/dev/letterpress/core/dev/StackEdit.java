package dev.letterpress.core.dev;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.ui.Sliders;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class StackEdit {
    private static final String COLOR = "color";
    static final String SLIDERS = Sliders.names() + " " + COLOR;

    private StackEdit() {}

    static Config withFont(Config config, String font) {
        if (font.isEmpty()) throw new IllegalArgumentException("font <name>|auto|none");
        if (font.equals("none")) return config.withLayers(Collections.<Layer>emptyList());
        return config.withLayers(Collections.singletonList(new Layer(font)));
    }

    static Config withLayer(Config config, String font) {
        if (font.isEmpty()) throw new IllegalArgumentException("layer <font>");
        if (config.layers.size() >= Config.MAX_LAYERS) throw new IllegalArgumentException("the stack has " + Config.MAX_LAYERS + " layers");
        List<Layer> layers = new ArrayList<>(config.layers);
        layers.add(new Layer(font));
        return config.withLayers(layers);
    }

    static Config withTuned(Config config, String sliderAndValue) {
        String[] words = sliderAndValue.trim().split("\\s+");
        if (words.length != 2) throw new IllegalArgumentException("tune <slider> <value>, where a slider is one of: " + SLIDERS);
        if (config.layers.isEmpty()) throw new IllegalArgumentException("tune: the stack has no layer");
        int last = config.layers.size() - 1;
        Layer layer = config.layers.get(last);
        return config.withLayer(last, layer.withTuning(tuned(layer.tuning, words[0], words[1])));
    }

    private static Tuning tuned(Tuning tuning, String slider, String value) {
        return slider.equals(COLOR) ? tuning.withColor(color(value)) : Sliders.tuned(tuning, slider, Float.parseFloat(value));
    }

    private static int color(String rrggbb) {
        if (!rrggbb.matches("#?[0-9A-Fa-f]{6}")) throw new IllegalArgumentException("tune color <RRGGBB>");
        return Integer.parseInt(rrggbb.startsWith("#") ? rrggbb.substring(1) : rrggbb, 16);
    }
}
