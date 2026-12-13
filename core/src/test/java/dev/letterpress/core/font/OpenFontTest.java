package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenFontTest {
    private static final FontEntry ENTRY = new FontEntry("Fake", "Fake", null, false, false);

    private final TestPlatform platform = new TestPlatform(null);
    private final FakeFace face = new FakeFace(0, 0xFF, 0x4E00, 0x4FFF, 0xD800, 0xDFFF);
    private final AtomicInteger progress = new AtomicInteger();

    private OpenFont load() {
        return OpenFont.load(ENTRY, face, platform, progress::incrementAndGet);
    }

    @Test
    void hasTheCharactersOfTheFaceThatAreText() {
        OpenFont font = load();
        for (int cp : new int[] {' ', 'A', '~', 0xA0, 0xFF, 0x4E00, 0x4FFF}) assertTrue(font.has(cp), "code point " + cp);
        for (int cp : new int[] {0, '\n', 0x1F, 0x7F, 0x9F, 0x100, 0xD800, 0xDFFF, 0x5000}) assertFalse(font.has(cp), "code point " + cp);
    }

    @Test
    void loadingDrawsWithEveryStyleSoThatNoFaceIsFirstOpenedOnAThreadOfTheGame() {
        load();
        assertEquals(new TreeSet<Integer>(Arrays.asList(0, 1, 2, 3)), new TreeSet<Integer>(face.stylesCovered));
    }

    @Test
    void loadingMeasuresEveryCodePointOnceAndKeepsTheMeasures() {
        OpenFont font = load();
        int afterLoad = face.measured.get();
        Measures a = font.measure('A', GlyphSet.REGULAR);
        assertNotNull(a);
        assertSame(a, font.measure('A', GlyphSet.REGULAR));
        assertNotNull(font.measure(0x4E2D, GlyphSet.REGULAR));
        assertEquals(afterLoad, face.measured.get(), "the loader thread measured them");
        Measures bold = font.measure('B', GlyphSet.BOLD);
        assertSame(bold, font.measure('B', GlyphSet.BOLD));
        assertEquals(afterLoad + 1, face.measured.get(), "another style is measured when it is first asked for");
        assertNull(font.measure(0x5000, GlyphSet.REGULAR));
    }

    @Test
    void loadingReportsProgressWhileItMeasures() {
        load();
        int codePoints = ('~' - ' ' + 1) + (0xFF - 0xA0 + 1) + 0x200;
        assertEquals(codePoints / 256, progress.get(), "once for every 256 of " + codePoints + " code points");
    }

    @Test
    void aFaceThatFailsWhileItLoadsIsNotOpened() {
        face.failsToCover = true;
        assertThrows(IllegalStateException.class, this::load);
        face.failsToCover = false;
        face.failsToMeasure = true;
        assertThrows(IllegalStateException.class, this::load);
    }

    @Test
    void aLetterDigitOrSignWithoutAShapeIsMissing() {
        for (int cp : new int[] {'A', '7', '#', 0xA9, 0x4E2D, 0xAD}) face.blank.add(cp);
        OpenFont font = load();
        for (int cp : new int[] {'A', '7', '#', 0xA9, 0x4E2D}) assertFalse(font.has(cp), "code point " + cp);
        for (int cp : new int[] {'B', '8', ' ', 0xA0}) assertTrue(font.has(cp), "code point " + cp);
    }

    @Test
    void charactersThatAreBlankInEveryFontStay() {
        FakeFace hangulAndBraille = new FakeFace(0x3131, 0x3164, 0x2800, 0x28FF);
        hangulAndBraille.blank.addAll(Arrays.asList(0x3164, 0x2800));
        OpenFont font = OpenFont.load(ENTRY, hangulAndBraille, platform, progress::incrementAndGet);
        assertTrue(font.has(0x3164) && font.has(0x2800));
    }

    @Test
    void aFontThatDrawsNoLetterAndNoDigitHasNoSpace() {
        FakeFace pictures = new FakeFace(' ', '9', 0xA0, 0xA0, 0x2600, 0x26FF);
        for (int cp = '0'; cp <= '9'; cp++) pictures.blank.add(cp);
        pictures.blank.add(0xA0);
        OpenFont font = OpenFont.load(ENTRY, pictures, platform, progress::incrementAndGet);
        for (int cp : new int[] {' ', 0xA0, '5'}) assertFalse(font.has(cp), "code point " + cp);
        assertTrue(font.has(0x2600));
    }

    @Test
    void warnsOnlyOnce() {
        OpenFont font = load();
        font.warnOnce(new IllegalStateException("first"));
        font.warnOnce(new IllegalStateException("second"));
        assertEquals(1, platform.warnings.size(), platform.warnings.toString());
        assertTrue(platform.warnings.get(0).contains("Fake") && platform.warnings.get(0).contains("first"), platform.warnings.get(0));
    }
}
