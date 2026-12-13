package dev.letterpress.core.ui;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.LayerStatus;

import java.util.List;

interface EditorHost {
    Config config();

    void apply(Config next);

    boolean unsaved();

    Catalog catalog();

    boolean scanning();

    void rescan();

    // One entry for each layer of the last font request, which can be older than config().
    List<LayerStatus> status();

    String clipboard();

    static EditorHost of(final Letterpress mod) {
        return new EditorHost() {
            @Override public Config config() { return mod.config(); }
            @Override public void apply(Config next) { mod.apply(next); }
            @Override public boolean unsaved() { return mod.unsaved(); }
            @Override public Catalog catalog() { return mod.fonts().catalog(); }
            @Override public boolean scanning() { return mod.fonts().scanning(); }
            @Override public void rescan() { mod.fonts().rescan(); }
            @Override public List<LayerStatus> status() { return mod.fonts().status(); }

            @Override
            public String clipboard() {
                String text = mod.platform().clipboard();
                return text == null ? "" : text;
            }
        };
    }
}
