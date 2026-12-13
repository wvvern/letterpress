package dev.letterpress.core.font;

import dev.letterpress.core.Platform;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/** Opens the fonts folder in the file manager of the system. */
final class FontsFolder {
    private FontsFolder() {}

    static boolean open(File folder, Platform platform) {
        folder.mkdirs();
        try {
            // With the output of the game, because nobody reads a pipe: a full one stops the file manager, and a closed one can end it.
            new ProcessBuilder(program(System.getProperty("os.name", "")), folder.getAbsolutePath()).inheritIO().start();
            return true;
        } catch (IOException | RuntimeException e) {
            platform.warn("Cannot open the folder " + folder, e);
            return false;
        }
    }

    static String program(String system) {
        String name = system.toLowerCase(Locale.ROOT);
        return name.startsWith("windows") ? "explorer.exe" : name.startsWith("mac") ? "open" : "xdg-open";
    }
}
