package dev.letterpress.core.dev;

import dev.letterpress.core.Keys;
import dev.letterpress.settingsui.harness.MenuGame;

public interface HarnessHost {
    boolean inWorld();

    default boolean loading() { return false; }

    void openWorld(String name);

    void runCommand(String command);

    void setHudVisible(boolean visible);

    void closeScreen();

    void mouseButton(int guiX, int guiY, boolean down);

    void key(Keys.Key key, boolean down, boolean ctrl);

    // False when the window takes no text now.
    boolean character(char c);

    boolean settingsOpen();

    MenuGame menu();

    void quit();

    // Runs in every tick, so it sets only what differs; it also stops the pause without focus, which would halt the queue in a hidden window.
    void quiet();

    // Calls done with the last frame that the game drew, on any thread, now or some frames later.
    void framePixels(Harness.FramePixels done);
}
