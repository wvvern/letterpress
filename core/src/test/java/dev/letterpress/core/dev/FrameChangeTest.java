package dev.letterpress.core.dev;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FrameChangeTest {
    @Test
    void theShareCountsThePixelsWithAChannelMoreThanTheNoiseOff() {
        int[] before = new int[100], after = new int[100];
        Arrays.fill(before, 0xFF808080);
        Arrays.fill(after, 0xFF808080);
        after[0] = 0xFFFFFFFF;
        after[1] = 0xFF8080B1;
        after[2] = 0xFF80B080;
        after[3] = 0x00808080;
        assertEquals(0.02, FrameChange.share(before, after), 1e-9);
        assertEquals(0, FrameChange.share(before, before), 0);
    }

    @Test
    void theLineFailsOnTheWrongSideOfTheLimit() {
        assertEquals("framechanged title: 4.25% of the pixels changed (limit 0.50%)", FrameChange.line("framechanged", "title", 0.0425, true));
        assertEquals("! framechanged title: 0.00% of the pixels changed (limit 0.50%): the frame did not change",
                FrameChange.line("framechanged", "title", 0, true));
        assertEquals("framesame still: 0.10% of the pixels changed (limit 0.50%)", FrameChange.line("framesame", "still", 0.001, false));
        assertEquals("! framesame still: 100.00% of the pixels changed (limit 0.50%): the frame changed",
                FrameChange.line("framesame", "still", 1, false));
    }
}
