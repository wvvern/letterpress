package dev.letterpress.core.ui;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.LayerStatus;

import java.util.ArrayList;
import java.util.List;

final class FakeHost implements EditorHost {
    Config config = Config.defaults();
    final List<Config> applied = new ArrayList<Config>();
    Catalog catalog = catalog(0);
    boolean scanning;
    boolean unsaved;
    int rescans;
    List<LayerStatus> status;
    List<LayerStatus> statusAfterApply;
    // As Letterpress.apply: an edit of the file that nothing has loaded yet wins over the change that arrives first.
    Config editedFile;
    String clipboard = "";

    static FakeHost with(String... fonts) {
        FakeHost host = new FakeHost();
        List<Layer> layers = new ArrayList<Layer>();
        for (String font : fonts) layers.add(new Layer(font));
        host.config = Config.defaults().withLayers(layers);
        return host;
    }

    static Catalog catalog(int extraFamilies) {
        List<FontEntry> entries = new ArrayList<FontEntry>();
        entries.add(new FontEntry("Inter", "Inter", null, false, false));
        entries.add(new FontEntry("Inter Bold", "Inter", null, true, false));
        entries.add(new FontEntry("Inter Italic", "Inter", null, false, true));
        entries.add(new FontEntry("Inter Medium", "Inter", null, false, false));
        entries.add(new FontEntry("DejaVu Sans", "DejaVu Sans", null, false, false));
        entries.add(new FontEntry("DejaVu Sans Bold", "DejaVu Sans", null, true, false));
        entries.add(new FontEntry("DejaVu Serif", "DejaVu Serif", null, false, false));
        entries.add(new FontEntry("Pixel Operator", "Pixel Operator", "PixelOperator.ttf", false, false));
        for (int i = 0; i < extraFamilies; i++) {
            String name = "Extra " + (i < 10 ? "0" : "") + i;
            entries.add(new FontEntry(name, name, null, false, false));
        }
        return new Catalog(entries);
    }

    static List<LayerStatus> statuses(LayerStatus.State... states) {
        List<LayerStatus> out = new ArrayList<LayerStatus>();
        for (LayerStatus.State state : states) out.add(new LayerStatus(state, null, reason(state)));
        return out;
    }

    // As of the loader, which gives a reason for each font that does not draw.
    static String reason(LayerStatus.State state) {
        return state == LayerStatus.State.OK || state == LayerStatus.State.LOADING ? null
                : "No font named \"Inter\" is installed or in the fonts folder";
    }

    @Override public Config config() { return config; }

    @Override
    public void apply(Config next) {
        if (editedFile != null) {
            config = editedFile;
            editedFile = null;
            return;
        }
        config = next;
        applied.add(next);
        if (statusAfterApply != null) status = statusAfterApply;
    }

    @Override public boolean unsaved() { return unsaved; }
    @Override public Catalog catalog() { return catalog; }
    @Override public boolean scanning() { return scanning; }
    @Override public void rescan() { rescans++; }

    @Override
    public List<LayerStatus> status() {
        if (status != null) return status;
        List<LayerStatus> allOk = new ArrayList<LayerStatus>();
        for (Layer layer : config.layers) allOk.add(new LayerStatus(LayerStatus.State.OK, catalog.find(layer.font), null));
        return allOk;
    }

    @Override public String clipboard() { return clipboard; }
}
