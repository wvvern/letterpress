package dev.letterpress.core.dev;

import dev.letterpress.core.Keys;
import dev.letterpress.settingsui.harness.MenuGame;

public interface HarnessHost {
    boolean inWorld();

    default boolean loading() { return false; }

    void openWorld(String name);

    void runCommand(String command);

    void setHudVisible(boolean visible);

    void mouseButton(int guiX, int guiY, boolean down);

    void key(Keys.Key key, boolean down, boolean ctrl);

    boolean character(char c);

    MenuGame menu();

    void quit();

    // Runs each tick; also disables pause-on-lost-focus so headless windows keep ticking.
    void quiet();

    void framePixels(Harness.FramePixels done);
}
