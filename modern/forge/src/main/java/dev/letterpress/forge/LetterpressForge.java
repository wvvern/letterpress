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

@Mod(Letterpress.MOD_ID)
public final class LetterpressForge {
    public LetterpressForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        ModernHooks.bootstrap("Forge", FMLPaths.CONFIGDIR.get().toFile());
        //? if >=1.19 {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> SettingsMenu.screen(parent)));
        //?} else {
        /*ForgeOldConfig.register();
        *///?}
    }
}
