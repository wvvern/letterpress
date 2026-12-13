package dev.letterpress.legacy;

import dev.letterpress.core.Letterpress;
import net.minecraft.client.Minecraft;

public final class LegacyHooks {
    private LegacyHooks() {}

    public static void bootstrap() {
        Letterpress.init(new LegacyPlatform());
    }

    public static void clientTick() {
        Letterpress mod = Letterpress.get();
        if (mod == null) return;
        mod.clientTick(Minecraft.getMinecraft().currentScreen != null);
        ((LegacyPlatform) mod.platform()).refreshStaleChat();
    }
}
