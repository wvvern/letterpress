package dev.letterpress.core.ui;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.LayerStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

final class Session {
    static final int NONE = -1;

    private final EditorHost host;
    private final Runnable relayout;
    private int selected;
    private int selectionId;
    private List<Layer> knownLayers;
    private int latinLayer = NONE;

    Session(EditorHost host, Runnable relayout) {
        this.host = host;
        this.relayout = relayout;
        this.knownLayers = host.config().layers;
    }

    EditorHost host() { return host; }

    Config config() { return host.config(); }

    void relayout() { relayout.run(); }

    boolean followLayersFromOutside() {
        List<Layer> now = config().layers;
        if (now.equals(knownLayers)) return false;
        knownLayers = now;
        selectAfterLayersChanged(selected);
        return true;
    }

    int selected() {
        return selected < config().layers.size() ? selected : NONE;
    }

    Layer selectedLayer() {
        int index = selected();
        return index == NONE ? null : config().layers.get(index);
    }

    int selectionId() { return selectionId; }

    void select(int index) {
        selected = index;
        selectionId++;
        relayout();
    }

    // False when nothing changed, and when the host took an edit of its file instead: the next draw then follows the layers of the file.
    boolean edit(UnaryOperator<Config> change) {
        Config now = host.config();
        Config next = change.apply(now);
        if (next.equals(now)) return false;
        host.apply(next);
        relayout();
        if (!config().equals(next)) return false;
        knownLayers = next.layers;
        return true;
    }

    void editSelected(UnaryOperator<Layer> change) {
        int index = selected();
        if (index != NONE) edit(c -> c.withLayer(index, change.apply(c.layers.get(index))));
    }

    boolean addLayer() {
        if (config().layers.size() >= Config.MAX_LAYERS) return false;
        boolean added = edit(c -> {
            List<Layer> layers = new ArrayList<Layer>(c.layers);
            layers.add(new Layer(""));
            return c.withLayers(layers);
        });
        if (added) selectAfterLayersChanged(config().layers.size() - 1);
        return added;
    }

    void moveSelected(int by) {
        int from = selected(), to = from + by;
        if (from == NONE || to < 0 || to >= config().layers.size()) return;
        boolean moved = edit(c -> {
            List<Layer> layers = new ArrayList<Layer>(c.layers);
            layers.set(from, c.layers.get(to));
            layers.set(to, c.layers.get(from));
            return c.withLayers(layers);
        });
        if (moved) selectAfterLayersChanged(to);
    }

    void removeSelected() {
        int index = selected();
        if (index == NONE) return;
        boolean removed = edit(c -> {
            List<Layer> layers = new ArrayList<Layer>(c.layers);
            layers.remove(index);
            return c.withLayers(layers);
        });
        if (removed) selectAfterLayersChanged(index);
    }

    private void selectAfterLayersChanged(int index) {
        selected = Math.max(0, Math.min(index, config().layers.size() - 1));
        selectionId++;
    }

    LayerStatus status(int index) {
        List<LayerStatus> statuses = host.status();
        return index < statuses.size() ? statuses.get(index) : LayerStatus.LOADING;
    }

    // The screen is drawn in the fonts that it edits, and its own words are Latin letters. While the fonts load, the layer
    // of the loader's last answer still draws them.
    float sizeOfTheScreenText() {
        Config config = config();
        List<LayerStatus> statuses = host.status();
        boolean answered = statuses.size() == config.layers.size();
        for (LayerStatus status : statuses) answered &= status.state != LayerStatus.State.LOADING;
        if (answered) {
            latinLayer = NONE;
            for (int i = config.layers.size() - 1; i >= 0; i--) {
                if (statuses.get(i).state == LayerStatus.State.OK && config.layers.get(i).takes('A')) latinLayer = i;
            }
        }
        boolean draws = config.enabled && latinLayer != NONE && latinLayer < config.layers.size();
        return draws ? config.layers.get(latinLayer).tuning.size : Ui.GAME_EM;
    }

    void unblockSelected() {
        int index = selected();
        if (index == NONE) return;
        List<String> names = FontEntry.namesThatBlock(config().layers.get(index).font, status(index).entry);
        edit(c -> {
            List<String> stillBlocked = new ArrayList<String>();
            for (String blocked : c.blocked) if (!containsIgnoreCase(names, blocked)) stillBlocked.add(blocked);
            return c.withBlocked(stillBlocked);
        });
    }

    private static boolean containsIgnoreCase(List<String> names, String name) {
        for (String n : names) if (n.equalsIgnoreCase(name)) return true;
        return false;
    }
}
