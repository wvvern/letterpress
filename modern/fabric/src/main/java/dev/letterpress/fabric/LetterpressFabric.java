package dev.letterpress.fabric;

import dev.letterpress.modern.ModernHooks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class LetterpressFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModernHooks.bootstrap("Fabric", FabricLoader.getInstance().getConfigDir().toFile());
    }
}
