package dev.letterpress.core.menu;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.settingsui.api.Block;
import dev.letterpress.settingsui.api.Control;
import dev.letterpress.settingsui.api.Row;
import dev.letterpress.settingsui.api.Store;
import dev.letterpress.settingsui.api.Text;
import dev.letterpress.settingsui.api.Value;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.DoubleFunction;
import java.util.function.Function;

import static dev.letterpress.core.menu.FontMenu.word;

/** All settings of one layer. */
final class FontSettings {
    private static final double SIZE_STEP = 0.5, BASELINE_STEP = 0.25;
    private static final int OPAQUE = 0xFF000000, RGB = 0xFFFFFF;

    private final Layer layer;
    /** One for the whole page, because the thread of the fonts can put another in its place at any time. */
    private final Catalog catalog;
    /** The layer as it is now. A change of one that is gone does nothing. */
    private final Value<Layer> now;
    private final Value<Tuning> tuning;

    FontSettings(Store<Config> store, Catalog catalog, Layer layer) {
        this.layer = layer;
        this.catalog = catalog;
        this.now = store.part(config -> config.indexOf(layer.id) < 0 ? layer : config.layers.get(config.indexOf(layer.id)),
            (config, next) -> config.indexOf(layer.id) < 0 ? config : config.withLayer(config.indexOf(layer.id), next));
        this.tuning = now.part(each -> each.tuning, Layer::withTuning).withBase(() -> Tuning.DEFAULT);
    }

    List<Block> blocks() {
        List<Row> shape = new ArrayList<Row>();
        if (catalog.styleOf(layer.font) != null) shape.add(Row.of(word("face"), Control.picker(style(), styles(), each -> Text.data(each.name))));
        shape.addAll(Arrays.asList(
            Row.of(word("size"), Control.slider(tuning.part(t -> (double) t.size, (t, size) -> t.withSize(size.floatValue())),
                Tuning.MIN_SIZE, Tuning.MAX_SIZE, SIZE_STEP, Text::number)),
            row("width", t -> t.width, Tuning::withWidth, Tuning.MIN_WIDTH, Tuning.MAX_WIDTH, Text::percent),
            row("weight", t -> t.weight, Tuning::withWeight, -Tuning.MAX_WEIGHT, Tuning.MAX_WEIGHT, Text::signed),
            row("slant", t -> t.slant, Tuning::withSlant, -Tuning.MAX_SLANT, Tuning.MAX_SLANT, Text::signedDegrees),
            row("spacing", t -> t.spacing, Tuning::withSpacing, Tuning.MIN_SPACING, Tuning.MAX_SPACING, Text::signed),
            // The config counts down from the baseline of the game, and the menu up. From 0, because -0 is not equal to 0.
            Row.of(word("baseline"), Control.slider(tuning.part(t -> 0.0 - t.baseline, (t, up) -> t.withBaseline((float) (0.0 - up))),
                -Tuning.MAX_BASELINE, Tuning.MAX_BASELINE, BASELINE_STEP, Text::signed))));
        if (!layer.characters().isEmpty()) shape.add(Row.of(word("characters"), Control.note(null, Text.data(layer.characters()))));
        return Arrays.asList(Block.card(shape), Block.card(
            Row.of(word("color"), Control.color(tuning.part(t -> OPAQUE | t.color, (t, argb) -> t.withColor(argb & RGB)))),
            row("warmth", t -> t.warmth, Tuning::withWarmth, -Tuning.MAX_WARMTH, Tuning.MAX_WARMTH, Text::signed),
            row("shadow", t -> t.shadow, Tuning::withShadow, 0, 100, Text::percent),
            row("smoothing", t -> t.smoothing, Tuning::withSmoothing, 0, 100, Text::percent),
            row("pixelate", t -> t.pixelate, Tuning::withPixelate, 1, Tuning.MAX_PIXELATE, times -> word("times", Text.number(times)))));
    }

    private Row row(String name, Function<Tuning, Integer> get, BiFunction<Tuning, Integer, Tuning> with, int min, int max,
                    DoubleFunction<Text> shown) {
        return Row.of(word(name), Control.slider(tuning.part(get, with), min, max, shown));
    }

    /** The plain style first. */
    private List<Catalog.Style> styles() {
        String family = catalog.find(layer.font).family;
        List<Catalog.Style> styles = new ArrayList<Catalog.Style>(catalog.styles(family));
        styles.sort(Comparator.comparingInt(style -> (style.entry.italic ? 2 : 0) + (style.entry.bold ? 1 : 0)));
        Catalog.Style plain = catalog.plainStyle(family);
        styles.remove(plain);
        styles.add(0, plain);
        return styles;
    }

    private Value<Catalog.Style> style() {
        FontEntry entry = catalog.find(layer.font);
        return now.part(each -> catalog.styleOf(each.font), (each, style) -> each.withFont(style.layerFont))
            .withBase(() -> catalog.plainStyle(entry.family));
    }
}
