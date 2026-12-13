package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StyleWordsTest {
    @Test
    void theWeightAndTheWidthAtTheEndAreNoPartOfTheFamily() {
        for (String style : new String[] {"Thin", "Th", "Light", "Lt", "Med", "Md", "Blk", "Bk", "Black", "Extra Light", "SemiBold", "Semi Bold",
            "Condensed", "Thin Condensed", "Extra Condensed Light"}) {
            assertEquals("Noto Sans Arabic UI", StyleWords.familyOf("Noto Sans Arabic UI " + style), style);
        }
        for (String name : new String[] {"Noto Sans Mono", "Black", "Thin Lines", "Noto Serif Display", "Hack", "Semi"}) {
            assertEquals(name, StyleWords.familyOf(name));
        }
    }

    @Test
    void theWordsGiveTheWeightAndTheWidth() {
        assertEquals(400, StyleWords.weight("Regular"));
        assertEquals(400, StyleWords.weight("Italic"));
        assertEquals(200, StyleWords.weight("Extra Light"));
        assertEquals(600, StyleWords.weight("Semi-Bold Italic"));
        assertEquals(900, StyleWords.weight("Condensed Black"));
        assertEquals(3, StyleWords.width("Condensed Black"));
        assertEquals(2, StyleWords.width("Extra Condensed Bold"));
        assertEquals(5, StyleWords.width("Extra Bold"));
    }
}
