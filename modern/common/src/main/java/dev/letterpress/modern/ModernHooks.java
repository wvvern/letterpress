package dev.letterpress.modern;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.menu.FontMenu;
import dev.letterpress.settingsui.game.SettingsMenu;

import java.io.File;

public final class ModernHooks {
    private ModernHooks() {}

    public static void bootstrap(String loader, File configDir) {
        Letterpress mod = Letterpress.init(new ModernPlatform(loader, configDir));
        SettingsMenu.join(new FontMenu(mod), mod.platform()::warn);
    }

    public static void clientTick() {
        Letterpress mod = Letterpress.get();
        if (mod == null) return;
        mod.moveOldMenuKey(SettingsMenu::takeKey);
        mod.clientTick(SettingsMenu.current() != null);
        ((ModernPlatform) mod.platform()).refreshStaleFonts();
        SettingsMenu.tick();
    }
}
