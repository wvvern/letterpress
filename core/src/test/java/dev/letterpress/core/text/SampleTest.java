package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SampleTest {
    private static final float ADVANCE = 5f;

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

    private static Sample draw(GlyphSet glyphs, String text, int width, int height, int scale, float size) {
        return Sample.draw(glyphs, word -> 6f * word.length(), Arrays.asList(text.split("\n")), width * scale, height * scale, scale, size);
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
            boolean ink = sample.argb[y * sample.width + scale] == -1;
            if (ink && !before) rows++;
            before = ink;
        }
        return rows;
    }

    @Test
    void aLetterHasTheSizeOfTheGameInRealPixelsAtEveryScale() {
        for (int scale = 1; scale <= 6; scale++) {
            Sample sample = draw(new Boxes(scale, -1), "Sphinx of", 70, 20, scale, 9f);
            assertEquals(70 * scale, sample.width);
            assertEquals(20 * scale, sample.height);
            int letters = "Sphinxof".length();
            assertEquals(letters * 4 * 7 * scale * scale, count(sample, -1), "scale " + scale);
            assertEquals(letters * (4 + 7 - 1) * scale * scale, count(sample, 0xFF3F3F3F), "the shadow that the letters leave free, scale " + scale);
        }
    }

    @Test
    void largePixelsOfTheFontStayHard() {
        assertEquals(8 * 4 * 7 * 16, count(draw(new Boxes(1f, -1), "Sphinx of", 70, 20, 4, 9f), -1));
    }

    @Test
    void softEdgesOverNothingKeepTheirColor() {
        assertTrue(count(draw(new Boxes(1f, 0x80FFFFFF), "Sphinx", 60, 20, 1, 9f), 0x80FFFFFF) > 0);
    }

    @Test
    void onlyTheLinesWithRoomAreThere() {
        assertEquals(2, rowsOf(draw(new Boxes(2f, -1), "One\nTwo", 90, 23, 2, 9f), 2));
        assertEquals(1, rowsOf(draw(new Boxes(2f, -1), "One\nTwo", 90, 22, 2, 9f), 2));
        assertEquals(1, rowsOf(draw(new Boxes(2f, -1), "One\nTwo", 90, 30, 2, 16f), 2), "larger letters need more room");
    }

    @Test
    void theScaleGivesEachLineItsRoom() {
        assertEquals(2, Sample.scaleFor(2, 46));
        assertEquals(4, Sample.scaleFor(2, 97));
        assertEquals(1, Sample.scaleFor(2, 5));
    }

    @Test
    void whatTheFontsDoNotHaveIsTextForTheGame() {
        Sample sample = draw(new Boxes(2f, -1), "Hi \u4f60\u597d", 100, 20, 2, 9f);
        assertEquals(2, sample.gameTexts.size(), "the text and its shadow");
        Sample.GameText shadow = sample.gameTexts.get(0), text = sample.gameTexts.get(1);
        assertEquals("\u4f60\u597d", text.text);
        assertEquals(text.text, shadow.text);
        assertEquals(0xFF3F3F3F, shadow.argb);
        assertEquals(-1, text.argb);
        assertEquals(2, text.size);
        assertEquals(3 * (int) ADVANCE * 2, text.x);
        assertEquals(text.x + 2, shadow.x);
        assertEquals(text.y + 2, shadow.y);
    }

    @Test
    void theSecondLineIsInTheLanguageOfTheFont() {
        assertEquals("<Steve> gg, rematch?", Sample.lines(null).get(1));
        assertEquals("\u4f60\u597d", Sample.lines("\u4f60\u597d").get(1));
        assertEquals("\u05dd\u05d5\u05dc\u05e9", Sample.lines("\u05e9\u05dc\u05d5\u05dd").get(1), "from the right to the left");
    }
}
