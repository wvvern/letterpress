package dev.letterpress.fabric;

import dev.letterpress.modern.ModernHooks;
import dev.letterpress.settingsui.game.SettingsMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ObjectShare;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class LetterpressFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        shareMenu();
        ModernHooks.bootstrap("Fabric", FabricLoader.getInstance().getConfigDir().toFile());
    }

    @SuppressWarnings("unchecked")
    private static void shareMenu() {
        ObjectShare share = FabricLoader.getInstance().getObjectShare();
        Map<Object, Object> created = new ConcurrentHashMap<>();
        Object existing = share.putIfAbsent(SettingsMenu.shareKey(), created);
        SettingsMenu.share(existing instanceof Map ? (Map<Object, Object>) existing : created);
    }
}
