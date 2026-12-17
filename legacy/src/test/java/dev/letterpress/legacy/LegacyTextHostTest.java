package dev.letterpress.legacy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LegacyTextHostTest {
    @Test
    void integerStartEndsAtStartPlusRoundedWidth() {
        assertEquals(30f, LegacyTextHost.endX(10f, 30f));
        assertEquals(31f, LegacyTextHost.endX(10f, 30.4f));
    }

    @Test
    void fractionalStartKeepsItsFraction() {
        assertEquals(30.5f, LegacyTextHost.endX(10.5f, 30.5f));
        assertEquals(10.5f, LegacyTextHost.endX(10.5f, 10.5f));
    }
}
