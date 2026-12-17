package dev.letterpress.core.dev;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FrameRegionTest {
    private static final int WIDTH = 10, HEIGHT = 4;
    private static final int[] FRAME = new int[WIDTH * HEIGHT];

    static {
        for (int i = 0; i < FRAME.length; i++) FRAME[i] = i;
    }

    private static int[] cut(String region) {
        return FrameRegion.parse(region).cut(FRAME, WIDTH, HEIGHT);
    }

    @Test
    void aRegionIsAPartOfTheFrameInPercent() {
        assertArrayEquals(new int[]{12, 13, 14, 22, 23, 24}, cut(" 20 25  50 75 "));
        assertArrayEquals(FRAME, cut("0 0 100 100"));
        assertArrayEquals(new int[]{39}, cut("99.9 99.9 100 100"), "at least one pixel");
    }

    @Test
    void noTextIsTheMiddleOfTheFrame() {
        assertSame(FrameRegion.MIDDLE, FrameRegion.parse(" "));
        assertArrayEquals(cut("40 40 60 60"), FrameRegion.MIDDLE.cut(FRAME, WIDTH, HEIGHT));
    }

    @Test
    void aRegionOutsideTheFrameOrWithNoAreaIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> FrameRegion.parse("10 10 20"));
        assertThrows(IllegalArgumentException.class, () -> FrameRegion.parse("50 10 20 30"));
        assertThrows(IllegalArgumentException.class, () -> FrameRegion.parse("0 0 100 101"));
        assertThrows(IllegalArgumentException.class, () -> FrameRegion.parse("-1 0 100 100"));
    }
}
