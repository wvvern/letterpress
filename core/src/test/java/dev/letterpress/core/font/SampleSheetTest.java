package dev.letterpress.core.font;

import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.dev.Png;
import dev.letterpress.core.text.Sample;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Writes build/specimen/sample-*.png to look at. */
class SampleSheetTest {
    private static final int WIDTH = 352, HEIGHT = 60, GROUND = 0x1B2330, GAP = 8;

    private static void sheet(String name, Tuning tuning, boolean derived, int... scales) throws IOException {
        RealFonts sans = RealFonts.orNull(), other = RealFonts.firstOf("Noto Sans CJK JP", "Noto Serif", "DejaVu Serif");
        assumeTrue(sans != null && other != null, "this machine has no fonts");
        List<LoadedLayer> layers = new ArrayList<LoadedLayer>();
        for (RealFonts font : new RealFonts[] {sans, other}) layers.add(new LoadedLayer(new Layer(font.entry.face, tuning, null), font.font));
        int widest = 0, high = 0;
        List<Sample> samples = new ArrayList<Sample>();
        for (int scale : scales) {
            GlyphSet glyphs = FontStack.of(layers, true).at(scale);
            samples.add(Sample.draw(derived ? new DerivedStyles(glyphs) : glyphs, text -> 6f, WIDTH, HEIGHT, scale, tuning.size));
        }
        for (Sample sample : samples) {
            widest = Math.max(widest, sample.width);
            high += sample.height + GAP;
        }
        int[] sheet = new int[widest * high];
        Arrays.fill(sheet, GROUND);
        int top = 0;
        for (Sample sample : samples) {
            for (int i = 0; i < sample.argb.length; i++) {
                int at = (top + i / sample.width) * widest + i % sample.width, alpha = sample.argb[i] >>> 24;
                for (int shift = 0; shift <= 16; shift += 8) {
                    int under = sheet[at] >> shift & 0xFF, over = sample.argb[i] >> shift & 0xFF;
                    sheet[at] = sheet[at] & ~(0xFF << shift) | (under * (255 - alpha) + over * alpha) / 255 << shift;
                }
            }
            top += sample.height + GAP;
        }
        File file = new File(new File(System.getProperty("user.dir"), "build/specimen"), "sample-" + name + ".png");
        file.getParentFile().mkdirs();
        Png.saveRgb(sheet, widest, high, file);
        assertTrue(file.length() > 1000);
    }

    @Test
    void scales() throws IOException {
        sheet("scales", Tuning.DEFAULT, false, 1, 2, 3, 4);
    }

    @Test
    void pixelatedLargeAndTinted() throws IOException {
        sheet("pixelated", Tuning.DEFAULT.withPixelate(3).withSize(12f).withColor(0xFFD080), false, 3, 4);
    }

    @Test
    void stylesOfTheGame() throws IOException {
        sheet("derived-styles", Tuning.DEFAULT, true, 1, 2, 3, 4);
    }
}
