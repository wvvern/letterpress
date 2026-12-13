package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DerivedStylesTest {
    // One font pixel is one GUI pixel: a bar of 1 x 8 from the top of the line.
    private final Glyph bar = new Glyph(3f, 1f, 1f, 1f, 0f, 1, 8, 1f, () -> {
        int[] pixels = new int[8];
        Arrays.fill(pixels, 0x80FFAA00);
        return pixels;
    });
    private final GlyphSet styles = new DerivedStyles(new GlyphSet() {
        @Override
        public Glyph glyph(int codePoint, int style) {
            assertEquals(REGULAR, style);
            return codePoint == 'l' ? bar : null;
        }

        @Override public int[] sampleCodePoints() { return new int[] {'l'}; }

        @Override public GlyphSet at(float deviceScale) { return this; }
    });

    @Test
    void boldIsDrawnTwice() {
        Glyph bold = styles.glyph('l', GlyphSet.BOLD);
        assertEquals(4f, bold.advance);
        assertEquals(1f, bold.left);
        assertEquals(2, bold.width);
        int[] expected = new int[16];
        Arrays.fill(expected, 0x80FFAA00);
        assertArrayEquals(expected, bold.pixels());
    }

    @Test
    void italicLeansAsInTheGame() {
        Glyph italic = styles.glyph('l', GlyphSet.ITALIC);
        assertEquals(3f, italic.advance);
        assertEquals(0f, italic.left, "a row 7 under the top goes back by 0.75");
        assertEquals(3, italic.width);
        assertEquals(0x80FFAA00, italic.pixels()[2], "the top row goes on by 1");
        assertEquals(0x80FFAA00, italic.pixels()[7 * 3]);
    }

    @Test
    void boldLettersWithSoftEdgesGetDarkerWhereTheyMeet() {
        Glyph wide = new Glyph(3f, 1f, 1f, 0f, 0f, 2, 1, 1f, () -> new int[] {0x80FFFFFF, 0x80FFFFFF});
        GlyphSet one = new DerivedStyles(new GlyphSet() {
            @Override public Glyph glyph(int codePoint, int style) { return wide; }

            @Override public int[] sampleCodePoints() { return new int[0]; }

            @Override public GlyphSet at(float deviceScale) { return this; }
        });
        assertArrayEquals(new int[] {0x80FFFFFF, 0xC0FFFFFF, 0x80FFFFFF}, one.glyph('a', GlyphSet.BOLD).pixels());
    }

    @Test
    void whatIsNotThereStaysWithTheGame() {
        assertNull(styles.glyph('x', GlyphSet.BOLD));
        assertEquals(bar, styles.glyph('l', GlyphSet.REGULAR));
    }
}
