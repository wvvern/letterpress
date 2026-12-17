package dev.letterpress.neoforge;

import dev.letterpress.core.Letterpress;
import dev.letterpress.modern.ModernHooks;
import dev.letterpress.settingsui.game.SettingsMenu;
import net.neoforged.api.distmarker.Dist;
//? if >=1.20.5 {
import net.neoforged.fml.ModContainer;
//?} else {
/*import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.ConfigScreenHandler;
*///?}
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
//?}

//? if >=1.20.5 {
@Mod(value = Letterpress.MOD_ID, dist = Dist.CLIENT)
public final class LetterpressNeoForge {
    public LetterpressNeoForge(ModContainer container) {
        ModernHooks.bootstrap("NeoForge", FMLPaths.CONFIGDIR.get().toFile());
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> SettingsMenu.screen(parent));
    }
}
//?} else {
/*@Mod(Letterpress.MOD_ID)
public final class LetterpressNeoForge {
    public LetterpressNeoForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        ModernHooks.bootstrap("NeoForge", FMLPaths.CONFIGDIR.get().toFile());
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> SettingsMenu.screen(parent)));
    }
}
*///?}
