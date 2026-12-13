package dev.letterpress.modern;

import com.mojang.blaze3d.platform.InputConstants;
import dev.letterpress.core.Keys;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.Platform;
import dev.letterpress.settingsui.game.MenuScreen;
import dev.letterpress.settingsui.game.SettingsMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.18 {
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//?} else {
/*import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
*///?}

import java.io.File;
import java.util.HashMap;
import java.util.Map;

final class ModernPlatform implements Platform {
    private static final String MINECRAFT = /*$ minecraft*/ "26.3";
    private static final int NO_KEY_CODE = -1;
    //? if >=1.18 {
    private static final Logger LOG = LoggerFactory.getLogger(Letterpress.MOD_ID);
    //?} else {
    /*private static final Logger LOG = LogManager.getLogger(Letterpress.MOD_ID);
    *///?}

    private final String loader;
    private final File configDir;
    private final Map<String, Integer> keyCodes = new HashMap<>();
    private boolean fontsStale;

    ModernPlatform(String loader, File configDir) {
        this.loader = loader;
        this.configDir = configDir;
    }

    @Override public String describe() { return loader + " " + MINECRAFT; }

    @Override public File configDir() { return configDir; }

    @Override public void info(String message) { LOG.info(message); }

    @Override public void warn(String message, Throwable error) { LOG.warn(message, error); }

    @Override
    public void showMessage(String message) {
        Minecraft mc = Minecraft.getInstance();
        //? if >=26.1 {
        if (mc.player != null) mc.player.sendOverlayMessage(ModernScreens.text(message));
        //?} else {
        /*mc.gui.setOverlayMessage(ModernScreens.text(message), false);
        *///?}
    }

    @Override
    public boolean isKeyDown(Keys.Key key) {
        int code = keyCodes.computeIfAbsent(key.minecraftName, ModernPlatform::keyCode);
        if (code == NO_KEY_CODE) return false;
        //? if >=26.3 {
        return InputConstants.isKeyDown(code);
        //?} elif >=1.21.9 {
        /*return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
        *///?} else {
        /*return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), code);
        *///?}
    }

    private static int keyCode(String minecraftName) {
        try {
            return InputConstants.getKey(minecraftName).getValue();
        } catch (RuntimeException e) {
            return NO_KEY_CODE;
        }
    }

    @Override
    public void openSettings() {
        ModernScreens.setScreen(new SettingsScreen(SettingsMenu.current()));
    }

    @Override
    public String clipboard() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    @Override
    public boolean takesStyledGlyphs() {
        //? if >=1.21.9 {
        return true;
        //?} else {
        /*return false;
        *///?}
    }

    @Override
    public float guiScale() {
        return (float) Minecraft.getInstance().getWindow().getGuiScale();
    }

    // A call can come inside a frame, and the game has laid out text of that frame with font textures that a refresh closes.
    @Override
    public void refreshFonts() {
        fontsStale = true;
    }

    void refreshStaleFonts() {
        //? if <1.20.5
        /*if (ModernFonts.uniformChanged(Minecraft.getInstance().isEnforceUnicode())) fontsStale = true;*/
        if (!fontsStale) return;
        fontsStale = false;
        ModernFonts.refreshAll();
        chat().rescaleChat();
        relayout(SettingsMenu.current());
    }

    private static ChatComponent chat() {
        //? if >=26.2 {
        return Minecraft.getInstance().gui.hud.getChat();
        //?} else {
        /*return Minecraft.getInstance().gui.getChat();
        *///?}
    }

    private static void relayout(Screen screen) {
        boolean laidOutEachFrame = screen instanceof MenuScreen;
        if (screen == null || laidOutEachFrame) return;
        //? if >=1.21.11 {
        screen.resize(screen.width, screen.height);
        //?} else {
        /*screen.resize(Minecraft.getInstance(), screen.width, screen.height);
        *///?}
    }
}
