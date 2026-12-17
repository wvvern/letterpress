package dev.letterpress.legacy.harness;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import java.util.List;

final class HarnessGame {
    private static final long SEED = 42L;

    private HarnessGame() {}

    static boolean inWorld() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.theWorld != null && mc.thePlayer != null;
    }

    static void openFlatWorld(String name) {
        WorldSettings settings = new WorldSettings(SEED, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands();
        Minecraft.getMinecraft().launchIntegratedServer(name, name, settings);
    }

    static List<EntityPlayerMP> players(MinecraftServer server) {
        return server.getConfigurationManager().playerEntityList;
    }

    static void mute() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.getSoundLevel(SoundCategory.MASTER) != 0f) mc.gameSettings.setSoundLevel(SoundCategory.MASTER, 0f);
    }
}
