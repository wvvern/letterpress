package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RaisedFaceTest {
    private static final float EPS = 2e-3f;

    /** Each letter is one upright stroke. */
    private static FakeFace strokes(float width) {
        FakeFace face = new FakeFace(' ', '~');
        face.right = face.left + width;
        return face;
    }

    @Test
    void thinStrokesGrowToThoseOfPlainText() {
        FakeFace thin = strokes(0.03f);
        Face raised = RaisedFace.of(thin);
        Measures before = thin.measure('H', GlyphSet.REGULAR), after = raised.measure('H', GlyphSet.REGULAR);
        float width = after.right - after.left;
        assertTrue(width > 0.06f && width < 0.1f, "width " + width);
        assertEquals(before.left, after.left, EPS, "the space before the letter stays");
        assertEquals(before.advance - before.right, after.advance - after.right, EPS, "and the one after it");
        assertEquals(before.top, after.top, EPS);
        assertEquals(0f, after.bottom, EPS);
        Outline outline = raised.outline('H', GlyphSet.REGULAR);
        float left = 1f, right = 0f, top = 0f, bottom = -1f;
        for (int i = 0; i < outline.x.length; i++) {
            left = Math.min(left, outline.x[i]);
            right = Math.max(right, outline.x[i]);
            top = Math.min(top, outline.y[i]);
            bottom = Math.max(bottom, outline.y[i]);
        }
        assertEquals(after.left, left, EPS);
        assertEquals(after.right, right, EPS);
        assertEquals(after.top, top, EPS);
        assertEquals(after.bottom, bottom, EPS);
        assertEquals(before.advance, raised.measure(' ', GlyphSet.REGULAR).advance, EPS);
    }

    @Test
    void aFontWithPlainStrokesOrWithoutLettersStaysAsItIs() {
        FakeFace plain = strokes(0.12f), kana = new FakeFace(0x3041, 0x3096);
        assertSame(plain, RaisedFace.of(plain));
        assertSame(kana, RaisedFace.of(kana));
    }
}
