package dev.letterpress.modern;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.Platform;
import dev.letterpress.settingsui.game.MenuScreen;
import dev.letterpress.settingsui.game.SettingsMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if >=1.18 {
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//?} else {
/*import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
*///?}

import java.io.File;

final class ModernPlatform implements Platform {
    private static final String MINECRAFT = /*$ minecraft*/ "26.3";
    //? if >=1.18 {
    private static final Logger LOG = LoggerFactory.getLogger(Letterpress.MOD_ID);
    //?} else {
    /*private static final Logger LOG = LogManager.getLogger(Letterpress.MOD_ID);
    *///?}

    private final String loader;
    private final File configDir;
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
        if (mc.player != null) mc.player.sendOverlayMessage(text(message));
        //?} else {
        /*mc.gui.setOverlayMessage(text(message), false);
        *///?}
    }

    private static Component text(String text) {
        //? if >=1.19 {
        return Component.literal(text);
        //?} else {
        /*return new net.minecraft.network.chat.TextComponent(text);
        *///?}
    }

    @Override public boolean isKeyDown(String id) { return SettingsMenu.isDown(id); }

    // The library polls only keys. button: as GLFW counts, where SDL has the middle button before the right one.
    @Override
    public boolean isMouseButtonDown(int button) {
        //? if >=26.3 {
        int sdlButton = button == 1 ? 3 : button == 2 ? 2 : button + 1;
        int down = org.lwjgl.sdl.SDLMouse.SDL_GetMouseState((java.nio.FloatBuffer) null, (java.nio.FloatBuffer) null);
        return sdlButton <= Integer.SIZE && (down & 1 << (sdlButton - 1)) != 0;
        //?} elif >=1.21.9 {
        /*long window = Minecraft.getInstance().getWindow().handle();
        return button <= org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LAST
            && org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, button) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        *///?} else {
        /*long window = Minecraft.getInstance().getWindow().getWindow();
        return button <= org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LAST
            && org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, button) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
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
