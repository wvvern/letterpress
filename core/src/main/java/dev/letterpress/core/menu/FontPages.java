package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.settingsui.api.Block;
import dev.letterpress.settingsui.api.Control;
import dev.letterpress.settingsui.api.Icon;
import dev.letterpress.settingsui.api.Menu;
import dev.letterpress.settingsui.api.Page;
import dev.letterpress.settingsui.api.Pages;
import dev.letterpress.settingsui.api.Place;
import dev.letterpress.settingsui.api.Row;
import dev.letterpress.settingsui.api.Store;

import java.util.Arrays;
import java.util.List;

import static dev.letterpress.core.menu.FontMenu.word;

/** The places of Letterpress in the menu. */
final class FontPages implements Pages {
    static final String FONTS = "fonts", ADD = "add";
    private static final String ICONS = "icons", KEYS = "keys";

    private final Letterpress mod;
    private final ChosenFonts chosen;
    private final NewFont newFont;

    FontPages(Letterpress mod, Menu menu) {
        this.mod = mod;
        FontImages images = new FontImages(mod);
        this.chosen = new ChosenFonts(mod, menu, images);
        this.newFont = new NewFont(mod, menu, images, chosen);
    }

    @Override public Store<?> store() { return mod.store(); }

    @Override
    public List<Place> places() {
        return Arrays.asList(Place.of(word("fonts"), Icon.TYPE, FONTS), Place.of(word("server_icons"), Icon.SERVER, ICONS).gap(),
            Place.of(word("keys"), Icon.KEYBOARD, KEYS));
    }

    @Override
    public Page page(List<String> path) {
        switch (path.get(0)) {
            case FONTS:
                return path.size() == 1 ? chosen.page() : mod.config().isFull() ? null : newFont.page();
            case ICONS:
                return Page.of(Block.card(Row.of(word("server_icons"), Control.choice(mod.store()
                    .part(config -> config.keepPackGlyphs, Config::withKeepPackGlyphs).withBase(() -> Config.defaults().keepPackGlyphs),
                    Arrays.asList(true, false), keep -> word(keep ? "server_icons.keep" : "server_icons.replace")))));
            case KEYS:
                return Page.of(Block.card(Row.of(word("toggle"), Control.key(FontMenu.USE_OF_THE_KEY, FontMenu.toggleKey(mod)))));
            default:
                return null;
        }
    }
}
