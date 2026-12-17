package dev.letterpress.core.font;

import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/** Whether a font that has the letters A to Z is made for text with them, or for another script or for symbols. */
public final class LatinText {
    /** Of Polish, Czech, Hungarian and Turkish. A font for another script mostly leaves these out. */
    private static final String LETTERS_OF_EUROPE =
        "\u0105\u0107\u0119\u0142\u0144\u015b\u017a\u017c\u010d\u011b\u0159\u0161\u017e\u0151\u0171\u011f\u0131\u015f";
    private static final int MOST_OTHERS = 26, FIRST_OTHER = 0x530, LAST = 0x1FFFF;

    private LatinText() {}

    /** A small font with only the plain letters is for Latin text too, as long as there is nothing else in it. */
    public static boolean isMadeForIt(IntPredicate has) {
        if (LETTERS_OF_EUROPE.chars().allMatch(has)) return true;
        int others = 0;
        for (int cp = FIRST_OTHER; cp <= LAST; cp++) if (has.test(cp) && isOfAnotherKind(cp) && ++others > MOST_OTHERS) return false;
        return true;
    }

    /** The capitals or the small letters from A to Z. */
    static boolean hasLetters(IntPredicate has) {
        return IntStream.rangeClosed('A', 'Z').allMatch(has) || IntStream.rangeClosed('a', 'z').allMatch(has);
    }

    static boolean isOfAnotherKind(int codePoint) {
        // Symbols, pictures and mathematical letters.
        if (codePoint >= 0x2600 && codePoint < 0x27C0 || codePoint >= 0x1D000 && codePoint < 0x20000) return true;
        if (!Character.isLetter(codePoint)) return false;
        switch (Character.UnicodeScript.of(codePoint)) {
            case LATIN:
            case GREEK:
            case CYRILLIC:
            case COMMON:
                return false;
            default:
                return true;
        }
    }
}
