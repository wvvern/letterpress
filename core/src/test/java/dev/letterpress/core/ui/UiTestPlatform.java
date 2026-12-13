package dev.letterpress.core.ui;

import dev.letterpress.core.Keys;
import dev.letterpress.core.Platform;

import java.io.File;

final class UiTestPlatform implements Platform {
    private final File dir;
    private String clipboard = "";

    UiTestPlatform(File dir) {
        this.dir = dir;
    }

    @Override public String describe() { return "test"; }
    @Override public File configDir() { return dir; }
    @Override public void info(String message) {}
    @Override public void warn(String message, Throwable error) {}
    @Override public void showMessage(String message) {}
    @Override public boolean isKeyDown(Keys.Key key) { return false; }
    @Override public void openSettings() {}
    @Override public String clipboard() { return clipboard; }
    @Override public boolean takesStyledGlyphs() { return true; }
    @Override public float guiScale() { return 1f; }
    @Override public void refreshFonts() {}
}
