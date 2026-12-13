package dev.letterpress.core.dev;

import dev.letterpress.core.Keys;
import dev.letterpress.settingsui.harness.MenuGame;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

final class FakeHost implements HarnessHost {
    boolean inWorld;
    boolean loading;
    boolean settingsOpen;
    boolean holdsFrames;
    boolean dropsCharacters;
    boolean throwsForFrames;
    boolean quit;
    int frameWidth = 4, frameHeight = 4;
    int frameColor = 0xFF808080;
    final List<String> calls = new ArrayList<>();
    private final Deque<Harness.FramePixels> heldFrames = new ArrayDeque<>();

    void giveHeldFrame() {
        give(heldFrames.remove());
    }

    private void give(Harness.FramePixels done) {
        int[] argb = new int[frameWidth * frameHeight];
        Arrays.fill(argb, frameColor);
        done.accept(frameWidth, frameHeight, argb);
    }

    @Override public boolean inWorld() { return inWorld; }

    @Override public boolean loading() { return loading; }

    @Override public void openWorld(String name) { calls.add("world " + name); }

    @Override public void runCommand(String command) { calls.add("run " + command); }

    @Override public void setHudVisible(boolean visible) { calls.add("hud " + visible); }

    @Override public void closeScreen() { calls.add("close screen"); }

    @Override
    public void mouseButton(int guiX, int guiY, boolean down) {
        calls.add("mouse " + guiX + "," + guiY + (down ? " down" : " up"));
    }

    @Override
    public void key(Keys.Key key, boolean down, boolean ctrl) {
        calls.add(key.minecraftName + (down ? " down" : " up") + (ctrl ? " with ctrl" : ""));
    }

    @Override
    public boolean character(char c) {
        calls.add("character " + c);
        return !dropsCharacters;
    }

    @Override public boolean settingsOpen() { return settingsOpen; }

    @Override public MenuGame menu() { return null; }

    @Override public void quit() { quit = true; }

    @Override public void quiet() {}

    @Override
    public void framePixels(Harness.FramePixels done) {
        if (throwsForFrames) throw new IllegalStateException("no frame");
        if (holdsFrames) heldFrames.add(done);
        else give(done);
    }

}
