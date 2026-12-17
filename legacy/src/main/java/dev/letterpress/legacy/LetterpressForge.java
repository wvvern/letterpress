package dev.letterpress.legacy;

import dev.letterpress.core.Letterpress;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = Letterpress.MOD_ID, name = Letterpress.NAME, useMetadata = true, clientSideOnly = true,
        acceptedMinecraftVersions = "[" + net.minecraftforge.common.ForgeVersion.mcVersion + "]",
        guiFactory = "dev.letterpress.legacy.GuiFactory")
public class LetterpressForge {
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LegacyHooks.bootstrap();
    }
}
