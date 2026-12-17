package dev.letterpress.core.dev;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlyphReportTest {
    private static final GlyphSet CAPITALS = new GlyphSet() {
        @Override
        public Glyph glyph(int codePoint, int style) {
            return codePoint >= 'A' && codePoint <= 'Z' ? new Glyph(6f, 1f, 0.5f, 0f, 0f, 5, 7, 1f, null) : null;
        }

        @Override
        public int[] sampleCodePoints() {
            return new int[]{'A'};
        }

        @Override
        public GlyphSet at(float deviceScale) {
            throw new UnsupportedOperationException();
        }
    };

    @Test
    void theLinesAreAsciiAndCountTheCodePoints() {
        String text = GlyphReport.unescaped("A\\u00e9\\ud83d\\ude00\\uZZ");
        assertEquals(8, text.length());
        assertEquals(Arrays.asList(
                "glyph U+0041: advance 6, picture 5 x 7",
                "glyph U+00E9: none",
                "glyph U+1F600: none",
                "glyph U+005C: none",
                "glyph U+0075: none",
                "glyph U+005A: advance 6, picture 5 x 7",
                "glyph U+005A: advance 6, picture 5 x 7",
                "glyphs: 3 of 7 code points have a glyph"),
                GlyphReport.lines(CAPITALS, text));
        assertEquals(Arrays.asList("glyph U+0041: none", "glyphs: 0 of 1 code points have a glyph; the game's own fonts draw everything"),
                GlyphReport.lines(null, "A"));
        assertEquals(2, GlyphReport.codePointsWithGlyph(CAPITALS, "AbC"));
        assertEquals(0, GlyphReport.codePointsWithGlyph(null, "AbC"));
    }

    @Test
    void anEscapeNeedsFourHexDigitsAndABackslashBeforeItStays() {
        assertEquals("\\uA \\A", GlyphReport.unescaped("\\uA \\\\u0041"));
        assertEquals("$1", GlyphReport.unescaped("\\u00241"));
    }
}
