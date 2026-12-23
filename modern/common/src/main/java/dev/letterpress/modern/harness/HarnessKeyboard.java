package dev.letterpress.modern.harness;

import com.mojang.blaze3d.platform.InputConstants;
import dev.letterpress.core.Keys;
import dev.letterpress.modern.mixin.KeyboardHandlerInvoker;
import net.minecraft.client.Minecraft;

final class HarnessKeyboard {
    //? if >=1.17 {
    private static final int MOD_CONTROL = InputConstants.MOD_CONTROL;
    //?} else {
    /*private static final int MOD_CONTROL = org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL;
    *///?}

    private HarnessKeyboard() {}

    static void key(Keys.Key key, boolean down, boolean ctrl) {
        long window = HarnessWindow.handle();
        int code = InputConstants.getKey(key.minecraftName).getValue();
        int action = down ? HarnessWindow.PRESS : HarnessWindow.RELEASE;
        int modifiers = ctrl ? MOD_CONTROL : 0;
        //? if >=26.4 {
        // The key code of an SDL event is a scancode, and the event also has the key of the keyboard layout.
        int layoutKey = org.lwjgl.sdl.SDLKeyboard.SDL_GetKeyFromScancode(code, (short) 0, false);
        handler().letterpress$keyPress(window, action, new net.minecraft.client.input.KeyEvent(code, layoutKey, modifiers, false));
        //?} elif >=26.3 {
        /*// The key code of an SDL event is a scancode, and the event also has the key of the keyboard layout.
        int layoutKey = org.lwjgl.sdl.SDLKeyboard.SDL_GetKeyFromScancode(code, (short) 0, false);
        handler().letterpress$keyPress(window, action, new net.minecraft.client.input.KeyEvent(code, layoutKey, modifiers));
        *///?} elif >=1.21.9 {
        /*int scancode = org.lwjgl.glfw.GLFW.glfwGetKeyScancode(code);
        handler().letterpress$keyPress(window, action, new net.minecraft.client.input.KeyEvent(code, scancode, modifiers));
        *///?} else {
        /*handler().letterpress$keyPress(window, code, org.lwjgl.glfw.GLFW.glfwGetKeyScancode(code), action, modifiers);
        *///?}
    }

    static boolean character(char c) {
        long window = HarnessWindow.handle();
        //? if >=26.3 {
        if (!org.lwjgl.sdl.SDLKeyboard.SDL_TextInputActive(window)) return false;
        handler().letterpress$textInput(window, String.valueOf(c));
        //?} elif >=26.1 {
        /*handler().letterpress$charTyped(window, new net.minecraft.client.input.CharacterEvent(c));
        *///?} elif >=1.21.9 {
        /*handler().letterpress$charTyped(window, new net.minecraft.client.input.CharacterEvent(c, 0));
        *///?} else {
        /*handler().letterpress$charTyped(window, c, 0);
        *///?}
        return true;
    }

    private static KeyboardHandlerInvoker handler() {
        return (KeyboardHandlerInvoker) Minecraft.getInstance().keyboardHandler;
    }
}
