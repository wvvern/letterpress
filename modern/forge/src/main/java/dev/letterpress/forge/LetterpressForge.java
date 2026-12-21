package dev.letterpress.forge;

import dev.letterpress.core.Letterpress;
import dev.letterpress.modern.ModernHooks;
import dev.letterpress.settingsui.game.SettingsMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
//? if >=1.19 {
import net.minecraftforge.client.ConfigScreenHandler;
//?}
import org.spongepowered.asm.service.IGlobalPropertyService;
import org.spongepowered.asm.service.IPropertyKey;
import org.spongepowered.asm.service.MixinService;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mod(Letterpress.MOD_ID)
public final class LetterpressForge {
    public LetterpressForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        shareMenu();
        ModernHooks.bootstrap("Forge", FMLPaths.CONFIGDIR.get().toFile());
        //? if >=1.19 {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> SettingsMenu.screen(parent)));
        //?} else {
        /*ForgeOldConfig.register();
        *///?}
    }

    @SuppressWarnings("unchecked")
    private static void shareMenu() {
        IGlobalPropertyService board = MixinService.getGlobalPropertyService();
        synchronized (board) {
            IPropertyKey key = board.resolveKey(SettingsMenu.shareKey());
            Object existing = board.getProperty(key);
            if (existing instanceof Map) {
                SettingsMenu.share((Map<Object, Object>) existing);
                return;
            }
            Map<Object, Object> created = new ConcurrentHashMap<>();
            board.setProperty(key, created);
            SettingsMenu.share(created);
        }
    }
}
