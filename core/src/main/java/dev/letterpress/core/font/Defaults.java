package dev.letterpress.core.font;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;

/** What Reset brings back. The fonts, their order, their characters and the keys are the player's choice and have no default. */
public final class Defaults {
    private Defaults() {}

    /** The same layer when nothing was changed. */
    public static Layer of(Layer layer, Catalog catalog) {
        Catalog.Style style = catalog.styleOf(layer.font), plain = style == null ? null : catalog.plainStyle(style.entry.family);
        Layer reset = style == null || style.equals(plain) ? layer : layer.withFont(plain.layerFont);
        return reset.tuning.equals(Tuning.DEFAULT) ? reset : reset.withTuning(Tuning.DEFAULT);
    }

    public static Config of(Config config, Catalog catalog) {
        Config reset = config.withKeepPackGlyphs(Config.defaults().keepPackGlyphs);
        for (int i = 0; i < config.layers.size(); i++) reset = reset.withLayer(i, of(config.layers.get(i), catalog));
        return reset;
    }
}
