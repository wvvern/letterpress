package dev.letterpress.core.font;

import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.dev.Png;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SpecimenTest {
    private static final String LETTERS = "Hamburgefonstiv 019 jy!", TAG = "Letterpress name tag illi";
    private static final String[] SERIF = {"Liberation Serif", "Noto Serif", "DejaVu Serif", "Times New Roman", "Georgia"};
    private static final String[] MONO = {"Liberation Mono", "DejaVu Sans Mono", "Noto Sans Mono", "Courier New", "Consolas", "Menlo"};
    private static final String[] THIN = {"Adwaita Sans Thin", "Noto Sans Thin", "Roboto Thin", "Segoe UI Light", "Helvetica Neue UltraLight"};
    private static final String[] HEAVY = {"Adwaita Sans Black", "Noto Sans Black", "Arial Black", "Roboto Black", "Impact"};
    private static final String[] PIXEL = {"Terminus", "Press Start 2P", "Silkscreen", "VT323", "Pixel Operator", "Minecraftia", "Unifont"};
    private static final int FILE_PIXELS_OF_A_GUI_PIXEL = 12;
    private static final int LINE = 13, MARGIN = 3, WIDTH = 130;
    private static final int BACKGROUND = 0x303030, GUIDE = 0x585858, FAINT_GUIDE = 0x404040;
    private static final int GAME_X_HEIGHT = 5, GAME_BASELINE = 7, GAME_LINE = 9;

    private final List<int[]> lines = new ArrayList<int[]>();
    private final List<Integer> devicePixelsOfAGuiPixel = new ArrayList<Integer>();
    private RealFonts real = RealFonts.orNull();
    private String text = LETTERS;
    private int style = GlyphSet.REGULAR;
    private boolean shadow;
    private long ink;

    private void use(String sheet, String... fontNames) {
        real = fontNames.length == 0 ? RealFonts.orNull() : RealFonts.firstOf(fontNames);
        assumeTrue(real != null, "this machine has no font for the sheet " + sheet);
    }

    private void line(Tuning tuning, int device) {
        GlyphSet set = real.glyphs(tuning, device);
        int width = WIDTH * device, height = LINE * device;
        int[] canvas = new int[width * height];
        Arrays.fill(canvas, BACKGROUND);
        for (int x = 0; x < width; x++) {
            canvas[MARGIN * device * width + x] = GUIDE;
            canvas[(MARGIN + GAME_BASELINE - GAME_X_HEIGHT) * device * width + x] = FAINT_GUIDE;
            canvas[(MARGIN + GAME_BASELINE) * device * width + x] = GUIDE;
            canvas[(MARGIN + GAME_LINE) * device * width + x] = FAINT_GUIDE;
        }
        for (int pass = shadow ? 0 : 1; pass < 2; pass++) {
            float pen = MARGIN;
            for (int i = 0; i < text.length(); i++) {
                Glyph glyph = set.glyph(text.charAt(i), style);
                assertTrue(glyph != null, "the font has '" + text.charAt(i) + "'");
                float offset = pass == 0 ? glyph.shadowOffset : 0f;
                if (!glyph.blank()) blend(canvas, width, height, glyph, device, pen + offset, MARGIN + offset, pass == 0 ? 0.25f : 1f);
                pen += glyph.advance;
            }
        }
        lines.add(canvas);
        devicePixelsOfAGuiPixel.add(device);
    }

    private void blend(int[] canvas, int width, int height, Glyph glyph, int device, float penX, float originY, float brightness) {
        int[] pixels = glyph.pixels();
        float fontPixel = device / glyph.scale;
        int left = Math.round((penX + glyph.left) * device), top = Math.round((originY + glyph.top) * device);
        int right = left + Math.round(glyph.width * fontPixel), bottom = top + Math.round(glyph.height * fontPixel);
        for (int y = Math.max(0, top); y < Math.min(height, bottom); y++) {
            for (int x = Math.max(0, left); x < Math.min(width, right); x++) {
                int source = pixels[(int) ((y - top) / fontPixel) * glyph.width + (int) ((x - left) / fontPixel)];
                float alpha = (source >>> 24) / 255f;
                ink += source >>> 24;
                int under = canvas[y * width + x], out = 0;
                for (int shift = 0; shift <= 16; shift += 8) {
                    float color = (source >> shift & 0xFF) * brightness;
                    out |= Math.round(color * alpha + (under >> shift & 0xFF) * (1f - alpha)) << shift;
                }
                canvas[y * width + x] = out;
            }
        }
    }

    private void write(String name) throws IOException {
        int lineHeight = LINE * FILE_PIXELS_OF_A_GUI_PIXEL, width = WIDTH * FILE_PIXELS_OF_A_GUI_PIXEL, height = lineHeight * lines.size();
        int[] out = new int[width * height];
        for (int i = 0; i < lines.size(); i++) {
            int[] canvas = lines.get(i);
            int device = devicePixelsOfAGuiPixel.get(i), zoom = FILE_PIXELS_OF_A_GUI_PIXEL / device;
            for (int y = 0; y < lineHeight; y++) {
                for (int x = 0; x < width; x++) out[(i * lineHeight + y) * width + x] = canvas[y / zoom * WIDTH * device + x / zoom];
            }
        }
        lines.clear();
        devicePixelsOfAGuiPixel.clear();
        File file = new File(new File(System.getProperty("user.dir"), "build/specimen"), name + ".png");
        file.getParentFile().mkdirs();
        Png.saveRgb(out, width, height, file);
        assertTrue(file.length() > 1000);
        assertTrue(ink > 0, "the lines have text");
    }

    private void everyScale(String name) throws IOException {
        for (String shown : new String[] {LETTERS, TAG}) {
            text = shown;
            for (int device = 1; device <= 4; device++) line(Tuning.DEFAULT, device);
        }
        write(name + "-scales-1-2-3-4-twice");
    }

    private void pixelated(String name) throws IOException {
        for (String shown : new String[] {LETTERS, TAG}) {
            text = shown;
            line(Tuning.DEFAULT.withPixelate(4), 4);
            line(Tuning.DEFAULT.withPixelate(2), 4);
            line(Tuning.DEFAULT.withPixelate(3), 3);
            line(Tuning.DEFAULT.withPixelate(4).withSmoothing(0), 4);
        }
        write(name + "-pixelate-4at4-2at4-3at3-4at4-smoothing-0-twice");
    }

    private void weights(String name, int device) throws IOException {
        for (int weight = -100; weight <= 100; weight += 50) line(Tuning.DEFAULT.withWeight(weight), device);
        write(name + "-weight-minus100-to-100-by-50-at-" + device);
    }

    private void smoothings(String name, int device, int pixelate) throws IOException {
        for (int smoothing = 100; smoothing >= 0; smoothing -= 25) line(Tuning.DEFAULT.withSmoothing(smoothing).withPixelate(pixelate), device);
        write(name + "-smoothing-100-to-0-by-25-at-" + device + "-pixelate-" + pixelate);
    }

    @Test
    void commonFontAtEveryScale() throws IOException {
        use("common");
        everyScale("sans");
        shadow = true;
        text = TAG;
        for (int device = 1; device <= 4; device++) line(Tuning.DEFAULT, device);
        write("sans-shadow-at-1-2-3-4");
    }

    @Test
    void commonFontPixelated() throws IOException {
        use("common");
        pixelated("sans");
    }

    @Test
    void commonFontWeights() throws IOException {
        use("common");
        weights("sans", 1);
        weights("sans", 2);
        weights("sans", 4);
    }

    @Test
    void commonFontSmoothing() throws IOException {
        use("common");
        smoothings("sans", 1, 1);
        smoothings("sans", 2, 1);
        smoothings("sans", 4, 4);
        smoothings("sans", 4, 1);
    }

    @Test
    void commonFontSizes() throws IOException {
        use("common");
        for (int device : new int[] {1, 2}) {
            for (float size : new float[] {5f, 7f, 8f, 9f, 9.5f, 10f, 12f, 16f}) line(Tuning.DEFAULT.withSize(size), device);
            write("sans-size-5-7-8-9-9.5-10-12-16-at-" + device);
        }
    }

    @Test
    void commonFontShapes() throws IOException {
        use("common");
        for (int width : new int[] {50, 75, 100, 125, 150}) line(Tuning.DEFAULT.withWidth(width), 2);
        write("sans-width-50-to-150-by-25-at-2");
        for (int slant : new int[] {-20, -10, 0, 10, 20}) line(Tuning.DEFAULT.withSlant(slant), 2);
        write("sans-slant-minus20-to-20-by-10-at-2");
        for (int spacing : new int[] {-10, -5, 0, 10, 20, 30}) line(Tuning.DEFAULT.withSpacing(spacing), 2);
        write("sans-spacing-minus10-minus5-0-10-20-30-at-2");
        for (float baseline : new float[] {-4f, -1f, -0.25f, 0f, 0.25f, 1f, 4f}) line(Tuning.DEFAULT.withBaseline(baseline), 2);
        write("sans-baseline-minus4-minus1-minus0.25-0-0.25-1-4-at-2");
        for (int styleOfLine = 0; styleOfLine < 4; styleOfLine++) {
            style = styleOfLine;
            line(Tuning.DEFAULT, 2);
            line(Tuning.DEFAULT.withPixelate(4), 4);
        }
        write("sans-regular-bold-italic-both-at-2-and-pixelated");
    }

    @Test
    void serifFont() throws IOException {
        use("serif", SERIF);
        everyScale("serif");
        pixelated("serif");
        weights("serif", 2);
        smoothings("serif", 2, 1);
    }

    @Test
    void monospaceFont() throws IOException {
        use("monospace", MONO);
        everyScale("mono");
        pixelated("mono");
        smoothings("mono", 1, 1);
    }

    @Test
    void thinFont() throws IOException {
        use("thin", THIN);
        everyScale("thin");
        weights("thin", 2);
        smoothings("thin", 2, 1);
    }

    @Test
    void heavyFont() throws IOException {
        use("heavy", HEAVY);
        everyScale("heavy");
        weights("heavy", 2);
        pixelated("heavy");
    }

    @Test
    void pixelFont() throws IOException {
        use("pixel", PIXEL);
        everyScale("pixel");
        pixelated("pixel");
    }
}
