package dev.letterpress.core.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ColorFieldTest {
    @Test
    void aColorIsWrittenWithSixDigits() {
        assertEquals("#FFFFFF", ColorField.format(0xFFFFFF));
        assertEquals("#00A0FF", ColorField.format(0x00A0FF));
    }

    @Test
    void theShortAndTheLongFormAreRead() {
        assertEquals(0x112233, ColorField.parse("#123"));
        assertEquals(0xAABBCC, ColorField.parse("abc"));
        assertEquals(0x00A0FF, ColorField.parse("#00a0ff"));
        assertEquals(0x000000, ColorField.parse("000000"));
    }

    @Test
    void anyOtherTextIsNoColor() {
        for (String text : new String[]{"", "#", "#12", "#1234", "#12345", "#1234567", "#GGGGGG", "12#456", "-12345", "+12"}) {
            assertEquals(-1, ColorField.parse(text), text);
        }
    }
}
