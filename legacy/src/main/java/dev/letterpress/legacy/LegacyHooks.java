package dev.letterpress.legacy;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.menu.FontMenu;
import dev.letterpress.settingsui.game.SettingsMenu;

public final class LegacyHooks {
    private LegacyHooks() {}

    public static void bootstrap() {
        Letterpress mod = Letterpress.init(new LegacyPlatform());
        SettingsMenu.join(new FontMenu(mod), mod.platform()::warn);
    }

    public static void clientTick() {
        Letterpress mod = Letterpress.get();
        if (mod == null) return;
        mod.moveOldMenuKey(SettingsMenu::takeKey);
        mod.clientTick(SettingsMenu.current() != null);
        ((LegacyPlatform) mod.platform()).refreshStaleChat();
        SettingsMenu.tick();
    }
}
