package dev.letterpress.core.font;

import dev.letterpress.core.Platform;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class FontLoader {
    static final class Loaded {
        final Stack stack;
        final List<LayerStatus> status;

        Loaded(Stack stack, List<LayerStatus> status) {
            this.stack = stack;
            this.status = Collections.unmodifiableList(status);
        }
    }

    private final Platform platform;
    private final FontBackend backend;
    private final CrashGuard guard;
    private Catalog catalog = Catalog.EMPTY;
    private Map<FontEntry, OpenFont> open = new IdentityHashMap<FontEntry, OpenFont>();

    FontLoader(Platform platform, FontBackend backend, CrashGuard guard) {
        this.platform = platform;
        this.backend = backend;
        this.guard = guard;
    }

    boolean filesChanged() {
        return backend.filesChanged();
    }

    Catalog scan() {
        catalog = backend.scan();
        platform.info("Found " + catalog.entries().size() + " fonts in " + catalog.families().size() + " families"
                + (catalog.rejected().isEmpty() ? "" : "; not usable in the fonts folder: " + catalog.rejected()));
        return catalog;
    }

    Loaded load(Config config) {
        Map<FontEntry, OpenFont> used = new IdentityHashMap<FontEntry, OpenFont>();
        List<LoadedLayer> loaded = new ArrayList<LoadedLayer>();
        List<LayerStatus> status = new ArrayList<LayerStatus>();
        for (Layer layer : config.layers) {
            LayerStatus resolved = resolve(config, layer.font);
            if (resolved.state == LayerStatus.State.OK) {
                try {
                    OpenFont font = used.get(resolved.entry);
                    if (font == null) font = open.get(resolved.entry);
                    if (font == null) font = open(resolved.entry);
                    used.put(resolved.entry, font);
                    loaded.add(new LoadedLayer(layer, font));
                    resolved = LayerStatus.loaded(resolved.entry, font);
                } catch (Throwable e) {
                    platform.warn("The font " + resolved.entry.face + " did not load", e);
                    resolved = new LayerStatus(LayerStatus.State.FAILED, resolved.entry, didNotLoad(e), LayerStatus.Reason.IN_LOG);
                }
            }
            status.add(resolved);
        }
        open = used;
        return new Loaded(FontStack.of(loaded, config.keepPackGlyphs), status);
    }

    /**
     * Null for a font that cannot write the text, that fails or that stopped the game before. A font without the letters also has no
     * picture of its name, because the few that it has can be a logo.
     */
    LinePicture draw(LinePictures.Wanted wanted, Config config) {
        FontEntry entry = wanted.entry;
        if (config != null && blockedName(config, entry.face, entry) != null) return null;
        guard.begin(guardName(entry));
        try {
            Face face = backend.open(entry);
            if (wanted.language == null && !LatinText.hasLetters(cp -> hasShape(face, cp))) return null;
            String text = wanted.language == null ? entry.family : wanted.language.sample(cp -> hasShape(face, cp));
            return LinePicture.draw(face, text, wanted.em, wanted.room);
        } catch (Throwable e) {
            platform.warn("The font " + entry.face + " could not draw its sample", e);
            return null;
        } finally {
            guard.end();
        }
    }

    /** Not so for the letters of a font of color pictures. */
    private static boolean hasShape(Face face, int codePoint) {
        Measures measures = face.has(codePoint) ? face.measure(codePoint, GlyphSet.REGULAR) : null;
        return measures != null && measures.hasOutline();
    }

    static Loaded failed(Config config, Throwable error) {
        LayerStatus failed = new LayerStatus(LayerStatus.State.FAILED, null, didNotLoad(error), LayerStatus.Reason.IN_LOG);
        return new Loaded(Stack.EMPTY, Collections.nCopies(config.layers.size(), failed));
    }

    private LayerStatus resolve(Config config, String font) {
        if (font.isEmpty()) return new LayerStatus(LayerStatus.State.NOT_FOUND, null, "No font is chosen");
        FontEntry entry = catalog.find(font);
        String blocked = blockedName(config, font, entry);
        if (blocked != null) {
            return new LayerStatus(LayerStatus.State.BLOCKED, entry,
                    "The game stopped while \"" + blocked + "\" loaded. It stays off until it is unblocked.",
                    LayerStatus.Reason.GAME_STOPPED);
        }
        if (entry != null) return new LayerStatus(LayerStatus.State.OK, entry, null);
        String rejection = catalog.rejected().get(font);
        return rejection != null ? new LayerStatus(LayerStatus.State.FAILED, null, "The file " + font + " is " + rejection,
                FontFileCheck.reasonOf(rejection))
                : new LayerStatus(LayerStatus.State.NOT_FOUND, null, "No font named \"" + font + "\" is installed or in the fonts folder");
    }

    private OpenFont open(FontEntry entry) throws IOException {
        guard.begin(guardName(entry));
        try {
            return OpenFont.load(entry, backend.open(entry), platform, guard::progress);
        } finally {
            guard.end();
        }
    }

    private static String guardName(FontEntry entry) {
        return entry.fromFile() ? entry.fileName : entry.face;
    }

    private static String blockedName(Config config, String layerFont, FontEntry entry) {
        for (String name : FontEntry.namesThatBlock(layerFont, entry)) if (config.isBlocked(name)) return name;
        return null;
    }

    private static String didNotLoad(Throwable error) {
        String message = error.getMessage();
        return "The font did not load: " + (message == null || message.isEmpty() ? error.getClass().getSimpleName() : message);
    }
}
