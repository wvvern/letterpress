package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.EnumSet;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LanguageTest {
    @Test
    void aFontWritesTheLanguagesOfWhichItHasTheLetters() {
        assertEquals(Collections.singleton(Language.ENGLISH), Language.of(cp -> cp < 0x80));
        assertEquals(EnumSet.of(Language.ENGLISH, Language.GREEK, Language.CYRILLIC), Language.of(cp -> cp < 0x530));
        assertEquals(EnumSet.complementOf(EnumSet.of(Language.OTHER)), Language.of(cp -> true));
        assertEquals(Collections.singleton(Language.OTHER), Language.of(cp -> cp >= 0xE000 && cp < 0xF000), "only symbols");
        assertEquals(EnumSet.of(Language.ENGLISH, Language.OTHER), Language.of(cp -> cp < 0x80 || cp >= 0x2600 && cp < 0x2700), "symbols");
        assertEquals(Collections.singleton(Language.OTHER), Language.of(cp -> cp >= 'A' && cp <= 'Z'), "no small letters");
    }

    @Test
    void aFontIsMadeForLatinAsTheLongTestSays() {
        IntPredicate[] fonts = {cp -> cp < 0x80, cp -> cp < 0x530, cp -> true, cp -> cp < 0x80 || cp >= 0x2600 && cp < 0x2700,
            cp -> cp < 0x80 || cp >= 0x600 && cp < 0x700, cp -> cp >= 'A' && cp <= 'Z'};
        for (IntPredicate has : fonts) {
            boolean expected = Language.of(has).contains(Language.ENGLISH) && LatinText.isMadeForIt(has);
            assertEquals(expected, Language.madeForLatin(Language.of(has), has));
        }
    }

    @Test
    void aFontWithoutTheJoinedLettersDoesNotWriteArabic() {
        IntPredicate letters = cp -> cp < 0x80 || cp >= 0x600 && cp < 0x700, joined = cp -> cp >= 0xFE70 && cp < 0xFF00;
        assertEquals(EnumSet.of(Language.ENGLISH, Language.OTHER), Language.of(letters));
        assertEquals(EnumSet.of(Language.ENGLISH, Language.ARABIC), Language.of(letters.or(joined)));
    }

    @Test
    void aFontForNoneOfThemShowsItsFirstCharacters() {
        assertEquals("\ue000\ue001\ue002", Language.OTHER.sample(cp -> cp >= 0xE000 && cp < 0xE003));
        assertEquals("\u2600\u2601", Language.OTHER.sample(cp -> cp < 0x80 || cp == 0x2600 || cp == 0x2601), "not its Latin letters");
        assertEquals("The quick brown fox 123", Language.ENGLISH.sample(cp -> true));
    }
}
