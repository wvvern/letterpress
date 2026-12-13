package dev.letterpress.legacy;

import dev.letterpress.core.Keys;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.Platform;
import dev.letterpress.settingsui.game.MenuScreen;
import dev.letterpress.settingsui.game.SettingsMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.common.ForgeVersion;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;

import java.io.File;

final class LegacyPlatform implements Platform {
    private static final Logger LOG = LogManager.getLogger(Letterpress.MOD_ID);
    private boolean chatIsStale;

    @Override
    public String describe() {
        return "Forge " + ForgeVersion.mcVersion;
    }

    @Override
    public File configDir() {
        return new File(Game.gameDir(), "config");
    }

    @Override public void info(String message) { LOG.info(message); }

    @Override public void warn(String message, Throwable error) { LOG.warn(message, error); }

    @Override
    public void showMessage(String message) {
        Game.showMessage(message);
    }

    @Override
    public boolean isKeyDown(Keys.Key key) {
        return Keyboard.isCreated() && Keyboard.isKeyDown(key.lwjgl2);
    }

    @Override
    public void openSettings() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(new GuiSettings(mc.currentScreen));
    }

    @Override
    public String clipboard() {
        return GuiScreen.getClipboardString();
    }

    @Override
    public boolean takesStyledGlyphs() {
        return true;
    }

    @Override
    public float guiScale() {
        return new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
    }

    @Override
    public void refreshFonts() {
        LegacyFont.dropGlyphTextures();
        chatIsStale = true;
    }

    // The chat keeps its messages split into lines, as wide as they were in the old fonts. It waits for the settings screen to close,
    // because the game drops messages with an id from its history when it splits them twice, and a drag changes the fonts in each tick.
    void refreshStaleChat() {
        Minecraft mc = Minecraft.getMinecraft();
        if (!chatIsStale || mc.ingameGUI == null || mc.currentScreen instanceof MenuScreen) return;
        chatIsStale = false;
        mc.ingameGUI.getChatGUI().refreshChat();
    }
}
