package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PixelMathTest {

    @Test
    void fullSmoothingKeepsTheCoverage() {
        for (int c = 0; c <= 255; c++) assertEquals(c, PixelMath.smooth(c, 100));
    }

    @Test
    void noSmoothingCutsAtOneHalf() {
        for (int c = 0; c <= 255; c++) assertEquals(c >= 128 ? 255 : 0, PixelMath.smooth(c, 0), "coverage " + c);
    }

    @Test
    void lessSmoothingMakesTheEdgeSteeper() {
        for (int smoothing : new int[] {1, 25, 50, 75, 99}) {
            int[] curve = PixelMath.curve(smoothing);
            assertEquals(0, curve[0]);
            assertEquals(255, curve[255]);
            for (int c = 1; c <= 255; c++) assertTrue(curve[c] >= curve[c - 1], "the curve never falls");
            for (int c = 0; c <= 255; c++) {
                assertEquals(255 - curve[255 - c], curve[c], 1, "the curve is the same on both sides of one half");
                int kept = PixelMath.smooth(c, 100);
                assertTrue(c < 128 ? curve[c] <= kept : curve[c] >= kept, "it moves every value away from one half");
            }
        }
        assertEquals(64, PixelMath.smooth(96, 50), 1, "half the smoothing doubles the distance from one half");
        assertEquals(0, PixelMath.smooth(63, 50));
        assertEquals(255, PixelMath.smooth(192, 50));
    }

    @Test
    void warmthMovesTheColorToOrangeOrBlue() {
        assertEquals(0xFFFFFF, PixelMath.tint(0xFFFFFF, 0));
        assertEquals(0x123456, PixelMath.tint(0x123456, 0));
        int warm = PixelMath.tint(0xFFFFFF, 100), cold = PixelMath.tint(0xFFFFFF, -100);
        assertEquals(0xFF, warm >> 16);
        assertTrue((warm >> 8 & 0xFF) < 0xFF && (warm & 0xFF) < (warm >> 8 & 0xFF), "orange: red, less green, least blue");
        assertEquals(0xFF, cold & 0xFF);
        assertTrue((cold >> 8 & 0xFF) < 0xFF && (cold >> 16) < (cold >> 8 & 0xFF), "blue: blue, less green, least red");
        int half = PixelMath.tint(0xFFFFFF, 50);
        assertTrue((half & 0xFF) > (warm & 0xFF) && (half & 0xFF) < 0xFF, "half the warmth is between");
        assertEquals(0, PixelMath.tint(0x000000, 100));
        assertEquals(0x800000, PixelMath.tint(0x800000, 100), "red stays");
    }

    @Test
    void thePictureHasTheTintEverywhereAndTheCoverageAsAlpha() {
        byte[] coverage = {0, 64, (byte) 128, (byte) 255};
        assertArrayEquals(new int[] {0x00FFAA33, 0x40FFAA33, 0x80FFAA33, 0xFFFFAA33},
                PixelMath.argb(coverage, PixelMath.curve(100), 0xFFAA33));
        assertArrayEquals(new int[] {0x00FFFFFF, 0x00FFFFFF, 0xFFFFFFFF, 0xFFFFFFFF},
                PixelMath.argb(coverage, PixelMath.curve(0), 0xFFFFFF));
    }
}
