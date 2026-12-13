package dev.letterpress.modern.harness;

import com.mojang.blaze3d.platform.Window;
import dev.letterpress.modern.KeyCodes;
import dev.letterpress.modern.mixin.MouseHandlerInvoker;
import net.minecraft.client.Minecraft;

final class HarnessMouse {
    private HarnessMouse() {}

    static void leftButton(int guiX, int guiY, boolean down) {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        MouseHandlerInvoker mouse = (MouseHandlerInvoker) mc.mouseHandler;
        double x = centerInWindowPixels(guiX, window.getScreenWidth(), window.getGuiScaledWidth());
        double y = centerInWindowPixels(guiY, window.getScreenHeight(), window.getGuiScaledHeight());
        int action = down ? HarnessWindow.PRESS : HarnessWindow.RELEASE;
        long handle = HarnessWindow.handle();
        //? if >=26.3 {
        mouse.letterpress$onMove(handle, x, y, 0, 0);
        //?} else {
        /*mouse.letterpress$onMove(handle, x, y);
        *///?}
        //? if >=1.21.9 {
        mouse.letterpress$onButton(handle, new net.minecraft.client.input.MouseButtonInfo(KeyCodes.MOUSE_BUTTON_LEFT, 0), action);
        //?} else {
        /*mouse.letterpress$onPress(handle, KeyCodes.MOUSE_BUTTON_LEFT, action, 0);
        *///?}
    }

    private static double centerInWindowPixels(int guiPixel, int windowSize, int guiSize) {
        return (guiPixel + 0.5) * windowSize / guiSize;
    }
}
