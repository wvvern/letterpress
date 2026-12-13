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
    private final NamePictures names = new NamePictures();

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
            platform.warn("Cannot watch the end of the game for the font guard", e);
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

    /** Scans again if a file of the fonts folder came, went or changed. Else nothing loads again. */
    public void lookForNewFiles() {
        synchronized (lock) {
            lookWanted = true;
            lock.notifyAll();
        }
    }

    /**
     * The name of this family in its own letters, or null while it is not drawn and for a font that cannot write it. Ask again in each tick in
     * which it is in view: only then it is drawn, and it goes soon after the last question. scale: real pixels of a GUI pixel. room: real pixels.
     */
    public NamePicture name(String family, int scale, int room) {
        Catalog.Style style = catalog.plainStyle(family);
        if (style == null) return null;
        synchronized (lock) {
            NamePicture picture = names.ask(new NamePictures.Wanted(style.entry, scale, room));
            if (names.someWait()) lock.notifyAll();
            return picture;
        }
    }

    public void tick() {
        synchronized (lock) {
            names.tick();
        }
    }

    public File folder() { return folder; }

    /** Shows the fonts folder in the file manager. False when that did not work, which is in the log. */
    public boolean openFolder() {
        return FontsFolder.open(folder, platform);
    }

    public List<LayerStatus> status() {
        synchronized (lock) {
            return status;
        }
    }

    /** Whether the layer at this place of the last request has a font, or can still get one. */
    public boolean mayLoad(int layer) {
        List<LayerStatus> all = status();
        LayerStatus.State state = layer < all.size() ? all.get(layer).state : LayerStatus.State.LOADING;
        return state == LayerStatus.State.LOADING || state == LayerStatus.State.OK;
    }

    /** The font that loaded when the last run died, given out once, or null. */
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
                boolean scan, look;
                Config request, config;
                NamePictures.Wanted name;
                synchronized (lock) {
                    while (!closed && !scanWanted && !lookWanted && pending == null && !names.someWait()) lock.wait();
                    if (closed) return;
                    scan = scanRunning = scanWanted;
                    scanWanted = false;
                    request = scan ? null : pending;
                    if (!scan) pending = null;
                    look = !scan && request == null && lookWanted;
                    if (look) lookWanted = false;
                    name = scan || look || request != null ? null : names.next();
                    config = last;
                }
                if (scan) scan();
                else if (look) look();
                else if (request != null) load(request);
                else if (name != null) draw(name, config);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            stopWatchingTheEndOfTheGame();
        }
    }

    private void scan() {
        try {
            catalog = loader.scan();
        } catch (Throwable e) {
            platform.warn("The search for fonts failed", e);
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
            platform.warn("Cannot look into the fonts folder", e);
        }
    }

    private void draw(NamePictures.Wanted name, Config config) {
        NamePicture picture = loader.draw(name, config);
        synchronized (lock) {
            names.keep(name, picture);
        }
    }

    private void load(Config config) {
        FontLoader.Loaded loaded;
        try {
            loaded = loader.load(config);
        } catch (Throwable e) {
            platform.warn("The fonts did not load", e);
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
            // removeShutdownHook throws while the JVM shuts down, when the hook runs or has run.
        }
    }
}
