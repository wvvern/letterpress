package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.LayerStatus;
import dev.letterpress.settingsui.api.Block;
import dev.letterpress.settingsui.api.Button;
import dev.letterpress.settingsui.api.Control;
import dev.letterpress.settingsui.api.Icon;
import dev.letterpress.settingsui.api.Menu;
import dev.letterpress.settingsui.api.Page;
import dev.letterpress.settingsui.api.Row;
import dev.letterpress.settingsui.api.Store;
import dev.letterpress.settingsui.api.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static dev.letterpress.core.menu.FontMenu.word;

/** The fonts of the player in their order, and the settings of the one that is chosen. */
final class ChosenFonts {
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
    private final FontImages images;
    private final Store<Config> store;
    private final SamplePicture sample;
    private final Map<Integer, Answer> answers = new HashMap<Integer, Answer>();
    private int chosen;
    /** The font on the page and its place. While the chosen one is deleted, this is the next one, until Undo brings the chosen one back. */
    private int shown, place;

    ChosenFonts(Letterpress mod, Menu menu, FontImages images) {
        this.mod = mod;
        this.menu = menu;
        this.images = images;
        this.store = mod.store();
        this.sample = new SamplePicture(mod);
    }

    void choose(Layer layer) { chosen = layer.id; }

    Page page() {
        Config config = store.get();
        Button add = Button.of(word("add"), config.isFull() ? null : () -> menu.go(FontPages.FONTS, FontPages.ADD)).icon(Icon.PLUS);
        if (config.layers.isEmpty()) return Page.of(Block.empty(word("no_fonts"), add.main()));
        int index = config.indexOf(config.indexOf(chosen) >= 0 ? chosen : shown);
        if (index < 0) index = Math.min(place, config.layers.size() - 1);
        Layer layer = config.layers.get(index);
        shown = layer.id;
        place = index;
        List<Row> rows = new ArrayList<Row>();
        for (int i = 0; i < config.layers.size(); i++) rows.add(row(config, i).chosen(i == index));
        List<Block> settings = new ArrayList<Block>();
        Block problem = problem(layer, status(config, index));
        if (problem != null) settings.add(problem);
        settings.addAll(new FontSettings(store, mod.fonts().catalog(), layer).blocks());
        return Page.of(Block.split(Arrays.asList(Block.ordered(rows, this::move), Block.bar(add)), settings))
            .top(Block.preview(Block.Size.NORMAL, sample.of(layer.id)));
    }

    private Row row(Config config, int index) {
        Layer layer = config.layers.get(index);
        FontEntry entry = mod.fonts().catalog().find(layer.font);
        Text name = entry != null ? Text.data(entry.family) : layer.font.isEmpty() ? word("no_font") : Text.data(layer.font);
        Row row = Row.of(name, Button.more(
            Button.of(word("copy"), config.isFull() ? null : () -> copy(layer)).icon(Icon.COPY),
            Button.of(word("delete"), () -> delete(layer, name)).icon(Icon.TRASH).red().gap()))
            .id(String.valueOf(layer.id)).opens(() -> choose(layer));
        if (hasProblem(status(config, index))) return row.wrong();
        return entry == null ? row : row.drawn(images.name(entry.family));
    }

    /** The file can change while a font is dragged or its menu is open. */
    private void move(int from, int to) {
        store.edit(config -> Math.max(from, to) < config.layers.size() ? config.withLayerMoved(from, to) : config);
    }

    private void copy(Layer layer) {
        Layer copy = layer.copy();
        store.edit(config -> config.withLayerAdded(config.indexOf(layer.id) + 1, copy));
        choose(copy);
    }

    private void delete(Layer layer, Text name) {
        int index = store.get().indexOf(layer.id);
        if (index < 0) return;
        store.edit(config -> config.withoutLayer(index));
        menu.sayWithUndo(word("deleted", name));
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

    /** Null when there is none. */
    private Block problem(Layer layer, LayerStatus status) {
        if (status.withoutLetters) return Block.bar(Control.note(null, word("without_letters")));
        if (!hasProblem(status)) return null;
        if (status.state == LayerStatus.State.NOT_FOUND) return Block.bar(Control.note(null, word("not_found")));
        Runnable again = status.state == LayerStatus.State.BLOCKED
            ? () -> store.edit(config -> config.withUnblocked(FontEntry.namesThatBlock(layer.font, status.entry))) : mod.fonts()::rescan;
        return Block.bar(Control.note(null, reason(status.reason)), Button.of(word("try_again"), again));
    }

    static Text reason(LayerStatus.Reason reason) { return word("reason." + reason.name().toLowerCase(Locale.ROOT)); }
}
