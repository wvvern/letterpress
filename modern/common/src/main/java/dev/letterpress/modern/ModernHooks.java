package dev.letterpress.modern;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.menu.FontMenu;
//? if >=1.21.6 {
import dev.letterpress.modern.mixin.GuiGraphicsAccessor;
import dev.letterpress.settingsui.game.GameSurface;
//?}
import dev.letterpress.settingsui.game.SettingsMenu;

import java.io.File;

public final class ModernHooks {
    private ModernHooks() {}

    public static void bootstrap(String loader, File configDir) {
        //? if >=1.21.6
        GameSurface.renderState(graphics -> ((GuiGraphicsAccessor) graphics).letterpress$guiRenderState());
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
