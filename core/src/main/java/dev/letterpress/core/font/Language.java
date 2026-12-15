package dev.letterpress.core.font;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/** A language or a script that a font can write, by the letters of a short text in it. */
public enum Language {
    ENGLISH("The quick brown fox 123"),
    GREEK("\u039e\u03b5\u03c3\u03ba\u03b5\u03c0\u03ac\u03b6\u03c9 \u03c4\u03b7\u03bd \u03c8\u03c5\u03c7\u03ae"),
    CYRILLIC("\u0421\u044a\u0435\u0448\u044c \u0435\u0449\u0451 \u044d\u0442\u0438\u0445 \u0431\u0443\u043b\u043e\u043a"),
    ARABIC("\u0645\u0631\u062d\u0628\u0627 \u0628\u0627\u0644\u0639\u0627\u0644\u0645",
        "\ufee2\ufedf\ufe8e\ufecc\ufedf\ufe8e\ufe91 \ufe8e\ufe92\ufea3\ufeae\ufee3"),
    HEBREW("\u05e9\u05dc\u05d5\u05dd \u05e2\u05d5\u05dc\u05dd", "\u05dd\u05dc\u05d5\u05e2 \u05dd\u05d5\u05dc\u05e9"),
    JAPANESE("\u3053\u3093\u306b\u3061\u306f\u4e16\u754c"),
    CHINESE("\u4f60\u597d\uff0c\u4e16\u754c"),
    KOREAN("\uc548\ub155\ud558\uc138\uc694 \uc138\uacc4"),
    HINDI("\u0928\u092e\u0938\u094d\u0924\u0947 \u0926\u0941\u0928\u093f\u092f\u093e"),
    THAI("\u0e2a\u0e27\u0e31\u0e2a\u0e14\u0e35\u0e0a\u0e32\u0e27\u0e42\u0e25\u0e01"),
    ARMENIAN("\u0532\u0561\u0580\u0565\u0582 \u0561\u0577\u056d\u0561\u0580\u0570"),
    GEORGIAN("\u10d2\u10d0\u10db\u10d0\u10e0\u10ef\u10dd\u10d1\u10d0 \u10db\u10e1\u10dd\u10e4\u10da\u10d8\u10dd"),
    /** For fonts of symbols and of scripts that are not here. */
    OTHER("");

    /** The text of the game is mostly made of these. */
    private static final String LATIN = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int FIRST_CHARACTER = 0x21, LAST_CHARACTER = 0x1FFFF, CHARACTERS = 12;

    private final String text, textOnTheScreen;

    Language(String text) {
        this(text, text);
    }

    /** textOnTheScreen: from the left to the right and with joined letters, as the game gives it to its fonts. */
    Language(String text, String textOnTheScreen) {
        this.text = text;
        this.textOnTheScreen = textOnTheScreen;
    }

    /** Those of a font with these characters. */
    public static Set<Language> of(IntPredicate has) {
        Set<Language> languages = EnumSet.noneOf(Language.class);
        for (Language language : values()) if (language.isWrittenWith(has)) languages.add(language);
        boolean onlyPlainLatin = languages.size() == 2 && languages.contains(ENGLISH);
        if (languages.size() > 1 && (!onlyPlainLatin || LatinText.isMadeForIt(has))) languages.remove(OTHER);
        return Collections.unmodifiableSet(languages);
    }

    /** Whether a font of these languages, from of(has), is made for Latin text. Of a font for English alone of() has found it out. */
    public static boolean madeForLatin(Set<Language> languages, IntPredicate has) {
        if (!languages.contains(ENGLISH)) return false;
        if (languages.size() == 1) return true;
        boolean onlyPlainLatin = languages.size() == 2 && languages.contains(OTHER);
        return !onlyPlainLatin && LatinText.isMadeForIt(has);
    }

    private boolean isWrittenWith(IntPredicate has) {
        // Without the joined forms the game gets the letters of Arabic from another font.
        return writes(has, this == ENGLISH ? LATIN : text + textOnTheScreen);
    }

    /** Whether a font with these characters has all of the text but its spaces. */
    static boolean writes(IntPredicate has, String text) {
        return text.codePoints().filter(cp -> !Character.isSpaceChar(cp)).allMatch(has);
    }

    /** What shows how a font with these characters writes the language. */
    String sample(IntPredicate shows) { return this == OTHER ? charactersOf(shows) : text; }

    /** The same for the text of the game. */
    String sampleOnTheScreen(IntPredicate shows) { return this == OTHER ? charactersOf(shows) : textOnTheScreen; }

    /** Those that make the font another one than those for Latin text, or else its first ones. */
    private static String charactersOf(IntPredicate shows) {
        String special = first(shows.and(LatinText::isOfAnotherKind));
        return special.isEmpty() ? first(shows.and(cp -> !Character.isSpaceChar(cp))) : special;
    }

    private static String first(IntPredicate wanted) {
        int[] found = IntStream.rangeClosed(FIRST_CHARACTER, LAST_CHARACTER).filter(wanted).limit(CHARACTERS).toArray();
        return new String(found, 0, found.length);
    }
}
