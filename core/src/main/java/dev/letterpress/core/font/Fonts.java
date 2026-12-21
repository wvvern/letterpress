package dev.letterpress.core.font;

import dev.letterpress.core.Platform;
import dev.letterpress.core.config.Config;

import java.io.File;
import java.util.Collections;
import java.util.List;

public final class Fonts {
    public static final String FOLDER = "fonts";
    static final String THREAD_NAME = "Letterpress fonts";

    private final Platform platform;
    private final File folder;
    private final CrashGuard guard;
    private final FontLoader loader;
    private final Thread thread;
    private final Thread atExit;
    private final Object lock = new Object();

    // Guarded by lock.
    private boolean scanWanted = true, scanRunning, lookWanted, closed;
    private Config pending, last;
    private Stack ready;
    private List<LayerStatus> status = Collections.emptyList();
    private final LinePictures lines = new LinePictures();

    private volatile Catalog catalog = Catalog.EMPTY;

    public Fonts(Platform platform, File modConfigDir, FontBackend backend) {
        this.platform = platform;
        this.folder = new File(modConfigDir, FOLDER);
        this.guard = new CrashGuard(modConfigDir, platform);
        this.loader = new FontLoader(platform, backend, guard);
        this.thread = new Thread(this::scanAndLoadUntilClosed, THREAD_NAME);
        this.thread.setDaemon(true);
        this.atExit = new Thread(guard::gameEnds, THREAD_NAME + " exit");
        try {
            Runtime.getRuntime().addShutdownHook(atExit);
        } catch (RuntimeException e) {
            platform.warn("Failed to register font crash-guard shutdown hook", e);
        }
        this.thread.start();
    }

    public void request(Config config) {
        synchronized (lock) {
            last = config;
            setPending(config);
            lock.notifyAll();
        }
    }

    public Stack takeReady() {
        synchronized (lock) {
            Stack taken = ready;
            ready = null;
            return taken;
        }
    }

    public Catalog catalog() {
        return catalog;
    }

    public boolean scanning() {
        synchronized (lock) {
            return scanWanted || scanRunning;
        }
    }

    public void rescan() {
        synchronized (lock) {
            scanWanted = true;
            if (last != null) setPending(last);
            lock.notifyAll();
        }
    }

    public void lookForNewFiles() {
        synchronized (lock) {
            lookWanted = true;
            lock.notifyAll();
        }
    }

    public LinePicture name(String family, int em, int room) { return line(family, null, em, room); }

    public LinePicture sample(String family, Language language, int em, int room) { return line(family, language, em, room); }

    private LinePicture line(String family, Language language, int em, int room) {
        Catalog.Style style = catalog.plainStyle(family);
        if (style == null) return null;
        synchronized (lock) {
            LinePicture picture = lines.ask(new LinePictures.Wanted(style.entry, language, em, room));
            if (lines.someWait()) lock.notifyAll();
            return picture;
        }
    }

    public void tick() {
        synchronized (lock) {
            lines.tick();
        }
    }

    public File folder() { return folder; }

    public boolean openFolder() {
        return FontsFolder.open(folder, platform);
    }

    public List<LayerStatus> status() {
        synchronized (lock) {
            return status;
        }
    }

    public LayerStatus status(int layer) {
        List<LayerStatus> all = status();
        return layer < all.size() ? all.get(layer) : LayerStatus.LOADING;
    }

    public String takeCrashed() {
        return guard.takeCrashed();
    }

    public void close() {
        synchronized (lock) {
            closed = true;
            lock.notifyAll();
        }
    }

    Thread thread() {
        return thread;
    }

    private void setPending(Config config) {
        pending = config;
        status = Collections.nCopies(config.layers.size(), LayerStatus.LOADING);
    }

    private void scanAndLoadUntilClosed() {
        try {
            while (true) {
                Runnable task = nextTask();
                if (task == null) return;
                task.run();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            stopWatchingTheEndOfTheGame();
        }
    }

    private Runnable nextTask() throws InterruptedException {
        synchronized (lock) {
            while (true) {
                while (!closed && !scanWanted && !lookWanted && pending == null && !lines.someWait()) lock.wait();
                if (closed) return null;
                if (scanWanted) {
                    scanWanted = false;
                    scanRunning = true;
                    return this::scan;
                }
                if (pending != null) {
                    Config request = pending;
                    pending = null;
                    return () -> load(request);
                }
                if (lookWanted) {
                    lookWanted = false;
                    return this::look;
                }
                LinePictures.Wanted line = lines.next();
                if (line != null) {
                    Config config = last;
                    return () -> draw(line, config);
                }
            }
        }
    }

    private void scan() {
        try {
            catalog = loader.scan();
        } catch (Throwable e) {
            platform.warn("Font scan failed", e);
        } finally {
            synchronized (lock) {
                scanRunning = false;
            }
        }
    }

    private void look() {
        try {
            if (loader.filesChanged()) rescan();
        } catch (RuntimeException e) {
            platform.warn("Cannot inspect fonts folder", e);
        }
    }

    private void draw(LinePictures.Wanted line, Config config) {
        LinePicture picture = loader.draw(line, config);
        synchronized (lock) {
            lines.keep(line, picture);
        }
    }

    private void load(Config config) {
        FontLoader.Loaded loaded;
        try {
            loaded = loader.load(config);
        } catch (Throwable e) {
            platform.warn("Failed to load fonts", e);
            loaded = FontLoader.failed(config, e);
        }
        synchronized (lock) {
            ready = loaded.stack;
            if (pending == null) status = loaded.status;
        }
    }

    private void stopWatchingTheEndOfTheGame() {
        try {
            Runtime.getRuntime().removeShutdownHook(atExit);
        } catch (RuntimeException ignored) {
            // Throws IllegalStateException if JVM shutdown is already in progress.
        }
    }
}
