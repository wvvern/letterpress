package dev.letterpress.core;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.DerivedStyles;
import dev.letterpress.core.font.Fonts;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.core.font.LayerStatus;
import dev.letterpress.core.font.Stack;
import dev.letterpress.core.font.awt.AwtBackend;
import dev.letterpress.core.text.Sample;
import dev.letterpress.core.text.SampleView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// After init(), only get() and glyphs() may be called off the client thread.
public final class Letterpress {
    public static final String MOD_ID = "letterpress";
    public static final String NAME = "Letterpress";
    private static final int TICKS_BETWEEN_FILE_CHECKS = 20;

    private static volatile Letterpress instance;

    private final Platform platform;
    private final ConfigFile file;
    private final Fonts fonts;
    private final HotKeys hotKeys = new HotKeys();
    private volatile Config config;
    private Stack stack = Stack.EMPTY;
    private boolean olderFontsHidden;
    private volatile GlyphSet shownGlyphs;
    private int ticks;
    private final SampleView samples = new SampleView();
    private GlyphSet derivedFrom, derived;

    Letterpress(Platform platform) {
        this.platform = platform;
        File dir = new File(platform.configDir(), MOD_ID);
        this.file = new ConfigFile(dir, platform);
        Config loaded = file.loadOrCreate();
        this.fonts = new Fonts(platform, dir, new AwtBackend(platform, new File(dir, Fonts.FOLDER)));
        this.config = blockCrashedFont(loaded);
        fonts.request(config);
    }

    public static synchronized Letterpress init(Platform platform) {
        if (instance == null) {
            instance = new Letterpress(platform);
            DevMode.install(instance);
            platform.info(NAME + " ready on " + platform.describe());
        }
        return instance;
    }

    public static Letterpress get() {
        return instance;
    }

    // Null while the game's own fonts draw everything. It changes only in clientTick, right before Platform.refreshFonts().
    public static GlyphSet glyphs() {
        Letterpress mod = instance;
        return mod == null ? null : mod.shownGlyphs();
    }

    public Platform platform() { return platform; }

    public Config config() { return config; }

    public boolean unsaved() { return file.unsaved(); }

    public Fonts fonts() { return fonts; }

    public void apply(Config next) {
        Config known = config;
        loadFileEdit();
        boolean nextChangesAnOlderConfig = config != known;
        if (!nextChangesAnOlderConfig) commit(next);
    }

    public void clientTick(boolean screenOpen) {
        DevMode.hooks().tick();
        if (++ticks % TICKS_BETWEEN_FILE_CHECKS == 0) {
            loadFileEdit();
            fonts.lookForNewFiles();
        }
        for (HotKeys.Action action : hotKeys.pressed(config, platform::isKeyDown)) {
            if (!screenOpen) perform(action);
        }
        publishGlyphs();
    }

    /**
     * The sample text in the font of this layer, also while the mod is off. What the font does not have comes from the other layers, and then
     * from the game. Null before the first one is ready; while fonts load, the last one stays. Sizes are GUI pixels.
     */
    public Sample sample(int layerId, float width, float height, int scale, Sample.GameFont game) {
        int index = config.indexOf(layerId);
        Layer layer = index < 0 ? null : config.layers.get(index);
        Stack first = layer == null ? null : stack.startingWith(layer);
        if (first == null && layer != null && fonts.mayLoad(index)) return samples.last();
        GlyphSet glyphs = (first != null ? first : stack).at(scale);
        if (glyphs == null) glyphs = GlyphSet.NONE;
        if (!platform.takesStyledGlyphs()) glyphs = styles(glyphs);
        return samples.show(glyphs, game, width, height, scale, first != null ? layer.tuning.size : Tuning.DEFAULT.size);
    }

    private GlyphSet styles(GlyphSet glyphs) {
        if (derivedFrom != glyphs) derived = new DerivedStyles(glyphs);
        derivedFrom = glyphs;
        return derived;
    }

    GlyphSet shownGlyphs() {
        return shownGlyphs;
    }

    private Config blockCrashedFont(Config loaded) {
        String crashed = fonts.takeCrashed();
        if (crashed == null) return loaded;
        List<String> blocked = new ArrayList<String>(loaded.blocked);
        blocked.add(crashed);
        Config next = loaded.withBlocked(blocked);
        file.save(next);
        platform.warn("The game stopped while the font " + crashed + " loaded, so it stays off until it is unblocked in the settings", null);
        return next;
    }

    private void loadFileEdit() {
        if (!file.changedOnDisk()) return;
        Optional<Config> edited = file.load();
        if (!edited.isPresent()) {
            platform.showMessage(NAME + ": the config file is not valid, see the log");
        } else if (!edited.get().equals(config)) {
            adopt(edited.get().withIdsOf(config));
            platform.showMessage(NAME + ": config file loaded" + (file.understood() ? "" : ", but not all of it is understood, see the log"));
        }
    }

    private void commit(Config next) {
        if (next.equals(config)) return;
        file.save(next);
        adopt(next);
    }

    private void adopt(Config next) {
        if (!loadsSameFonts(config, next)) {
            fonts.request(next);
            boolean oldFontsStayOnScreen = config.enabled && next.enabled;
            if (!oldFontsStayOnScreen) olderFontsHidden = true;
        }
        config = next;
    }

    private static boolean loadsSameFonts(Config a, Config b) {
        return a.layers.equals(b.layers) && a.blocked.equals(b.blocked) && a.keepPackGlyphs == b.keepPackGlyphs;
    }

    private void perform(HotKeys.Action action) {
        if (action == HotKeys.Action.SETTINGS) platform.openSettings();
        if (action == HotKeys.Action.TOGGLE) {
            loadFileEdit();
            commit(config.withEnabled(!config.enabled));
            platform.showMessage(NAME + (config.enabled ? " on" : " off") + (unsaved() ? ", not saved, see the log" : ""));
        }
    }

    private void publishGlyphs() {
        takeLoadedFonts();
        GlyphSet next = wantedGlyphs();
        if (next == shownGlyphs) return;
        shownGlyphs = next;
        platform.refreshFonts();
    }

    private void takeLoadedFonts() {
        // Asked before the stack is taken: fonts that finish between the two calls show one tick late, and never an older stack in their place.
        boolean requestedFontsLoaded = requestedFontsLoaded();
        Stack ready = fonts.takeReady();
        if (ready != null) stack = ready;
        if (requestedFontsLoaded) olderFontsHidden = false;
    }

    private boolean requestedFontsLoaded() {
        for (LayerStatus layer : fonts.status()) if (layer.state == LayerStatus.State.LOADING) return false;
        return true;
    }

    private GlyphSet wantedGlyphs() {
        if (!config.enabled || config.layers.isEmpty() || olderFontsHidden) return null;
        return stack.at(platform.guiScale());
    }
}
