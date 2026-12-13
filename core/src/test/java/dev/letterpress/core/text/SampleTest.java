package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SampleTest {
    private static final float ADVANCE = 5f;
    private static final int RED = 0xFF5555;

    /** Every letter is a full box, 4 wide and 7 high, and only Latin letters are there. */
    private static final class Boxes implements GlyphSet {
        final float scale;
        final int argb;

        Boxes(float scale, int argb) {
            this.scale = scale;
            this.argb = argb;
        }

        @Override
        public Glyph glyph(int codePoint, int style) {
            if (codePoint > '~') return null;
            int width = codePoint == ' ' ? 0 : Math.round(4 * scale), height = Math.round(7 * scale);
            int[] box = new int[width * height];
            Arrays.fill(box, argb);
            return new Glyph(ADVANCE, 1f, 1f, 0f, 0f, width, height, scale, () -> box);
        }

        @Override public int[] sampleCodePoints() { return new int[0]; }

        @Override public GlyphSet at(float deviceScale) { return this; }
    }

    private static Sample draw(GlyphSet glyphs, float width, float height, int scale, float size) {
        return Sample.draw(glyphs, text -> 6f * text.length(), width, height, scale, size);
    }

    private static int count(Sample sample, int argb) {
        int count = 0;
        for (int pixel : sample.argb) if (pixel == argb) count++;
        return count;
    }

    private static int rowsOf(Sample sample, int scale) {
        int rows = 0;
        boolean before = false;
        for (int y = 0; y < sample.height; y++) {
            boolean ink = sample.argb[y * sample.width + 11 * scale] == -1;
            if (ink && !before) rows++;
            before = ink;
        }
        return rows;
    }

    @Test
    void aLetterHasTheSizeOfTheGameInRealPixelsAtEveryScale() {
        for (int scale = 1; scale <= 6; scale++) {
            Sample sample = draw(new Boxes(scale, -1), 70f, 20f, scale, 9f);
            assertEquals(70 * scale, sample.width);
            assertEquals(20 * scale, sample.height);
            int letters = "Sphinxof".length();
            assertEquals(letters * 4 * 7 * scale * scale, count(sample, -1), "scale " + scale);
            assertEquals(letters * (4 + 7 - 1) * scale * scale, count(sample, 0xFF3F3F3F), "the shadow that the letters leave free, scale " + scale);
        }
    }

    @Test
    void largePixelsOfTheFontStayHard() {
        assertEquals(8 * 4 * 7 * 16, count(draw(new Boxes(1f, -1), 70f, 20f, 4, 9f), -1));
    }

    @Test
    void theInkOfTheFontIsMixedWithTheColorsOfTheText() {
        Sample sample = draw(new Boxes(1f, 0xFFFF8000), 300f, 60f, 1, 9f);
        assertTrue(count(sample, 0xFFFF8000) > 0);
        assertEquals("Red".length() * 4 * 7, count(sample, 0xFF000000 | RED & 0xFF0000 | (0x55 * 0x80 + 0x7F) / 0xFF << 8));
    }

    @Test
    void softEdgesOverNothingKeepTheirColor() {
        assertTrue(count(draw(new Boxes(1f, 0x80FFFFFF), 60f, 20f, 1, 9f), 0x80FFFFFF) > 0);
    }

    @Test
    void onlyWholeWordsAndRowsThatFitAreThere() {
        assertEquals(1, rowsOf(draw(new Boxes(2f, -1), 300f, 30f, 2, 9f), 2));
        assertEquals(2, rowsOf(draw(new Boxes(2f, -1), 300f, 34f, 2, 9f), 2));
        assertEquals(1, rowsOf(draw(new Boxes(2f, -1), 300f, 34f, 2, 16f), 2), "larger letters need more room");
        assertEquals(3 * 4 * 7, count(draw(new Boxes(1f, -1), 38f, 20f, 1, 9f), -1), "a first word that does not fit is cut");
    }

    @Test
    void whatTheFontsDoNotHaveIsTextForTheGame() {
        Sample sample = draw(new Boxes(2f, -1), 400f, 60f, 2, 9f);
        assertEquals(2 * 9, sample.gameTexts.size(), "each word of the last row and its shadow");
        Sample.GameText shadow = sample.gameTexts.get(0), text = sample.gameTexts.get(9);
        assertEquals(5, text.text.length(), "a word is one text: " + text.text);
        assertEquals(text.text, shadow.text);
        assertEquals(0xFF3F3F3F, shadow.argb);
        assertEquals(-1, text.argb);
        assertEquals(text.x + 1f, shadow.x);
        assertEquals(text.y + 1f, shadow.y);
        assertEquals(10f, text.x);
    }

    @Test
    void withoutAnyFontTheGameDrawsEverything() {
        Sample sample = draw(GlyphSet.NONE, 400f, 60f, 2, 9f);
        StringBuilder all = new StringBuilder();
        for (Sample.GameText text : sample.gameTexts) if (text.argb == -1) all.append(text.text);
        assertTrue(all.toString().startsWith("Sphinx of black quartz, judge my vow. 0123456789\u00a7lBold"), all.toString());
        assertTrue(all.toString().contains("\u00a7oItalic"), all.toString());
    }
}
