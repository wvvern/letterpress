package dev.letterpress.core.font;

import dev.letterpress.core.Platform;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

final class FontsFolder {
    private FontsFolder() {}

    static boolean open(File folder, Platform platform) {
        folder.mkdirs();
        try {
            // Inherit stdio so unread pipes cannot stall or kill the launched file manager.
            new ProcessBuilder(program(System.getProperty("os.name", "")), folder.getAbsolutePath()).inheritIO().start();
            return true;
        } catch (IOException | RuntimeException e) {
            platform.warn("Cannot open folder " + folder, e);
            return false;
        }
    }

    static String program(String system) {
        String name = system.toLowerCase(Locale.ROOT);
        return name.startsWith("windows") ? "explorer.exe" : name.startsWith("mac") ? "open" : "xdg-open";
    }
}
