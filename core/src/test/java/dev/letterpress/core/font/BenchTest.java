package dev.letterpress.core.font;

import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class BenchTest {
    private static final String[] NAMES_OF_LARGE_FONTS = {"cjk", "unifont", "arial unicode", "gothic", "simsun", "yahei", "pingfang", "hiragino",
        "malgun", "han sans"};
    private static final int MAX_CANDIDATES = 12;

    private final StringBuilder report = new StringBuilder();

    private void note(String format, Object... values) {
        report.append(String.format(Locale.ROOT, format, values)).append('\n');
    }

    private static double millis(long from) {
        return (System.nanoTime() - from) / 1e6;
    }

    @Test
    void timesTheLargestFont() throws IOException {
        assumeTrue(System.getenv("LETTERPRESS_BENCH") != null, "set LETTERPRESS_BENCH to run the timing");
        RealFonts real = RealFonts.orNull();
        assumeTrue(real != null, "this machine has no font with Latin letters");
        note("java %s, %d fonts in the catalog", System.getProperty("java.version"), real.catalog.entries().size());

        FontEntry largest = fontWithTheMostCodePoints(real);
        long t = System.nanoTime();
        Face face = real.backend.open(largest);
        note("open %s: %.1f ms", largest.face, millis(t));
        t = System.nanoTime();
        OpenFont font = OpenFont.load(largest, face, real.platform, () -> {});
        int[] codePoints = codePoints(font, 0x20);
        note("loader thread, once for a font: character map and measures of %d code points: %.1f ms", codePoints.length, millis(t));

        Layer layer = new Layer(largest.face);
        GlyphSet set = FontStack.of(Collections.singletonList(new LoadedLayer(layer, font)), true).at(4f);
        for (int pass = 1; pass <= 2; pass++) {
            t = System.nanoTime();
            int found = 0;
            for (int cp = 0; cp <= 0x10FFFF; cp++) if (set.glyph(cp, GlyphSet.REGULAR) != null) found++;
            note("glyph() of every code point from 0 to 10FFFF, pass %d: %d glyphs in %.1f ms", pass, found, millis(t));
        }
        t = System.nanoTime();
        Layer tunedLayer = layer.withTuning(Tuning.DEFAULT.withWeight(30).withSlant(8));
        GlyphSet tuned = FontStack.of(Collections.singletonList(new LoadedLayer(tunedLayer, font)), true).at(4f);
        int found = 0;
        for (int cp : codePoints) if (tuned.glyph(cp, GlyphSet.REGULAR) != null) found++;
        note("glyph() of the %d code points of the font after a change of the tuning (a new stack, the same open font): %.1f ms", found, millis(t));
        t = System.nanoTime();
        found = 0;
        for (int i = 0; i < codePoints.length && found < 2000; i++) if (tuned.glyph(codePoints[i], GlyphSet.BOLD) != null) found++;
        note("glyph() of %d code points in bold, which the loader did not measure: %.1f ms", found, millis(t));

        int[] latinCodePoints = codePoints(real.font, 0x21);
        GlyphSet latin = real.glyphs(Tuning.DEFAULT, 4f);
        for (int pass = 1; pass <= 3; pass++) {
            t = System.nanoTime();
            long pixels = pixelsOfTheFirst200Pictures(latin, latinCodePoints);
            note("pictures of 200 glyphs of %s at scale 4 (%d pixels), pass %d: %.1f ms", real.entry.face, pixels, pass, millis(t));
        }
        GlyphSet heavy = real.glyphs(Tuning.DEFAULT.withWeight(50), 4f);
        t = System.nanoTime();
        pixelsOfTheFirst200Pictures(heavy, latinCodePoints);
        note("pictures of 200 glyphs with weight 50 at scale 4: %.1f ms", millis(t));

        File file = new File(new File(System.getProperty("user.dir"), "build/specimen"), "bench.txt");
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), report.toString().getBytes(StandardCharsets.UTF_8));
        assertTrue(file.length() > 0);
    }

    private static FontEntry fontWithTheMostCodePoints(RealFonts real) throws IOException {
        FontEntry largest = real.entry;
        int most = 0, candidates = 0;
        for (FontEntry entry : real.catalog.entries()) {
            String name = entry.face.toLowerCase(Locale.ROOT);
            boolean promising = false;
            for (String word : NAMES_OF_LARGE_FONTS) promising |= name.contains(word);
            if (!promising || entry.bold || entry.italic || candidates >= MAX_CANDIDATES) continue;
            candidates++;
            Face face = real.backend.open(entry);
            int count = 0;
            for (int cp = 0x20; cp <= Character.MAX_CODE_POINT; cp++) if (face.has(cp)) count++;
            if (count > most) {
                most = count;
                largest = entry;
            }
        }
        return largest;
    }

    private static int[] codePoints(OpenFont font, int from) {
        int[] out = new int[Character.MAX_CODE_POINT + 1];
        int count = 0;
        for (int cp = from; cp <= Character.MAX_CODE_POINT; cp++) if (font.has(cp)) out[count++] = cp;
        return Arrays.copyOf(out, count);
    }

    private static long pixelsOfTheFirst200Pictures(GlyphSet set, int[] codePoints) {
        long pixels = 0;
        int drawn = 0;
        for (int i = 0; i < codePoints.length && drawn < 200; i++) {
            Glyph glyph = set.glyph(codePoints[i], GlyphSet.REGULAR);
            if (glyph == null || glyph.blank()) continue;
            pixels += glyph.pixels().length;
            drawn++;
        }
        return pixels;
    }
}
