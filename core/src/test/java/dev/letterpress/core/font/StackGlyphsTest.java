package dev.letterpress.core.font;

import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CyclicBarrier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StackGlyphsTest {
    private static final float EPS = 1e-4f;
    private static final int[] STYLES = {GlyphSet.REGULAR, GlyphSet.BOLD, GlyphSet.ITALIC, GlyphSet.BOLD | GlyphSet.ITALIC};

    private final TestPlatform platform = new TestPlatform(null);
    private final FakeFace narrow = new FakeFace(0, 0xFF);
    private final FakeFace wide = new FakeFace(0, 0xFF, 0x4E00, 0x4FFF, 0xE000, 0xE0FF, 0xF0000, 0xF00FF);

    StackGlyphsTest() {
        wide.advance = 1f;
        wide.right = 0.95f;
    }

    private LoadedLayer loaded(Layer layer, Face face) {
        return new LoadedLayer(layer, OpenFont.load(new FontEntry(layer.font, layer.font, null, false, false), face, platform, () -> {}));
    }

    private Stack stack(boolean keepPackGlyphs, Layer top, Layer bottom) {
        return FontStack.of(Arrays.asList(loaded(top, narrow), loaded(bottom, wide)), keepPackGlyphs);
    }

    private GlyphSet only(Layer layer, Face face, float deviceScale) {
        return FontStack.of(Collections.singletonList(loaded(layer, face)), true).at(deviceScale);
    }

    private static Layer capitals() {
        return new Layer("Narrow", Tuning.DEFAULT, Collections.singletonList(new Range('A', 'Z')));
    }

    @Test
    void aFontOfColorPicturesInFirstPlaceLeavesSpacesAndDigitsToTheNextFont() {
        FakeFace emoji = new FakeFace(' ', '9', 0x1F600, 0x1F60F);
        emoji.advance = 1.2f;
        for (int cp = ' '; cp <= '9'; cp++) emoji.blank.add(cp);
        emoji.blank.add(0x1F600);
        GlyphSet set = FontStack.of(Arrays.asList(loaded(new Layer("Emoji"), emoji), loaded(new Layer("Narrow"), narrow)), true).at(2f);
        for (int cp : new int[] {' ', '7', '#'}) assertEquals(5f, set.glyph(cp, GlyphSet.REGULAR).advance, EPS, "code point " + cp);
        assertFalse(set.glyph('7', GlyphSet.REGULAR).blank());
        assertNull(set.glyph(0x1F600, GlyphSet.REGULAR), "the game draws a picture that no font can");
        assertFalse(set.glyph(0x1F601, GlyphSet.REGULAR).blank());
    }

    @Test
    void aCodePointGoesToTheFirstLayerThatTakesItAndHasIt() {
        GlyphSet set = stack(true, capitals(), new Layer("Wide")).at(2f);
        assertEquals(5f, set.glyph('A', GlyphSet.REGULAR).advance, EPS, "the upper layer: half of the em square of 10");
        assertEquals(10f, set.glyph('a', GlyphSet.REGULAR).advance, EPS, "outside the ranges of the upper layer");
        assertEquals(10f, set.glyph(0x4E2D, GlyphSet.REGULAR).advance, EPS, "the upper font does not have it");
        assertNull(set.glyph(0x3042, GlyphSet.REGULAR), "no layer has it");
        GlyphSet all = stack(true, new Layer("Narrow"), new Layer("Wide")).at(2f);
        assertEquals(5f, all.glyph('a', GlyphSet.REGULAR).advance, EPS);
        assertEquals(10f, all.glyph(0x4E2D, GlyphSet.REGULAR).advance, EPS);
    }

    @Test
    void privateUseCodePointsStayWithTheGame() {
        GlyphSet kept = stack(true, capitals(), new Layer("Wide")).at(2f);
        for (int cp : new int[] {0xE000, 0xE0FF, 0xF0000, 0xF00FF}) assertNull(kept.glyph(cp, GlyphSet.REGULAR));
        GlyphSet drawn = stack(false, capitals(), new Layer("Wide")).at(2f);
        for (int cp : new int[] {0xE000, 0xE0FF, 0xF0000, 0xF00FF}) assertNotNull(drawn.glyph(cp, GlyphSet.REGULAR));
        assertNull(drawn.glyph(0xF8FF, GlyphSet.REGULAR), "the font does not have it");
    }

    @Test
    void theSampleHasNoCharactersThatStayWithTheGame() {
        List<LoadedLayer> icons = Collections.singletonList(loaded(new Layer("Icons"), new FakeFace(0xE900, 0xE923)));
        assertNull(FontStack.of(icons, true).sample());
        assertEquals(0xE900, FontStack.of(icons, false).sample().codePointAt(0));
    }

    @Test
    void controlCharactersAndWhatIsNoCodePointHaveNoGlyph() {
        GlyphSet set = stack(false, new Layer("Narrow"), new Layer("Wide")).at(2f);
        for (int cp : new int[] {0, '\n', '\t', 0x1F, 0x7F, 0x85, 0x9F, -1, 0x110000, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
            assertNull(set.glyph(cp, GlyphSet.REGULAR), "code point " + cp);
        }
        assertNotNull(set.glyph(0xA0, GlyphSet.REGULAR));
        assertNotNull(set.glyph(0x7E, GlyphSet.REGULAR));
    }

    @Test
    void formatCharactersDrawNothingAndDoNotMoveThePenInAnyFont() {
        GlyphSet set = only(new Layer("Wide", Tuning.DEFAULT.withSpacing(30).withWeight(100), null), wide, 2f);
        for (int cp : new int[] {0xAD, 0x200B, 0x200C, 0x200D, 0x200E, 0x202B, 0x2060, 0xFEFF, 0xE0067, 0x34F, 0x61C, 0x2066, 0xFE0F, 0xE0100}) {
            Glyph glyph = set.glyph(cp, GlyphSet.REGULAR);
            assertTrue(glyph.blank(), "code point " + cp);
            assertEquals(0f, glyph.advance + glyph.boldOffset, "code point " + cp);
        }
        assertNull(set.glyph(0x0600, GlyphSet.REGULAR), "the Arabic number sign is a format character with a shape");
        assertNull(set.glyph(0x3164, GlyphSet.REGULAR), "the Hangul filler has a width, which its font knows");
        assertNull(only(capitals(), narrow, 2f).glyph(0x200D, GlyphSet.REGULAR), "outside the ranges of the layer");
    }

    @Test
    void aMarkStandsOnTheCharacterBeforeItAndDoesNotMoveThePen() {
        FakeFace marks = new FakeFace(0x300, 0x36F);
        marks.advance = 0f;
        marks.left = -0.4f;
        marks.right = -0.1f;
        Tuning wideText = Tuning.DEFAULT.withSpacing(30).withWeight(100);
        Glyph mark = only(new Layer("Marks", wideText, null), marks, 2f).glyph(0x301, GlyphSet.REGULAR);
        assertEquals(0f, mark.advance + mark.boldOffset);
        assertTrue(mark.left < 0f, "left of the pen: " + mark.left);
        marks.advance = 0.5f;
        marks.left = 0.1f;
        marks.right = 0.4f;
        Glyph inACellOfItsOwn = only(new Layer("Marks", wideText, null), marks, 2f).glyph(0x301, GlyphSet.REGULAR);
        assertEquals(0f, inACellOfItsOwn.advance);
        assertTrue(inACellOfItsOwn.left < 0f, "left of the pen: " + inACellOfItsOwn.left);
    }

    @Test
    void aVowelSignThatTheFontPutsOnTheCharacterBeforeItStaysThereAndMovesThePen() {
        FakeFace signs = new FakeFace(0x300, 0x36F);
        signs.advance = 0.3f;
        for (float[] ink : new float[][] {{-0.5f, 0.25f}, {-0.1f, 0.3f}}) {
            signs.left = ink[0];
            signs.right = ink[1];
            Glyph sign = only(new Layer("Signs"), signs, 4f).glyph(0x301, GlyphSet.REGULAR);
            assertEquals(0.3f * 9f, sign.advance, 0.25f, "the advance of the font");
            assertEquals(ink[0] * 9f, sign.left, 0.25f, "the place of the font");
            Glyph spaced = only(new Layer("Signs", Tuning.DEFAULT.withSpacing(30), null), signs, 4f).glyph(0x301, GlyphSet.REGULAR);
            assertEquals(sign.advance, spaced.advance, 0.25f, "the space after the character counts for its sign too");
            assertEquals(sign.left - 2.7f, spaced.left, 0.25f, "and does not come between them");
        }
    }

    @Test
    void aSlantThatMovesTheInkAcrossThePenDoesNotChangeTheRoleOfAMark() {
        FakeFace marks = new FakeFace(0x300, 0x36F);
        marks.advance = 0.5f;
        for (float left : new float[] {-0.1f, 0.1f}) {
            marks.left = left;
            marks.right = left + 0.3f;
            marks.shiftOfItalic = -2f * left;
            GlyphSet set = only(new Layer("Marks"), marks, 2f);
            for (int style : STYLES) assertEquals(left < 0f, set.glyph(0x301, style).advance > 0f, "ink from " + left + ", style " + style);
        }
    }

    @Test
    void equalAdvancesOfTheFontStayEqualWhateverTheInk() {
        narrow.advance = 0.6f;
        for (float scale : new float[] {1f, 2f, 3f, 4f}) {
            for (float width : new float[] {0.09f, 0.3f, 0.45f, 0.5f}) {
                for (float left = 0.02f; left + width <= 0.58f; left += 0.01f) {
                    narrow.left = left;
                    narrow.right = left + width;
                    Glyph glyph = only(new Layer("Narrow"), narrow, scale).glyph('l', GlyphSet.REGULAR);
                    String ink = left + " to " + narrow.right + " at scale " + scale;
                    assertEquals(Math.round(0.6f * 10f * scale), glyph.advance * scale, EPS, ink);
                    assertTrue(glyph.left >= 0f && glyph.left * scale + glyph.width < glyph.advance * scale, "a gap after the ink: " + ink);
                }
            }
        }
    }

    @Test
    void addedSpacingComesAfterTheLetterAndLeavesItsShape() {
        // The H and the f of DejaVu Sans. The f reaches over its own advance.
        float[][] advanceAndInk = {{0.752f, 0.098f, 0.654f}, {0.352f, 0.023f, 0.371f}};
        for (float[] letter : advanceAndInk) {
            narrow.advance = letter[0];
            narrow.left = letter[1];
            narrow.right = letter[2];
            for (float scale = 1f; scale <= 4f; scale++) {
                Glyph plain = only(new Layer("Narrow"), narrow, scale).glyph('l', GlyphSet.REGULAR);
                for (int spacing = 1; spacing <= 30; spacing++) {
                    Glyph spaced = only(new Layer("Narrow", Tuning.DEFAULT.withSpacing(spacing), null), narrow, scale).glyph('l', GlyphSet.REGULAR);
                    String what = "advance " + letter[0] + " at scale " + scale + " spacing " + spacing;
                    assertEquals(plain.width, spaced.width, what);
                    assertEquals(plain.left, spaced.left, what);
                    assertEquals(Math.round(spacing / 100f * 10f * scale), (spaced.advance - plain.advance) * scale, EPS, what);
                }
            }
        }
    }

    @Test
    void aBarThatIsThinnerThanTheSamplesOfAPixelStaysVisible() {
        narrow.thinnestCoveredHeight = 0.125f;
        narrow.top = -0.305f;
        narrow.bottom = -0.3f;
        for (int weight : new int[] {0, -100}) {
            Glyph bar = only(new Layer("Narrow", Tuning.DEFAULT.withWeight(weight), null), narrow, 1f).glyph('_', GlyphSet.REGULAR);
            assertTrue(bar.pixels()[0] >>> 24 >= 64, "weight " + weight + ": " + (bar.pixels()[0] >>> 24));
        }
    }

    @Test
    void aFaintCharacterKeepsItsWeakerPixels() {
        narrow.coverage = 50;
        narrow.coverageOfOddPixels = 35;
        for (int smoothing : new int[] {0, 10, 20, 50, 100}) {
            int[] pixels = only(new Layer("Narrow", Tuning.DEFAULT.withSmoothing(smoothing), null), narrow, 2f).glyph('A', GlyphSet.REGULAR).pixels();
            assertTrue(pixels[1] >>> 24 >= 35, "smoothing " + smoothing + ": " + (pixels[1] >>> 24));
            assertTrue(smoothing == 0 || pixels[0] >>> 24 <= 77, "not brighter than the weakest visible character: " + (pixels[0] >>> 24));
        }
    }

    @Test
    void aCharacterThatACutHidesIsAsFaintAsTheWeakestOneThatPasses() {
        narrow.coverage = 178;
        for (int smoothing : new int[] {100, 50}) {
            for (int left : new int[] {0, 10, 61, 120}) {
                narrow.lostToACut = narrow.coverage - left;
                Tuning thin = Tuning.DEFAULT.withWeight(-100).withSmoothing(smoothing).withSize(16f);
                int alpha = only(new Layer("Narrow", thin, null), narrow, 8f).glyph('A', GlyphSet.REGULAR).pixels()[0] >>> 24;
                int passes = left == 120 ? PixelMath.smooth(left, smoothing) : 64;
                assertEquals(passes, alpha, 2, "coverage " + left + " after the cut, smoothing " + smoothing);
            }
        }
    }

    @Test
    void aCharacterThatCannotBeCutKeepsItsOwnWeight() {
        narrow.refusesToCut = true;
        Tuning thin = Tuning.DEFAULT.withWeight(-100).withSize(16f);
        int[] pixels = only(new Layer("Narrow", thin, null), narrow, 8f).glyph('A', GlyphSet.REGULAR).pixels();
        assertEquals(255, pixels[0] >>> 24, "as strong as its neighbours");
        narrow.coverage = 50;
        int faint = only(new Layer("Narrow", thin.withSmoothing(0), null), narrow, 8f).glyph('A', GlyphSet.REGULAR).pixels()[0] >>> 24;
        assertTrue(faint >= 64, "a faint one stays visible: " + faint);
    }

    @Test
    void equalStrokesAreEqualWhereverTheyStart() {
        for (float left = 0f; left < 0.2f; left += 0.01f) {
            narrow.left = left;
            narrow.right = left + 0.09f;
            assertEquals(2, only(new Layer("Narrow"), narrow, 2f).glyph('l', GlyphSet.REGULAR).width, "1.8 font pixels from " + left);
        }
    }

    @Test
    void theSameCodePointAndStyleGiveTheSameGlyphInstance() {
        Stack stack = stack(true, new Layer("Narrow"), new Layer("Wide"));
        int afterLoad = narrow.measured.get();
        GlyphSet set = stack.at(2f);
        Glyph first = set.glyph('A', GlyphSet.REGULAR);
        assertSame(first, set.glyph('A', GlyphSet.REGULAR));
        assertEquals(afterLoad, narrow.measured.get(), "the measures are those of the loader thread");
        for (int style : STYLES) assertSame(set.glyph('A', style), set.glyph('A', style), "style " + style);
        assertNotSame(first, set.glyph('A', GlyphSet.BOLD));
        assertSame(set.glyph(0x4E2D, GlyphSet.ITALIC), set.glyph(0x4E2D, GlyphSet.ITALIC), "a glyph of the lower layer");
        assertNull(set.glyph(0x3042, GlyphSet.REGULAR));
        assertNull(set.glyph(0x3042, GlyphSet.REGULAR));
        assertNotSame(first, stack.at(3f).glyph('A', GlyphSet.REGULAR), "another set has its own glyphs");
        assertSame(first, set.glyph('A', GlyphSet.REGULAR), "and the first set keeps its own");
    }

    @Test
    void threadsThatAskAtTheSameTimeGetTheSameGlyphInstance() throws Exception {
        GlyphSet set = stack(true, capitals(), new Layer("Wide")).at(2f);
        int threads = 8, first = 0x20, count = 0x4E80 - first;
        Glyph[][][] seen = new Glyph[threads][STYLES.length][count];
        CyclicBarrier start = new CyclicBarrier(threads);
        List<Thread> running = new ArrayList<Thread>();
        List<Throwable> failures = Collections.synchronizedList(new ArrayList<Throwable>());
        for (int t = 0; t < threads; t++) {
            Glyph[][] mine = seen[t];
            Thread thread = new Thread(() -> {
                try {
                    start.await();
                    for (int i = 0; i < count; i++) for (int style : STYLES) mine[style][i] = set.glyph(first + i, style);
                } catch (Throwable e) {
                    failures.add(e);
                }
            });
            running.add(thread);
            thread.start();
        }
        for (Thread thread : running) thread.join();
        assertEquals(Collections.emptyList(), failures);
        int glyphs = 0, formatCharactersAboveLatin = 0;
        for (int cp = 0x100; cp < first + count; cp++) if (LoadedLayer.isInvisible(cp)) formatCharactersAboveLatin++;
        for (int style : STYLES) {
            for (int i = 0; i < count; i++) {
                for (int t = 1; t < threads; t++) assertSame(seen[0][style][i], seen[t][style][i], "code point " + (first + i) + " style " + style);
                assertSame(seen[0][style][i], set.glyph(first + i, style));
                if (seen[0][style][i] != null) glyphs++;
            }
        }
        assertEquals(STYLES.length * (95 + 96 + 0x80 + formatCharactersAboveLatin), glyphs,
                "ASCII, Latin-1, the CJK characters up to U+4E7F and the format characters between them in every style");
    }

    @Test
    void theStackKeepsTheSetOfTheLastScale() {
        Stack stack = stack(true, new Layer("Narrow"), new Layer("Wide"));
        assertNotSame(Stack.EMPTY, stack);
        GlyphSet two = stack.at(2f);
        assertSame(two, stack.at(2f));
        GlyphSet three = stack.at(3f);
        assertNotSame(two, three);
        assertEquals(3f, three.glyph('A', GlyphSet.REGULAR).scale, EPS);
        assertEquals(2f, two.glyph('A', GlyphSet.REGULAR).scale, EPS, "a set does not change when the stack makes another");
        assertSame(stack.at(Float.NaN), stack.at(Float.NaN));
        assertEquals(1f, stack.at(Float.NaN).glyph('A', GlyphSet.REGULAR).scale, EPS, "a scale that is no scale counts as 1");
    }

    @Test
    void aSetGivesTheSameFontsAtAnotherScaleAndTheStackKeepsItsOwn() {
        Stack stack = stack(true, new Layer("Narrow"), new Layer("Wide"));
        GlyphSet three = stack.at(3f);
        GlyphSet one = three.at(1f);
        assertSame(one, three.at(1f));
        assertEquals(1f, one.glyph('A', GlyphSet.REGULAR).scale, EPS);
        assertSame(three, stack.at(3f), "a new set here would make the game load its fonts again each tick");
    }

    @Test
    void aStackWithNoLayerIsTheEmptyStack() {
        assertSame(Stack.EMPTY, FontStack.of(Collections.<LoadedLayer>emptyList(), true));
        assertNull(Stack.EMPTY.at(2f));
    }

    @Test
    void aGlyphHasItsMeasuresInGuiPixelsAndItsPictureInFontPixels() {
        Tuning tuning = Tuning.DEFAULT.withShadow(100).withColor(0x80FF40);
        Glyph glyph = only(new Layer("Narrow", tuning, null), narrow, 4f).glyph('H', GlyphSet.REGULAR);
        assertEquals(4f, glyph.scale, EPS);
        assertEquals(5f, glyph.advance, EPS, "half of an em square of 40 font pixels");
        assertEquals(2 / 4f, glyph.left, EPS, "the left edge at 0.05 em, which is 2 font pixels");
        assertEquals(16, glyph.width, "0.4 em is 16 font pixels");
        assertEquals(28, glyph.height, "0.7 em is 28 font pixels");
        assertEquals(7f - 28 / 4f, glyph.top, EPS, "the baseline is 7 below the line origin");
        assertEquals(1f, glyph.shadowOffset, EPS);
        assertFalse(glyph.blank());
        int[] pixels = glyph.pixels();
        assertEquals(16 * 28, pixels.length);
        for (int pixel : pixels) assertEquals(0xFF80FF40, pixel);
        narrow.coverage = 100;
        for (int pixel : glyph.pixels()) assertEquals(100 << 24 | 0x80FF40, pixel);
    }

    @Test
    void aSpaceMovesThePenAndHasNoPicture() {
        GlyphSet set = stack(true, new Layer("Narrow"), new Layer("Wide")).at(2f);
        Glyph space = set.glyph(' ', GlyphSet.REGULAR);
        assertTrue(space.blank());
        assertEquals(0, space.width);
        assertEquals(0, space.height);
        assertEquals(0f, space.left, EPS);
        assertEquals(0f, space.top, EPS);
        assertEquals(5f, space.advance, EPS);
        assertEquals(0, space.pixels().length);
    }

    @Test
    void theSamplesAreTheLettersAndDigitsThatHaveAGlyph() {
        GlyphSet set = only(new Layer("Few"), new FakeFace('0', '3', 'A', 'C', 'x', 'z', '!', '/'), 1f);
        assertArrayEquals(new int[] {'0', '1', '2', '3', 'A', 'B', 'C', 'x', 'y', 'z'}, set.sampleCodePoints());
        set.sampleCodePoints()[0] = 'Q';
        assertEquals('0', set.sampleCodePoints()[0], "a caller cannot change them");
        GlyphSet full = stack(true, new Layer("Narrow"), new Layer("Wide")).at(1f);
        assertEquals(62, full.sampleCodePoints().length);
    }

    @Test
    void aGlyphTooLargeToDrawGoesToTheNextLayer() {
        narrow.top = -40f;
        GlyphSet set = stack(true, new Layer("Narrow"), new Layer("Wide")).at(4f);
        Glyph fromBelow = set.glyph('A', GlyphSet.REGULAR);
        assertEquals(10f, fromBelow.advance, EPS, "the lower layer draws it");
        assertSame(fromBelow, set.glyph('A', GlyphSet.REGULAR));
        wide.right = 40f;
        GlyphSet none = stack(true, new Layer("Narrow"), new Layer("Wide")).at(4f);
        assertNull(none.glyph('A', GlyphSet.REGULAR));
        assertNotNull(none.glyph(' ', GlyphSet.REGULAR), "a space has no picture that could be too large");
    }

    @Test
    void aFontThatFailsOnAThreadOfTheGameGivesNoGlyphOrAnEmptyPictureAndOneWarning() {
        GlyphSet set = only(new Layer("Narrow"), narrow, 2f);
        Glyph glyph = set.glyph('A', GlyphSet.REGULAR);
        narrow.failsToMeasure = true;
        narrow.failsToCover = true;
        assertNull(set.glyph('M', GlyphSet.BOLD), "the game draws what the font cannot measure");
        assertNotNull(set.glyph('M', GlyphSet.REGULAR), "the loader thread measured the regular style");
        int[] pixels = glyph.pixels();
        assertEquals(glyph.width * glyph.height, pixels.length);
        for (int pixel : pixels) assertEquals(0, pixel);
        glyph.pixels();
        assertEquals(1, platform.warnings.size(), platform.warnings.toString());
    }
}
