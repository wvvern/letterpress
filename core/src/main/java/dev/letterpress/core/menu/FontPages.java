package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.FontFileCheck;
import dev.letterpress.core.font.LayerStatus;
import dev.letterpress.core.font.NamePicture;
import dev.letterpress.settingsui.api.Button;
import dev.letterpress.settingsui.api.Cell;
import dev.letterpress.settingsui.api.Image;
import dev.letterpress.settingsui.api.Menu;
import dev.letterpress.settingsui.api.Page;
import dev.letterpress.settingsui.api.Pages;
import dev.letterpress.settingsui.api.Place;
import dev.letterpress.settingsui.api.Row;
import dev.letterpress.settingsui.api.Store;
import dev.letterpress.settingsui.api.Text;
import dev.letterpress.settingsui.api.Value;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import static dev.letterpress.core.menu.FontMenu.word;

/** The fonts are the places, the first one at the top. The path of a font has the id of its layer, so it stays when the font moves. */
final class FontPages implements Pages {
    private static final String FONT = "font", ADD = "add", KEYS = "keys", STYLES = "styles";
    private static final double SIZE_STEP = 0.5, BASELINE_STEP = 0.25;
    private static final int OPAQUE = 0xFF000000, RGB = 0xFFFFFF;
    /** With more styles than this, they are on a page of their own. */
    private static final int STYLES_IN_A_ROW = 6;
    private static final int MOST_COLUMNS = 3, FONT_WIDTH = 130, STYLE_WIDTH = 100;

    /** The last answer of the loader for one layer. */
    private static final class Answer {
        final String font;
        final List<String> blocked;
        final LayerStatus status;

        Answer(String font, List<String> blocked, LayerStatus status) {
            this.font = font;
            this.blocked = blocked;
            this.status = status;
        }
    }

    private final Letterpress mod;
    private final Menu menu;
    private final Store<Config> store;
    /** One for each font, because the menu also asks for pages that it does not show, to count the changes. */
    private final Map<Integer, SamplePicture> samples = new HashMap<Integer, SamplePicture>();
    /** An image goes when its picture does. */
    private final Map<NamePicture, Image> names = new WeakHashMap<NamePicture, Image>();
    private final Value<String> filter = Value.of("");
    private final Map<Integer, Answer> answers = new HashMap<Integer, Answer>();

    FontPages(Letterpress mod, Menu menu) {
        this.mod = mod;
        this.menu = menu;
        this.store = mod.store();
    }

    @Override public Store<?> store() { return store; }

    private Catalog catalog() { return mod.fonts().catalog(); }

    @Override
    public List<Place> places() {
        Config config = store.get();
        List<Place> places = new ArrayList<Place>();
        for (int i = 0; i < config.layers.size(); i++) {
            Layer layer = config.layers.get(i);
            Place place = Place.of(name(layer), path(layer));
            places.add(hasProblem(status(config, i)) ? place.wrong() : place);
        }
        if (config.layers.size() < Config.MAX_LAYERS) places.add(Place.of(word("add"), ADD).quiet());
        places.add(Place.changes().gap());
        places.add(Place.of(word("keys"), KEYS));
        return places;
    }

    private Text name(Layer layer) {
        FontEntry entry = catalog().find(layer.font);
        return layer.font.isEmpty() ? word("no_font") : Text.data(entry == null ? layer.font : entry.family);
    }

    private static String[] path(Layer layer) { return new String[] {FONT, String.valueOf(layer.id)}; }

    @Override
    public Page page(List<String> path) {
        Config config = store.get();
        switch (path.isEmpty() ? "" : path.get(0)) {
            case FONT:
                for (int i = 0; i < config.layers.size() && path.size() > 1; i++) {
                    if (path(config.layers.get(i))[1].equals(path.get(1))) return font(config, i, path.size() > 2 ? path.get(2) : "");
                }
                return null;
            case ADD:
                return config.layers.size() < Config.MAX_LAYERS ? fonts(Page.of(), null, this::add) : null;
            case KEYS:
                return Page.of(
                    Row.key(word("toggle"), FontMenu.USE_OF_THE_KEY, FontMenu.toggleKey(mod)),
                    Row.choice(word("server_icons"), store.part(c -> c.keepPackGlyphs, Config::withKeepPackGlyphs)
                        .withBase(() -> Config.defaults().keepPackGlyphs), Arrays.asList(true, false),
                        keep -> word(keep ? "server_icons.keep" : "server_icons.replace")).section());
            default:
                return null;
        }
    }

    private void add(String family) {
        Layer added = new Layer(catalog().fontOfFamily(family, ""));
        store.edit(config -> config.withLayerAdded(0, added));
        filter.set("");
        menu.go(path(added));
    }

    // ---- one font

    private Page font(Config config, int index, String part) {
        Layer layer = config.layers.get(index);
        int last = config.layers.size() - 1;
        if (part.equals(STYLES)) return styles(layer);
        Page page = Page.of().tab(word("tab.style"), path(layer)).tab(word("tab.font"), FONT, path(layer)[1], FONT).picture(sample(layer))
            .order(index == 0 ? null : () -> move(layer, -1), index == last ? null : () -> move(layer, 1))
            .remove(() -> remove(config, index));
        if (!part.equals(FONT)) return style(page, config, index);
        return fonts(page, layer, family -> edit(layer, now -> now.withFont(catalog().fontOfFamily(family, now.font))));
    }

    private SamplePicture sample(Layer layer) { return samples.computeIfAbsent(layer.id, id -> new SamplePicture(mod, id)); }

    private void edit(Layer layer, UnaryOperator<Layer> change) { layer(layer).edit(change); }

    /** The layer as it is now. A change of one that is gone does nothing. */
    private Value<Layer> layer(Layer layer) {
        return store.part(config -> config.indexOf(layer.id) < 0 ? layer : config.layers.get(config.indexOf(layer.id)),
            (config, next) -> config.indexOf(layer.id) < 0 ? config : config.withLayer(config.indexOf(layer.id), next));
    }

    private void move(Layer layer, int by) {
        store.edit(config -> {
            int from = config.indexOf(layer.id), to = from + by;
            return from < 0 || to < 0 || to >= config.layers.size() ? config : config.withLayerMoved(from, to);
        });
    }

    private void remove(Config config, int index) {
        Layer layer = config.layers.get(index);
        store.edit(now -> now.indexOf(layer.id) < 0 ? now : now.withoutLayer(now.indexOf(layer.id)));
        if (config.layers.size() == 1) menu.go(ADD);
        else menu.go(path(config.layers.get(index == 0 ? 1 : index - 1)));
    }

    private Page style(Page page, Config config, int index) {
        Layer layer = config.layers.get(index);
        problem(page, layer, status(config, index));
        style(page, layer);
        Value<Tuning> tuning = layer(layer).part(now -> now.tuning, Layer::withTuning).withBase(() -> Tuning.DEFAULT);
        Row slant = number("slant", tuning, t -> t.slant, Tuning::withSlant, -Tuning.MAX_SLANT, Tuning.MAX_SLANT);
        Row width = number("width", tuning, t -> t.width, Tuning::withWidth, Tuning.MIN_WIDTH, Tuning.MAX_WIDTH);
        Row spacing = number("spacing", tuning, t -> t.spacing, Tuning::withSpacing, Tuning.MIN_SPACING, Tuning.MAX_SPACING);
        Row shadow = number("shadow", tuning, t -> t.shadow, Tuning::withShadow, 0, 100);
        Row pixelate = number("pixelate", tuning, t -> t.pixelate, Tuning::withPixelate, 1, Tuning.MAX_PIXELATE);
        Row smoothing = number("smoothing", tuning, t -> t.smoothing, Tuning::withSmoothing, 0, 100);
        Row warmth = number("warmth", tuning, t -> t.warmth, Tuning::withWarmth, -Tuning.MAX_WARMTH, Tuning.MAX_WARMTH);
        List<Row> more = new ArrayList<Row>(Arrays.asList(
            slant.shown(Text::signedDegrees), width.shown(Text::percent), spacing.shown(Text::signed),
            Row.slider(word("baseline"), tuning.part(t -> (double) t.baseline, (t, value) -> t.withBaseline(value.floatValue())),
                -Tuning.MAX_BASELINE, Tuning.MAX_BASELINE, BASELINE_STEP).shown(Text::signed),
            shadow.shown(Text::percent).section(), pixelate.shown(times -> word("times", Text.number(times))), smoothing.shown(Text::percent),
            warmth.shown(Text::signed)));
        if (!layer.characters().isEmpty()) more.add(Row.fact(word("characters"), Text.data(layer.characters())));
        return page.add(
            Row.slider(word("size"), tuning.part(t -> (double) t.size, (t, value) -> t.withSize(value.floatValue())),
                Tuning.MIN_SIZE, Tuning.MAX_SIZE, SIZE_STEP),
            number("weight", tuning, t -> t.weight, Tuning::withWeight, -Tuning.MAX_WEIGHT, Tuning.MAX_WEIGHT).shown(Text::signed),
            Row.color(word("color"), tuning.part(t -> OPAQUE | t.color, (t, argb) -> t.withColor(argb & RGB))),
            Row.more(more.toArray(new Row[0])).open());
    }

    private static Row number(String name, Value<Tuning> tuning, Function<Tuning, Integer> get, BiFunction<Tuning, Integer, Tuning> with,
                              int min, int max) {
        return Row.slider(word(name), tuning.part(get, with), min, max);
    }

    private void style(Page page, Layer layer) {
        Catalog catalog = catalog();
        List<Catalog.Style> styles = stylesOf(catalog, layer);
        if (styles.size() < 2) return;
        Value<Catalog.Style> style = styleOf(catalog, layer);
        if (styles.size() <= STYLES_IN_A_ROW) page.add(Row.choice(word("face"), style, styles, each -> Text.data(each.name)));
        else page.add(Row.link(word("face"), () -> menu.go(FONT, path(layer)[1], STYLES)).value(Text.data(style.get().name))
            .changed(style.isChanged(), style::reset));
    }

    /** Null for a font that has none any more. */
    private Page styles(Layer layer) {
        Catalog catalog = catalog();
        List<Catalog.Style> styles = stylesOf(catalog, layer);
        Value<Catalog.Style> style = styleOf(catalog, layer);
        if (styles.isEmpty()) return null;
        return Page.of(Row.cells(word("face"), styles.size(), i -> Cell.of(Text.data(styles.get(i).name), () -> style.set(styles.get(i)))
            .chosen(styles.get(i).equals(style.get()))).columns(MOST_COLUMNS, STYLE_WIDTH)).picture(sample(layer))
            .back(path(layer)).title(name(layer));
    }

    /** The plain style first. catalog: one for the whole page, because the thread of the fonts can put another in its place at any time. */
    private List<Catalog.Style> stylesOf(Catalog catalog, Layer layer) {
        FontEntry entry = catalog.find(layer.font);
        List<Catalog.Style> styles = new ArrayList<Catalog.Style>();
        if (catalog.styleOf(layer.font) == null) return styles;
        styles.addAll(catalog.styles(entry.family));
        styles.sort(Comparator.comparingInt(style -> (style.entry.italic ? 2 : 0) + (style.entry.bold ? 1 : 0)));
        Catalog.Style plain = catalog.plainStyle(entry.family);
        styles.remove(plain);
        styles.add(0, plain);
        return styles;
    }

    private Value<Catalog.Style> styleOf(Catalog catalog, Layer layer) {
        return layer(layer).part(now -> catalog.styleOf(now.font), (now, style) -> now.withFont(style.layerFont)).withBase(() -> {
            Catalog.Style style = catalog.styleOf(layer.font);
            return style == null ? null : catalog.plainStyle(style.entry.family);
        });
    }

    // ---- what is wrong with a font

    private static boolean hasProblem(LayerStatus status) {
        return status.state != LayerStatus.State.OK && status.state != LayerStatus.State.LOADING;
    }

    /** While fonts load again, as with each move of a slider, the answer from before counts. */
    private LayerStatus status(Config config, int index) {
        List<LayerStatus> all = mod.fonts().status();
        LayerStatus now = index < all.size() ? all.get(index) : LayerStatus.LOADING;
        Layer layer = config.layers.get(index);
        if (now.state != LayerStatus.State.LOADING) {
            answers.put(layer.id, new Answer(layer.font, config.blocked, now));
            return now;
        }
        Answer before = answers.get(layer.id);
        return before != null && before.font.equals(layer.font) && before.blocked.equals(config.blocked) ? before.status : now;
    }

    private void problem(Page page, Layer layer, LayerStatus status) {
        if (!hasProblem(status)) return;
        if (status.state == LayerStatus.State.NOT_FOUND) {
            page.add(Row.problem(word(layer.font.isEmpty() ? "no_font" : "not_found")).id("problem"));
            return;
        }
        Runnable again = status.state == LayerStatus.State.BLOCKED
            ? () -> store.edit(config -> config.withUnblocked(FontEntry.namesThatBlock(layer.font, status.entry))) : mod.fonts()::rescan;
        page.add(Row.problem(word("did_not_load")).id("problem").with(Button.of(word("try_again"), again)));
        if (status.reason != null) page.add(Row.note(reason(status.reason)).id("reason").close());
    }

    private static Text reason(LayerStatus.Reason reason) { return word("reason." + reason.name().toLowerCase(Locale.ROOT)); }

    // ---- the list of all fonts

    /** now: the layer whose font is marked, or null. */
    private Page fonts(Page page, Layer now, Consumer<String> choose) {
        Catalog catalog = catalog();
        FontEntry entry = now == null ? null : catalog.find(now.font);
        List<String> found = catalog.familiesWith(filter.get());
        page.add(Row.filter(word("filter"), filter).id("filter").enter(found.isEmpty() ? null : () -> choose.accept(found.get(0)))
            .with(Button.of(word("open_folder"), this::openFolder)));
        if (found.isEmpty()) page.add(Row.note(word(mod.fonts().scanning() ? "looking" : "no_font")));
        else page.add(Row.cells(word("fonts"), found.size(), i -> {
            String family = found.get(i);
            Cell cell = Cell.of(Text.data(family), () -> choose.accept(family)).chosen(entry != null && entry.family.equalsIgnoreCase(family))
                .drawn((scale, room) -> name(family, scale, room));
            return catalog.hasFile(family) ? cell.note(word("file")) : cell;
        }).columns(MOST_COLUMNS, FONT_WIDTH));
        for (Map.Entry<String, String> file : catalog.rejectedWith(filter.get()).entrySet()) {
            page.add(Row.note(Text.data(file.getKey())).id(file.getKey()),
                Row.note(reason(FontFileCheck.reasonOf(file.getValue()))).id(file.getKey() + "/reason").close());
        }
        return page;
    }

    /** Null as long as the menu shows the name in its own letters. The menu sends each new image to the game, so one stays with its picture. */
    private Image name(String family, int scale, int room) {
        NamePicture picture = mod.fonts().name(family, scale, room);
        return picture == null ? null : names.computeIfAbsent(picture, each -> new Image(each.width, each.height, each.argb));
    }

    private void openFolder() {
        if (!mod.fonts().openFolder()) menu.say(Text.data(mod.fonts().folder().getPath()));
    }
}
