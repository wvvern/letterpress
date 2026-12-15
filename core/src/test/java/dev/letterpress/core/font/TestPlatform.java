package dev.letterpress.core.font;

import dev.letterpress.core.Platform;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class TestPlatform implements Platform {
    private final File dir;
    final List<String> warnings = Collections.synchronizedList(new ArrayList<String>());
    final List<String> infos = Collections.synchronizedList(new ArrayList<String>());

    TestPlatform(File dir) {
        this.dir = dir;
    }

    @Override public String describe() { return "test"; }
    @Override public File configDir() { return dir; }
    @Override public void info(String message) { infos.add(message); }
    @Override public void warn(String message, Throwable error) { warnings.add(error == null ? message : message + ": " + error); }
    @Override public void showMessage(String message) {}
    @Override public boolean isKeyDown(String id) { return false; }
    @Override public boolean isMouseButtonDown(int button) { return false; }
    @Override public float guiScale() { return 2f; }
    @Override public void refreshFonts() {}
}
