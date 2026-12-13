package dev.letterpress.modern;

import dev.letterpress.core.Letterpress;

import java.io.File;

public final class ModernHooks {
    private ModernHooks() {}

    public static void bootstrap(String loader, File configDir) {
        Letterpress.init(new ModernPlatform(loader, configDir));
    }

    public static void clientTick() {
        Letterpress mod = Letterpress.get();
        if (mod == null) return;
        mod.clientTick(ModernScreens.currentScreen() != null);
        ((ModernPlatform) mod.platform()).refreshStaleFonts();
    }
}
