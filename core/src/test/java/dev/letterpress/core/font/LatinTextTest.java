package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LatinTextTest {
    private static boolean ofRanges(int... firstAndLast) { return LatinText.isMadeForIt(new FakeFace(firstAndLast)::has); }

    @Test
    void aFontWithTheLettersOfEuropeIsForLatinTextWhateverElseItHas() {
        assertTrue(ofRanges(' ', 0x17F));
        assertTrue(ofRanges(' ', 0x17F, 0x4E00, 0x9FFF), "a coding font with Chinese");
    }

    @Test
    void aSmallFontWithNothingElseIsForLatinText() {
        assertTrue(ofRanges(' ', '~'));
        assertTrue(ofRanges(' ', '~', 0x400, 0x45F, 0x2500, 0x25FF, 0xE000, 0xF000), "Cyrillic, boxes and icons of its own");
    }

    @Test
    void aFontForAnotherScriptOrForSymbolsIsNot() {
        assertFalse(ofRanges(' ', 0xFF, 0x3041, 0x3096), "kana");
        assertFalse(ofRanges(' ', '~', 0xD85, 0xDC6), "Sinhala");
        assertFalse(ofRanges(' ', '~', 0x2600, 0x26FF), "symbols");
        assertFalse(ofRanges(' ', '~', 0x1D400, 0x1D4FF), "mathematics");
    }
}
