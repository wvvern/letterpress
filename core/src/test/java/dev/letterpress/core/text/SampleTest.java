package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    private static Sample draw(GlyphSet glyphs, String other, int width, int height, int scale) {
        return Sample.draw(glyphs, word -> 6f * word.length(), other, width * scale, height * scale, scale);
    }

    private static int count(Sample sample, int argb, int from, int to) {
        int count = 0;
        for (int i = 0; i < sample.argb.length; i++) if (sample.argb[i] == argb && i % sample.width >= from && i % sample.width < to) count++;
        return count;
    }

    private static String textOfTheGame(Sample sample) {
        StringBuilder all = new StringBuilder();
        for (Sample.GameText text : sample.gameTexts) all.append(text.text).append('\n');
        return all.toString();
    }

    @Test
    void aLetterHasTheSizeOfTheGameInRealPixelsAtEveryScale() {
        int letters = "Red12896".length();
        for (int scale = 1; scale <= 6; scale++) {
            Sample sample = draw(new Boxes(scale, -1), null, 400, 50, scale);
            assertEquals(400 * scale, sample.width);
            assertEquals(50 * scale, sample.height);
            assertEquals(letters * 4 * 7 * scale * scale, count(sample, 0xFFFF5555, 300 * scale, 400 * scale), "the red text, scale " + scale);
        }
    }

    @Test
    void largePixelsOfTheFontStayHard() {
        assertEquals(8 * 4 * 7 * 16, count(draw(new Boxes(1f, -1), null, 400, 50, 4), 0xFFFF5555, 1200, 1600));
    }

    @Test
    void itCoversItsWholeGround() {
        for (int pixel : draw(new Boxes(2f, 0x80FFFFFF), null, 333, 41, 2).argb) assertEquals(0xFF, pixel >>> 24);
    }

    @Test
    void theNumbersOfTheScoreboardStandAtItsRightEdge() {
        Sample sample = draw(new Boxes(1f, -1), null, 400, 50, 1);
        assertEquals(2 * 4 * 7, count(sample, 0xFFFF5555, 387, 391), "the last digit of both numbers");
        assertEquals(0, count(sample, 0xFFFF5555, 391, 400));
    }

    @Test
    void whatHasNoRoomIsLeftOut() {
        String all = textOfTheGame(draw(GlyphSet.NONE, null, 500, 50, 2));
        for (String part : new String[] {"The quick fox", "Blue", "Sharpness V", "128"}) assertTrue(all.contains(part), part);
        String narrow = textOfTheGame(draw(GlyphSet.NONE, null, 222, 40, 2));
        assertTrue(narrow.contains("Sharpness V") && narrow.contains("rematch?"), narrow);
        assertFalse(narrow.contains("Blue"), narrow);
        assertFalse(textOfTheGame(draw(GlyphSet.NONE, null, 130, 40, 2)).contains("Sharpness"));
    }

    @Test
    void noPartRunsIntoAnotherOne() {
        for (float advance = 4; advance < 40; advance += 3) {
            float wide = advance;
            List<Sample.GameText> texts = Sample.draw(GlyphSet.NONE, text -> wide * text.length(), null, 300, 50, 1).gameTexts;
            for (Sample.GameText left : texts) {
                float end = left.x + wide * left.text.length();
                assertTrue(end <= 300 - 8 + 1, left.text);
                for (Sample.GameText right : texts) {
                    boolean isBeside = right.x > left.x + 1 && Math.abs(right.y - left.y) < 9 && isShadow(left) == isShadow(right);
                    assertTrue(!isBeside || end <= right.x, left.text + " runs into " + right.text + ", advance " + wide);
                }
            }
        }
    }

    private static boolean isShadow(Sample.GameText text) { return (text.argb & 0xC0C0C0) == 0; }

    @Test
    void aWindowOfAnySizeDrawsWithoutAnError() {
        for (int width = 1; width < 400; width += 7) for (int height = 1; height < 70; height += 5) draw(new Boxes(1f, -1), null, width, height, 1);
    }

    @Test
    void theScaleLeavesRoomForAllPlacesAndIsReadableInASmallWindow() {
        assertEquals(2, Sample.scaleFor(668, 100));
        assertEquals(2, Sample.scaleFor(444, 80));
        assertEquals(5, Sample.scaleFor(1684, 250));
        assertEquals(1, Sample.scaleFor(5, 5));
        assertEquals(2, Sample.scaleFor(842, 160), "three times the size is too wide");
    }

    @Test
    void whatTheFontsDoNotHaveIsTextForTheGame() {
        Sample sample = draw(new Boxes(2f, -1), "\u4f60\u597d", 400, 50, 2);
        assertEquals(2, sample.gameTexts.size(), "the text and its shadow");
        Sample.GameText shadow = sample.gameTexts.get(0), text = sample.gameTexts.get(1);
        assertEquals("\u4f60\u597d", text.text);
        assertEquals(text.text, shadow.text);
        assertEquals(0xFF3F3F3F, shadow.argb);
        assertEquals(-1, text.argb);
        assertEquals(2, text.size);
        assertEquals((8 + 4 + "<Alex> ".length() * (int) ADVANCE) * 2, text.x);
        assertEquals(text.x + 2, shadow.x);
        assertEquals(text.y + 2, shadow.y);
    }
}
