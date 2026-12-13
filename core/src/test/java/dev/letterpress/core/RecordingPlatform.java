package dev.letterpress.core;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class RecordingPlatform implements Platform {
    private static final CountDownLatch OPEN = new CountDownLatch(0);

    private final File configDir;
    private final Thread clientThread = Thread.currentThread();
    public final List<String> warnings = Collections.synchronizedList(new ArrayList<String>());
    public final List<String> messages = new ArrayList<String>();
    public final Set<String> keysDown = new HashSet<String>();
    public int settingsOpened;
    public int fontRefreshes;
    public float guiScale = 2f;
    private volatile CountDownLatch loaderReached = OPEN, loaderMayGoOn = OPEN;

    public RecordingPlatform(File configDir) {
        this.configDir = configDir;
    }

    @Override public String describe() { return "test"; }
    @Override public File configDir() { return configDir; }
    @Override public void warn(String message, Throwable error) { warnings.add(error == null ? message : message + ": " + error); }
    @Override public void showMessage(String message) { messages.add(message); }
    @Override public boolean isKeyDown(Keys.Key key) { return keysDown.contains(key.minecraftName); }
    @Override public void openSettings() { settingsOpened++; }
    @Override public String clipboard() { return ""; }
    @Override public boolean takesStyledGlyphs() { return true; }
    @Override public float guiScale() { return guiScale; }
    @Override public void refreshFonts() { fontRefreshes++; }

    // The font loader logs at the end of each scan: the one place where a test outside the font package can stop that thread.
    @Override
    public void info(String message) {
        if (Thread.currentThread() == clientThread) return;
        loaderReached.countDown();
        try {
            loaderMayGoOn.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void holdLoaderAtItsNextLog() {
        loaderReached = new CountDownLatch(1);
        loaderMayGoOn = new CountDownLatch(1);
    }

    public boolean loaderIsHeldWithin(long millis) throws InterruptedException {
        return loaderReached.await(millis, TimeUnit.MILLISECONDS);
    }

    public void releaseLoader() {
        loaderMayGoOn.countDown();
    }

    public void press(String keyName) {
        keysDown.add(Keys.byName(keyName).minecraftName);
    }

    public void release(String keyName) {
        keysDown.remove(Keys.byName(keyName).minecraftName);
    }
}
