package dev.letterpress.core.font;

import dev.letterpress.core.Platform;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.LongSupplier;

// Two games with one config folder share the file, so one that starts while the other loads a font can block that font by mistake.
final class CrashGuard {
    static final String FILE = "loading.guard";
    static final long STUCK_AFTER_NANOS = 20_000_000_000L;
    private static final long MAX_BYTES = 4096;

    private final File file;
    private final Platform platform;
    private final LongSupplier nanoTime;
    private String crashed;
    private boolean loading, gameEnded;
    private long lastProgress;

    CrashGuard(File dir, Platform platform) {
        this(dir, platform, System::nanoTime);
    }

    CrashGuard(File dir, Platform platform, LongSupplier nanoTime) {
        this.file = new File(dir, FILE);
        this.platform = platform;
        this.nanoTime = nanoTime;
        this.crashed = nameLeftByTheLastRun();
        delete();
    }

    // Null when the last run ended well.
    synchronized String takeCrashed() {
        String taken = crashed;
        crashed = null;
        return taken;
    }

    synchronized void begin(String font) {
        if (gameEnded) return;
        try {
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), (font.replace('\n', ' ').replace('\r', ' ') + '\n').getBytes(StandardCharsets.UTF_8));
            loading = true;
            lastProgress = nanoTime.getAsLong();
        } catch (IOException | RuntimeException e) {
            platform.warn("Cannot write " + file + ", so a font that stops the game will not be blocked", e);
        }
    }

    synchronized void progress() {
        lastProgress = nanoTime.getAsLong();
    }

    synchronized void end() {
        if (!loading) return;
        loading = false;
        delete();
    }

    synchronized void gameEnds() {
        gameEnded = true;
        boolean stuck = nanoTime.getAsLong() - lastProgress >= STUCK_AFTER_NANOS;
        if (!stuck) end();
    }

    private String nameLeftByTheLastRun() {
        try {
            if (!file.isFile() || file.length() > MAX_BYTES) return null;
            String name = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
            return name.isEmpty() ? null : name;
        } catch (IOException | RuntimeException e) {
            platform.warn("Cannot read " + file, e);
            return null;
        }
    }

    private void delete() {
        try {
            Files.deleteIfExists(file.toPath());
        } catch (IOException | RuntimeException e) {
            platform.warn("Cannot delete " + file, e);
        }
    }
}
