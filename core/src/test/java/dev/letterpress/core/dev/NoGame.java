package dev.letterpress.core.dev;

import dev.letterpress.core.Keys;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.Platform;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

final class NoGame implements Platform {
    private final File configDir;

    private NoGame(File configDir) {
        this.configDir = configDir;
    }

    // The mod is one for the JVM, and its font loader writes to its folder at any time, so the folder goes when the JVM ends.
    static Letterpress mod() {
        Letterpress made = Letterpress.get();
        return made != null ? made : Letterpress.init(new NoGame(folderUntilTheJvmEnds()));
    }

    private static File folderUntilTheJvmEnds() {
        try {
            Path folder = Files.createTempDirectory("letterpress-harness-test");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try (Stream<Path> paths = Files.walk(folder)) {
                    paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
                } catch (IOException leftForTheSystem) {
                    return;
                }
            }));
            return folder.toFile();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override public String describe() { return "no game"; }

    @Override public File configDir() { return configDir; }

    @Override public void info(String message) {}

    @Override public void warn(String message, Throwable error) {}

    @Override public void showMessage(String message) {}

    @Override public boolean isKeyDown(Keys.Key key) { return false; }

    @Override public void openSettings() {}

    @Override public String clipboard() { return ""; }

    @Override public boolean takesStyledGlyphs() { return true; }

    @Override public float guiScale() { return 2f; }

    @Override public void refreshFonts() {}
}
