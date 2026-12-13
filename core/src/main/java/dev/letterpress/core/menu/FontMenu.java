package dev.letterpress.core.menu;

import dev.letterpress.core.Keys;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.settingsui.api.Icon;
import dev.letterpress.settingsui.api.InstalledMod;
import dev.letterpress.settingsui.api.Menu;
import dev.letterpress.settingsui.api.Pages;
import dev.letterpress.settingsui.api.Text;
import dev.letterpress.settingsui.api.Value;

import java.util.Collections;
import java.util.Map;

/** Letterpress in the settings menu. */
public final class FontMenu implements InstalledMod {
    static final Text USE_OF_THE_KEY = word("toggle");

    private final Letterpress mod;

    public FontMenu(Letterpress mod) {
        this.mod = mod;
    }

    static Text word(String key, Object... args) {
        return Text.of(Letterpress.MOD_ID + '.' + key, args);
    }

    @Override public String id() { return Letterpress.MOD_ID; }

    @Override public Text name() { return word("name"); }

    @Override public Icon icon() { return Icon.TYPE; }

    @Override public boolean isOn() { return mod.config().enabled; }

    @Override public void turn(boolean on) { mod.store().edit(config -> config.withEnabled(on)); }

    @Override public Pages pages(Menu menu) { return new FontPages(mod, menu); }

    @Override public Map<Text, String> keys() { return Collections.singletonMap(USE_OF_THE_KEY, toggleKey(mod.config())); }

    static Value<String> toggleKey(Letterpress mod) {
        return mod.store().part(FontMenu::toggleKey, (config, key) -> {
            String name = key == null ? Config.NO_KEY : Keys.nameOf(key);
            return name == null ? config : config.withToggleKey(name);
        });
    }

    private static String toggleKey(Config config) {
        Keys.Key key = Keys.byName(config.toggleKey);
        return key == null ? null : key.minecraftName;
    }
}
