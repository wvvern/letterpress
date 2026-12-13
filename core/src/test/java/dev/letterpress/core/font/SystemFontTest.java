package dev.letterpress.core.font;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.awt.AwtBackend;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SystemFontTest {
    private static final String TEXT = "Hamburgefonstiv 0123, lI.";
    private static final float EPS = 1e-3f;
    private static final int FAINT = 64;

    private RealFonts real;

    @BeforeEach
    void findFont() {
        real = RealFonts.orNull();
        assumeTrue(real != null, "this machine has no font with Latin letters");
    }

    private static long ink(Glyph glyph) {
        long sum = 0;
        for (int pixel : glyph.pixels()) sum += pixel >>> 24;
        return sum;
    }

    private static long ink(GlyphSet set, String text, int style) {
        long sum = 0;
        for (int i = 0; i < text.length(); i++) sum += ink(set.glyph(text.charAt(i), style));
        return sum;
    }

    private static float middleOfInk(Glyph glyph, int firstRow, int rows) {
        int[] pixels = glyph.pixels();
        double sum = 0, weight = 0;
        for (int y = firstRow; y < firstRow + rows; y++) {
            for (int x = 0; x < glyph.width; x++) {
                int alpha = pixels[y * glyph.width + x] >>> 24;
                sum += (x + 0.5) * alpha;
                weight += alpha;
            }
        }
        assertTrue(weight > 0, "the rows have ink");
        return glyph.left + (float) (sum / weight) / glyph.scale;
    }

    private static void assertWhole(float value, String what) {
        assertEquals(Math.round(value), value, EPS, what + " is a whole number of font pixels");
    }

    @Test
    void aRealFontOfColorEmojiTakesNoDigitAndNoSpace() throws java.io.IOException {
        FontEntry emoji = real.catalog.find("Noto Color Emoji");
        assumeTrue(emoji != null, "this machine has no Noto Color Emoji");
        LoadedLayer first = new LoadedLayer(new Layer("Noto Color Emoji"), OpenFont.load(emoji, real.backend.open(emoji), real.platform, () -> {}));
        GlyphSet alone = real.glyphs(Tuning.DEFAULT, 2f);
        GlyphSet both = FontStack.of(Arrays.asList(first, new LoadedLayer(new Layer(real.entry.face), real.font)), true).at(2f);
        for (char c : TEXT.toCharArray()) {
            assertEquals(alone.glyph(c, GlyphSet.REGULAR).advance, both.glyph(c, GlyphSet.REGULAR).advance, EPS, "advance of " + c);
            assertEquals(ink(alone.glyph(c, GlyphSet.REGULAR)), ink(both.glyph(c, GlyphSet.REGULAR)), "ink of " + c);
        }
    }

    @Test
    void theCatalogHasTheFontsOfTheSystemWithoutTheOnesTheJvmMakesUp() {
        assertFalse(real.catalog.entries().isEmpty());
        for (FontEntry entry : real.catalog.entries()) {
            assertFalse(entry.face.isEmpty());
            assertFalse(entry.family.isEmpty());
            assertFalse(Arrays.asList("dialog", "dialoginput", "sansserif", "serif", "monospaced").contains(entry.family.toLowerCase(Locale.ROOT)),
                    entry.face);
            assertFalse(entry.fromFile());
        }
        assertSame(real.entry, real.catalog.find(real.entry.face));
        assertNotNull(real.catalog.find(real.entry.family));
        assertTrue(real.platform.warnings.isEmpty(), real.platform.warnings.toString());
    }

    @Test
    void everyMeasureIsOnTheFontPixelGrid() {
        for (float device : new float[] {1f, 2f, 3f, 4f}) {
            for (int pixelate : new int[] {1, 2, 3}) {
                float scale = device / Math.min(pixelate, device);
                GlyphSet set = real.glyphs(Tuning.DEFAULT.withPixelate(pixelate).withSize(9.5f).withSpacing(3).withWeight(20), device);
                for (int i = 0; i < TEXT.length(); i++) {
                    Glyph glyph = set.glyph(TEXT.charAt(i), GlyphSet.REGULAR);
                    assertNotNull(glyph, "the font has '" + TEXT.charAt(i) + "'");
                    assertEquals(scale, glyph.scale, EPS);
                    assertWhole(glyph.advance * scale, "the advance");
                    assertWhole(glyph.left * scale, "the left edge");
                    assertWhole(glyph.top * scale, "the top edge");
                    assertWhole(glyph.shadowOffset * scale, "the shadow offset");
                    assertWhole(glyph.boldOffset * scale, "the bold offset");
                    assertTrue(glyph.advance > 0f);
                    assertEquals(glyph.width * glyph.height, glyph.pixels().length);
                }
            }
        }
    }

    @Test
    void noInkFallsOutsideThePicture() {
        Tuning[] tunings = {Tuning.DEFAULT, Tuning.DEFAULT.withWeight(100), Tuning.DEFAULT.withWeight(-30).withSlant(20),
            Tuning.DEFAULT.withSlant(-20).withWidth(150).withWeight(40), Tuning.DEFAULT.withSize(16f).withWidth(50)};
        int pad = 3, checked = 0;
        for (Tuning tuning : tunings) {
            for (float device : new float[] {1f, 3f}) {
                for (int cp = 0x21; cp < 0x250; cp++) {
                    for (int style : new int[] {GlyphSet.REGULAR, GlyphSet.BOLD | GlyphSet.ITALIC}) {
                        Geometry geometry = new Geometry(tuning, device, real.font.proportions(GlyphSet.REGULAR), real.font.proportions(style));
                        Geometry.Placement p = real.font.has(cp) ? geometry.place(real.font.measure(cp, style), Geometry.Role.LETTER) : null;
                        if (p == null || p.width == 0) continue;
                        Outline shape = geometry.inPicture(real.font.outline(cp, style), p);
                        byte[] around = real.font.cover(moved(shape, pad), geometry.cut(), p.width + 2 * pad, p.height + 2 * pad);
                        int strongest = strongestOutside(around, p.width, p.height, pad);
                        assertTrue(strongest <= FAINT, "U+" + Integer.toHexString(cp) + " style " + style + " at scale " + device
                                + " has a pixel of " + strongest + " outside its picture of " + p.width + " x " + p.height);
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked > 500, "glyphs checked: " + checked);
    }

    @Test
    void noSizeWeightOrSmoothingTakesACharacterAway() {
        Tuning[] tunings = {Tuning.DEFAULT, Tuning.DEFAULT.withWeight(-100), Tuning.DEFAULT.withWeight(-50), Tuning.DEFAULT.withWeight(100)};
        int checked = 0;
        for (Tuning tuning : tunings) {
            for (int smoothing : new int[] {0, 25, 100}) {
                for (float size : new float[] {Tuning.MIN_SIZE, 8f, 9f, 10f, 12f}) {
                    for (float device : new float[] {1f, 3f}) {
                        GlyphSet set = real.glyphs(tuning.withSmoothing(smoothing).withSize(size), device);
                        for (int cp = 0x21; cp < 0x370; cp++) {
                            Glyph glyph = set.glyph(cp, GlyphSet.REGULAR);
                            if (glyph == null || glyph.blank()) continue;
                            assertTrue(strongest(glyph) >= FAINT, "U+" + Integer.toHexString(cp) + " size " + size + " weight " + tuning.weight
                                    + " smoothing " + smoothing + " at scale " + device + " has at most " + strongest(glyph));
                            checked++;
                        }
                    }
                }
            }
        }
        assertTrue(checked > 10_000, "glyphs checked: " + checked);
    }

    @Test
    void aThinBarFillsOneRowOfPixelsWithHardEdges() {
        for (float size = Tuning.MIN_SIZE; size <= Tuning.DEFAULT.size; size += 0.5f) {
            GlyphSet set = real.glyphs(Tuning.DEFAULT.withSmoothing(0).withSize(size), 1f);
            for (char bar : "-_\u00AF".toCharArray()) {
                Glyph glyph = set.glyph(bar, GlyphSet.REGULAR);
                if (glyph == null) continue;
                int rows = 0;
                for (int y = 0; y < glyph.height; y++) if (glyph.pixels()[y * glyph.width + glyph.width / 2] >>> 24 == 255) rows++;
                assertEquals(1, rows, "rows of '" + bar + "' at size " + size);
            }
        }
    }

    private static int strongest(Glyph glyph) {
        int strongest = 0;
        for (int pixel : glyph.pixels()) strongest = Math.max(strongest, pixel >>> 24);
        return strongest;
    }

    private static Outline moved(Outline outline, float rightAndDown) {
        float[] x = outline.x.clone(), y = outline.y.clone();
        for (int i = 0; i < x.length; i++) {
            x[i] += rightAndDown;
            y[i] += rightAndDown;
        }
        return new Outline(x, y, outline.ends);
    }

    private static int strongestOutside(byte[] coverage, int width, int height, int pad) {
        int strongest = 0, stride = width + 2 * pad;
        for (int i = 0; i < coverage.length; i++) {
            int x = i % stride, y = i / stride;
            boolean inside = x >= pad && x < pad + width && y >= pad && y < pad + height;
            if (!inside) strongest = Math.max(strongest, coverage[i] & 0xFF);
        }
        return strongest;
    }

    @Test
    void pixelateMakesFontPixelsLargerAndThePictureSmaller() {
        Glyph sharp = real.glyphs(Tuning.DEFAULT, 4f).glyph('H', GlyphSet.REGULAR);
        Glyph two = real.glyphs(Tuning.DEFAULT.withPixelate(2), 4f).glyph('H', GlyphSet.REGULAR);
        Glyph game = real.glyphs(Tuning.DEFAULT.withPixelate(4), 4f).glyph('H', GlyphSet.REGULAR);
        Glyph more = real.glyphs(Tuning.DEFAULT.withPixelate(8), 4f).glyph('H', GlyphSet.REGULAR);
        assertEquals(4f, sharp.scale, EPS);
        assertEquals(2f, two.scale, EPS);
        assertEquals(1f, game.scale, EPS);
        assertEquals(1f, more.scale, EPS, "a font pixel is never larger than a GUI pixel");
        assertTrue(sharp.height > two.height && two.height > game.height, sharp.height + " > " + two.height + " > " + game.height);
        assertTrue(sharp.width > two.width && two.width > game.width);
        assertEquals(sharp.height / 4f, two.height / 2f, 1f, "the same part of the screen within one font pixel on each side");
        assertEquals(sharp.height / 4f, game.height, 2f, "the same part of the screen within one font pixel on each side");
        assertEquals(sharp.advance, two.advance, 0.5f);
        assertEquals(sharp.advance, game.advance, 1f);
        assertEquals(game.width, more.width);
        assertEquals(game.advance, more.advance, EPS);
    }

    @Test
    void weightAddsAndRemovesInk() {
        // So fine that whole pixels do not hide the little that a black font grows and a thin one loses.
        float device = 16f;
        GlyphSet regular = real.glyphs(Tuning.DEFAULT, device);
        GlyphSet heavy = real.glyphs(Tuning.DEFAULT.withWeight(100), device), light = real.glyphs(Tuning.DEFAULT.withWeight(-100), device);
        for (String letter : new String[] {"H", "o", "g", "x"}) {
            long ink = ink(regular, letter, GlyphSet.REGULAR);
            assertTrue(ink(heavy, letter, GlyphSet.REGULAR) > ink * 1.1, "a heavier '" + letter + "' covers more");
            assertTrue(ink(light, letter, GlyphSet.REGULAR) < ink * 0.9, "a lighter '" + letter + "' covers less");
        }
        Glyph h = regular.glyph('H', GlyphSet.REGULAR);
        assertTrue(heavy.glyph('H', GlyphSet.REGULAR).advance > h.advance, "the letter grows, so the pen moves further");
        assertTrue(light.glyph('H', GlyphSet.REGULAR).advance <= h.advance);
        assertTrue(heavy.glyph('H', GlyphSet.REGULAR).width > h.width);
        assertTrue(heavy.glyph('H', GlyphSet.REGULAR).height >= h.height);
    }

    @Test
    void slantMovesTheTopOfATallLetter() {
        Glyph upright = real.glyphs(Tuning.DEFAULT, 4f).glyph('l', GlyphSet.REGULAR);
        Glyph right = real.glyphs(Tuning.DEFAULT.withSlant(12), 4f).glyph('l', GlyphSet.REGULAR);
        Glyph left = real.glyphs(Tuning.DEFAULT.withSlant(-12), 4f).glyph('l', GlyphSet.REGULAR);
        assertEquals(upright.height, right.height);
        assertEquals(upright.advance, right.advance, EPS);
        float lean = (float) Math.tan(Math.toRadians(12)) * (upright.height - 3) / upright.scale;
        float top = middleOfInk(upright, 0, 3), bottom = middleOfInk(upright, upright.height - 3, 3);
        assertEquals(lean, middleOfInk(right, 0, 3) - top - (middleOfInk(right, right.height - 3, 3) - bottom), lean * 0.25f, "the top leans right");
        assertEquals(-lean, middleOfInk(left, 0, 3) - top - (middleOfInk(left, left.height - 3, 3) - bottom), lean * 0.25f, "the top leans left");
        assertEquals(bottom, middleOfInk(right, right.height - 3, 3), 0.3f, "the foot stays on the baseline");
    }

    @Test
    void widthStretchesLettersAndAdvances() {
        Glyph normal = real.glyphs(Tuning.DEFAULT, 4f).glyph('H', GlyphSet.REGULAR);
        Glyph wide = real.glyphs(Tuning.DEFAULT.withWidth(150), 4f).glyph('H', GlyphSet.REGULAR);
        Glyph narrow = real.glyphs(Tuning.DEFAULT.withWidth(50), 4f).glyph('H', GlyphSet.REGULAR);
        assertEquals(normal.advance * 1.5f, wide.advance, 0.25f);
        assertEquals(normal.advance * 0.5f, narrow.advance, 0.25f);
        assertEquals(normal.width * 1.5f, wide.width, 2f);
        assertEquals(normal.width * 0.5f, narrow.width, 2f);
        assertEquals(normal.height, wide.height);
        assertEquals(normal.top, narrow.top, EPS);
    }

    @Test
    void capitalsStandOnTheBaselineOfTheGame() {
        for (float device : new float[] {1f, 2f, 3f, 4f}) {
            Glyph h = real.glyphs(Tuning.DEFAULT, device).glyph('H', GlyphSet.REGULAR);
            float bottom = h.top + h.height / h.scale;
            assertEquals(7f, bottom, 1f / h.scale + EPS, "the foot of H at scale " + device);
            Glyph lower = real.glyphs(Tuning.DEFAULT.withBaseline(2f), device).glyph('H', GlyphSet.REGULAR);
            assertEquals(h.top + 2f, lower.top, EPS);
            assertEquals(h.height, lower.height);
            assertTrue(h.top > -2f && h.top < 3f, "a capital of a 9 pixel font starts near the top of the line: " + h.top);
        }
    }

    @Test
    void theCharactersOfAMonospacedFontStayEquallyWide() throws Exception {
        String text = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        int checked = 0;
        for (FontEntry entry : real.catalog.entries()) {
            if (entry.bold || entry.italic || !entry.family.contains("Mono") && !entry.family.startsWith("Courier")) continue;
            Face face = real.backend.open(entry);
            if (!isMonospaced(face, text) || checked == 4) continue;
            checked++;
            OpenFont font = OpenFont.load(entry, face, real.platform, () -> {});
            for (float scale : new float[] {1f, 2f, 3f, 4f, 5f, 6f}) {
                LayerGlyphs glyphs = new LayerGlyphs(new LoadedLayer(new Layer(entry.face), font), scale);
                float advance = glyphs.glyph('0', GlyphSet.REGULAR).advance;
                for (char c : text.toCharArray()) {
                    assertEquals(advance, glyphs.glyph(c, GlyphSet.REGULAR).advance, EPS, entry.face + " '" + c + "' at scale " + scale);
                }
            }
        }
        assumeTrue(checked > 0, "this machine has no monospaced font");
    }

    private static boolean isMonospaced(Face face, String text) throws Exception {
        for (char c : text.toCharArray()) {
            Measures measures = face.measure(c, GlyphSet.REGULAR), first = face.measure('0', GlyphSet.REGULAR);
            if (measures == null || first == null || Math.abs(measures.advance - first.advance) > EPS) return false;
        }
        return true;
    }

    @Test
    void aMarkKeepsItsPlaceInEveryStyle() throws Exception {
        assertSameRoleInEveryStyle("Noto Sans Sinhala", 0x0DD4, false);
        assertSameRoleInEveryStyle("Noto Sans Kannada UI", 0x0CBF, true);
    }

    private void assertSameRoleInEveryStyle(String family, int mark, boolean movesThePen) throws Exception {
        FontEntry entry = real.catalog.find(family);
        Face face = entry == null ? null : real.backend.open(entry);
        assumeTrue(face != null && face.has(mark), "this machine has no " + family);
        LayerGlyphs glyphs = new LayerGlyphs(new LoadedLayer(new Layer(family), OpenFont.load(entry, face, real.platform, () -> {})), 4f);
        for (int style = 0; style < GlyphSet.STYLES; style++) {
            assertEquals(movesThePen, glyphs.glyph(mark, style).advance > 0f, entry.face + " U+" + Integer.toHexString(mark) + " style " + style);
        }
    }

    @Test
    void sizeAndSpacingChangeTheAdvance() {
        Glyph nine = real.glyphs(Tuning.DEFAULT, 4f).glyph('H', GlyphSet.REGULAR);
        Glyph twelve = real.glyphs(Tuning.DEFAULT.withSize(12f), 4f).glyph('H', GlyphSet.REGULAR);
        assertEquals(nine.advance * 12f / 9f, twelve.advance, 0.25f);
        assertEquals(nine.height * 12f / 9f, twelve.height, 1.5f);
        Glyph spaced = real.glyphs(Tuning.DEFAULT.withSpacing(20), 4f).glyph('H', GlyphSet.REGULAR);
        Geometry geometry = new Geometry(Tuning.DEFAULT, 4f, real.font.proportions(GlyphSet.REGULAR), real.font.proportions(GlyphSet.REGULAR));
        assertEquals(nine.advance + 0.2f * geometry.em / 4f, spaced.advance, 0.25f, "20 percent of the em square");
    }

    @Test
    void addedSpacingLeavesTheShapeOfEachLetter() {
        for (float device = 1f; device <= 4f; device++) {
            GlyphSet plain = real.glyphs(Tuning.DEFAULT, device);
            for (int spacing : new int[] {1, 4, 11, 20, 30}) {
                GlyphSet spaced = real.glyphs(Tuning.DEFAULT.withSpacing(spacing), device);
                float added = spaced.glyph('H', GlyphSet.REGULAR).advance - plain.glyph('H', GlyphSet.REGULAR).advance;
                for (char c : "Hamburgefonstivl0123".toCharArray()) {
                    Glyph before = plain.glyph(c, GlyphSet.REGULAR), after = spaced.glyph(c, GlyphSet.REGULAR);
                    String letter = "'" + c + "' at scale " + device + " spacing " + spacing;
                    assertEquals(before.left, after.left, letter);
                    assertArrayEquals(before.pixels(), after.pixels(), letter);
                    assertEquals(before.advance + added, after.advance, EPS, letter);
                }
            }
        }
    }

    @Test
    void lettersTouchOnlyWhereTheFontLetsThemAndTheirGapIsOffByLessThanTwoFontPixelsAtAnyScaleAndPixelate() {
        String text = "letterpress overworld hamburgefonstiv teleported successfully";
        for (int scale = 1; scale <= 4; scale++) {
            for (int pixelate = 1; pixelate <= 4; pixelate++) {
                Geometry geometry = new Geometry(Tuning.DEFAULT.withPixelate(pixelate), scale, real.font.proportions(GlyphSet.REGULAR),
                        real.font.proportions(GlyphSet.REGULAR));
                for (int i = 0; i + 1 < text.length(); i++) {
                    Measures first = real.font.measure(text.charAt(i), GlyphSet.REGULAR);
                    Measures second = real.font.measure(text.charAt(i + 1), GlyphSet.REGULAR);
                    if (!first.hasOutline() || !second.hasOutline()) continue;
                    Geometry.Placement a = geometry.place(first, Geometry.Role.LETTER), b = geometry.place(second, Geometry.Role.LETTER);
                    float room = (first.advance - first.right) * geometry.em, left = second.left * geometry.em;
                    // A letter like the f of many fonts reaches over the next one.
                    boolean overlaps = room <= -0.5f;
                    float exact = overlaps ? room + left : Math.max(1f, Math.max(1f, room) + left);
                    float drawn = a.advance - a.left - a.width + b.left;
                    String pair = "'" + text.charAt(i) + text.charAt(i + 1) + "' at scale " + scale + " pixelate " + pixelate;
                    assertTrue(drawn >= 1f || overlaps || left <= -0.5f, "touch: " + pair + " " + drawn);
                    assertEquals(exact, drawn, 2f, pair);
                }
            }
        }
    }

    @Test
    void smoothingAndColorSetThePixels() {
        Tuning tuning = Tuning.DEFAULT.withSmoothing(0).withColor(0x3366CC).withWarmth(40);
        int rgb = PixelMath.tint(0x3366CC, 40);
        Glyph hard = real.glyphs(tuning, 2f).glyph('g', GlyphSet.REGULAR);
        int on = 0;
        for (int pixel : hard.pixels()) {
            assertEquals(rgb, pixel & 0xFFFFFF);
            assertTrue(pixel >>> 24 == 0 || pixel >>> 24 == 255, "no smoothing leaves only whole pixels");
            if (pixel >>> 24 == 255) on++;
        }
        assertTrue(on > 10, "the letter is there");
        Glyph smooth = real.glyphs(Tuning.DEFAULT, 2f).glyph('g', GlyphSet.REGULAR);
        boolean partly = false;
        for (int pixel : smooth.pixels()) partly |= pixel >>> 24 > 0 && pixel >>> 24 < 255;
        assertTrue(partly, "smooth edges have pixels that are partly covered");
        assertTrue(hard.width == smooth.width || hard.width == smooth.width + 1, "hard edges can make a thin stroke up to a pixel wide");
    }

    @Test
    void boldAndItalicStylesChangeTheGlyph() {
        GlyphSet set = real.glyphs(Tuning.DEFAULT, 4f);
        long regular = ink(set, "Hon", GlyphSet.REGULAR);
        assertTrue(ink(set, "Hon", GlyphSet.BOLD) > regular * 1.05, "bold covers more");
        assertTrue(ink(set, "Hon", GlyphSet.BOLD | GlyphSet.ITALIC) > regular * 1.05);
        Glyph upright = set.glyph('l', GlyphSet.REGULAR), italic = set.glyph('l', GlyphSet.ITALIC);
        float leanOfItalic = middleOfInk(italic, 0, 3) - middleOfInk(italic, italic.height - 3, 3);
        float lean = leanOfItalic - (middleOfInk(upright, 0, 3) - middleOfInk(upright, upright.height - 3, 3));
        assertTrue(lean > 0.3f, "the top of an italic l is right of its foot: " + lean);
    }

    @Test
    void aSpaceHasAnAdvanceAndNoPicture() {
        Glyph space = real.glyphs(Tuning.DEFAULT, 3f).glyph(' ', GlyphSet.REGULAR);
        assertTrue(space.blank());
        Geometry geometry = new Geometry(Tuning.DEFAULT, 3f, real.font.proportions(GlyphSet.REGULAR), real.font.proportions(GlyphSet.REGULAR));
        assertEquals(real.font.measure(' ', GlyphSet.REGULAR).advance * geometry.em / 3f, space.advance, 0.5f / 3f + EPS, "the advance of the font");
        assertEquals(0, space.pixels().length);
    }

    @Test
    void aLayerWithRangesLeavesOtherCodePointsToTheLayerBelow() {
        Tuning large = Tuning.DEFAULT.withSize(14f);
        Layer top = new Layer(real.entry.face, large, Collections.singletonList(new Range('A', 'Z')));
        Layer bottom = new Layer(real.entry.face);
        GlyphSet set = FontStack.of(Arrays.asList(new LoadedLayer(top, real.font), new LoadedLayer(bottom, real.font)), true).at(2f);
        GlyphSet onlyLarge = real.glyphs(large, 2f), onlySmall = real.glyphs(Tuning.DEFAULT, 2f);
        assertEquals(onlyLarge.glyph('H', GlyphSet.REGULAR).height, set.glyph('H', GlyphSet.REGULAR).height);
        assertEquals(onlySmall.glyph('h', GlyphSet.REGULAR).height, set.glyph('h', GlyphSet.REGULAR).height);
        assertEquals(onlySmall.glyph('0', GlyphSet.REGULAR).advance, set.glyph('0', GlyphSet.REGULAR).advance, EPS);
        assertTrue(set.glyph('H', GlyphSet.REGULAR).height > onlySmall.glyph('H', GlyphSet.REGULAR).height);
        assertEquals(62, set.sampleCodePoints().length);
    }

    @Test
    void privateUseCodePointsAndControlCharactersHaveNoGlyph() {
        GlyphSet set = real.glyphs(Tuning.DEFAULT, 2f);
        for (int cp : new int[] {0xE000, 0xE123, 0xF8FF, 0xF0000, 0x10FFFD, '\n', 0, 0x7F}) assertNull(set.glyph(cp, GlyphSet.REGULAR));
    }

    @Test
    void theFacadeLoadsARealFontAndReportsTheLayersThatDoNot(@TempDir File dir) throws InterruptedException {
        FontEntry second = null;
        for (FontEntry e : real.catalog.entries()) {
            if (!e.family.equalsIgnoreCase(real.entry.family) && !e.face.equalsIgnoreCase(real.entry.face)) second = e;
        }
        assumeTrue(second != null, "this machine has only one font family");
        TestPlatform platform = new TestPlatform(dir);
        Fonts fonts = new Fonts(platform, dir, new AwtBackend(platform, new File(dir, Fonts.FOLDER)));
        try {
            List<Layer> layers = Arrays.asList(new Layer(real.entry.face), new Layer("No Such Font 4711"), new Layer(second.face));
            fonts.request(Config.defaults().withLayers(layers).withBlocked(Collections.singletonList(second.face)));
            assertEquals(3, fonts.status().size());
            Stack stack = FontsTest.awaitStack(fonts);
            List<LayerStatus> status = FontsTest.awaitStatus(fonts);
            assertEquals(LayerStatus.State.OK, status.get(0).state, String.valueOf(status.get(0).message));
            assertEquals(real.entry.face, status.get(0).entry.face);
            assertEquals(LayerStatus.State.NOT_FOUND, status.get(1).state);
            assertEquals(LayerStatus.State.BLOCKED, status.get(2).state);
            assertNull(fonts.takeReady());
            assertFalse(fonts.scanning());
            assertEquals(real.catalog.entries().size(), fonts.catalog().entries().size());
            assertTrue(new File(dir, Fonts.FOLDER).isDirectory(), "the scan makes the fonts folder");
            assertFalse(new File(dir, CrashGuard.FILE).exists());
            GlyphSet set = stack.at(platform.guiScale());
            Glyph glyph = set.glyph('A', GlyphSet.REGULAR);
            assertNotNull(glyph);
            assertTrue(ink(glyph) > 0);
            assertSame(set, stack.at(2f));
            assertTrue(set.sampleCodePoints().length >= 10);
            assertTrue(platform.warnings.isEmpty(), platform.warnings.toString());
        } finally {
            fonts.close();
        }
    }
}
