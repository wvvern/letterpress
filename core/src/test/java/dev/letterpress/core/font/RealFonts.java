package dev.letterpress.core.font;

import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.awt.AwtBackend;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class RealFonts {
    private static final List<String> COMMON = Arrays.asList("DejaVu Sans", "Liberation Sans", "Arial", "Helvetica", "Noto Sans",
            "Segoe UI", "Verdana", "Tahoma", "Roboto", "Open Sans", "Cantarell", "Adwaita Sans", "Lucida Sans", "Ubuntu", "FreeSans");
    private static final String NEEDED = "AHIlgox0 .";
    private static final int MAX_TRIES = 40;

    private static RealFonts found;
    private static boolean searched;
    private static final Map<String, RealFonts> FIRST_OF = new HashMap<String, RealFonts>();

    final TestPlatform platform;
    final AwtBackend backend;
    final Catalog catalog;
    final FontEntry entry;
    final OpenFont font;

    private RealFonts(TestPlatform platform, AwtBackend backend, Catalog catalog, FontEntry entry, OpenFont font) {
        this.platform = platform;
        this.backend = backend;
        this.catalog = catalog;
        this.entry = entry;
        this.font = font;
    }

    static synchronized RealFonts orNull() {
        if (!searched) {
            searched = true;
            try {
                found = search();
            } catch (IOException | RuntimeException e) {
                found = null;
            }
        }
        return found;
    }

    static synchronized RealFonts firstOf(String... names) {
        RealFonts common = orNull();
        if (common == null) return null;
        if (FIRST_OF.containsKey(names[0])) return FIRST_OF.get(names[0]);
        RealFonts first = null;
        for (int i = 0; i < names.length && first == null; i++) {
            FontEntry entry = common.catalog.find(names[i]);
            OpenFont font = entry == null ? null : openIfItHasTheNeededCharacters(common.platform, common.backend, entry);
            if (font != null) first = new RealFonts(common.platform, common.backend, common.catalog, entry, font);
        }
        FIRST_OF.put(names[0], first);
        return first;
    }

    private static RealFonts search() throws IOException {
        File dir = Files.createTempDirectory("letterpress-test-fonts").toFile();
        dir.deleteOnExit();
        TestPlatform platform = new TestPlatform(dir);
        AwtBackend backend = new AwtBackend(platform, dir);
        Catalog catalog = backend.scan();
        for (String name : COMMON) {
            FontEntry entry = catalog.find(name);
            OpenFont font = entry == null ? null : openIfItHasTheNeededCharacters(platform, backend, entry);
            if (font != null) return new RealFonts(platform, backend, catalog, entry, font);
        }
        int tries = 0;
        for (FontEntry entry : catalog.entries()) {
            if (entry.bold || entry.italic || tries++ >= MAX_TRIES) continue;
            OpenFont font = openIfItHasTheNeededCharacters(platform, backend, entry);
            if (font != null) return new RealFonts(platform, backend, catalog, entry, font);
        }
        return null;
    }

    private static OpenFont openIfItHasTheNeededCharacters(TestPlatform platform, AwtBackend backend, FontEntry entry) {
        try {
            Face face = backend.open(entry);
            for (int i = 0; i < NEEDED.length(); i++) if (!face.has(NEEDED.charAt(i))) return null;
            return OpenFont.load(entry, face, platform, () -> {});
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    GlyphSet glyphs(Tuning tuning, float deviceScale) {
        return FontStack.of(Collections.singletonList(new LoadedLayer(new Layer(entry.face, tuning, null), font)), true).at(deviceScale);
    }
}
