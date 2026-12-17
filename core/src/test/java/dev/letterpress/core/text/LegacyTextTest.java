package dev.letterpress.core.text;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyTextTest {
    private static final String S = String.valueOf(LegacyText.SECTION);
    private static final String SMILE = new String(Character.toChars(FakeGlyphs.SMILE)), NO_GLYPH_PAIR = "\ud83d\ude01";
    private static final int COLOR = 0x80FFEEDD, ALPHA = 0xFF000000, RED = 12, WHITE = 15, SHADOW_COLORS = 16;

    private final FakeGlyphs glyphs = new FakeGlyphs();
    private final RecordingHost host = new RecordingHost(glyphs);

    private static String code(int index) {
        return RecordingHost.hex(COLOR & ALPHA | RecordingHost.formatColorOf(index));
    }

    private float draw(String text, float x, float y, boolean shadow) {
        host.calls.clear();
        return LegacyText.draw(glyphs, host, text, x, y, COLOR, shadow);
    }

    private void calls(String... expected) {
        assertEquals(Arrays.asList(expected), host.calls);
    }

    private float width(String text) {
        return LegacyText.width(glyphs, host, text);
    }

    private String trim(String text, int width, boolean reverse) {
        return LegacyText.trim(glyphs, host, text, width, reverse);
    }

    private int lineBreak(String text, int wrapWidth) {
        return LegacyText.lineBreak(glyphs, host, text, wrapWidth);
    }

    @Test
    void plainTextMovesThePenByTheAdvances() {
        assertEquals(27.5f, draw("ab i", 10f, 20f, false));
        calls("glyph a 10.0 20.0 80FFEEDD", "glyph b 16.0 20.0 80FFEEDD", "glyph i 25.0 20.0 80FFEEDD");
        assertEquals(0f, draw("", 0f, 0f, false));
        calls();
    }

    @Test
    void aColorCodeSetsTheColorAndKeepsTheAlpha() {
        String codes = "0123456789abcdef";
        for (int i = 0; i < codes.length(); i++) {
            assertEquals(12f, draw("a" + S + codes.charAt(i) + "b", 0f, 0f, false));
            calls("glyph a 0.0 0.0 80FFEEDD", "glyph b 6.0 0.0 " + code(i));
            draw(S + codes.toUpperCase().charAt(i) + "b", 0f, 0f, false);
            calls("glyph b 0.0 0.0 " + code(i));
            draw(S + codes.charAt(i) + "b", 1f, 1f, true);
            calls("glyph b 0.5 0.5 " + code(i + SHADOW_COLORS));
        }
    }

    @Test
    void aColorCodeAndAResetSwitchTheStylesOff() {
        draw(S + "l" + S + "o" + S + "n" + S + "m" + S + "k" + S + "ca" + S + "l" + S + "rb", 0f, 0f, false);
        calls("glyph a 0.0 0.0 " + code(RED), "glyph b 6.0 0.0 80FFEEDD");
    }

    @Test
    void aCodeLetterIsLoweredWithTheUnicodeRulesOfTheGame() {
        char kelvinSign = (char) 0x212A;
        draw(S + kelvinSign + "#", 0f, 0f, false);
        calls("game # 0.0 0.0 80FFEEDD " + LegacyText.OBFUSCATED);
    }

    @Test
    void anUnknownCodeIsSwallowedAsWhite() {
        assertEquals(13f, draw(S + "la" + S + "zb", 0f, 0f, false));
        calls("glyph a:b 0.0 0.0 80FFEEDD", "glyph b 7.0 0.0 " + code(WHITE));
        draw(S + "?b", 1f, 1f, true);
        calls("glyph b 0.5 0.5 " + code(WHITE + SHADOW_COLORS));
        assertEquals(12f, width("a" + S + S + "b"));
    }

    @Test
    void aSectionSignAtTheEndIsACharacter() {
        assertEquals(6f, draw("a" + S, 0f, 0f, false));
        calls("glyph a 0.0 0.0 80FFEEDD", "game a7 6.0 0.0 80FFEEDD 0");
        assertEquals(6f, width("a" + S));
        glyphs.add(LegacyText.SECTION, 4f);
        assertEquals(10f, draw("a" + S, 0f, 0f, false));
        calls("glyph a 0.0 0.0 80FFEEDD", "glyph " + S + " 6.0 0.0 80FFEEDD");
        assertEquals(10f, width("a" + S));
    }

    @Test
    void boldAndItalicUseTheStyledFaces() {
        assertEquals(7f, draw(S + "la", 0f, 0f, false));
        calls("glyph a:b 0.0 0.0 80FFEEDD");
        assertEquals(6.5f, draw(S + "Oa", 0f, 0f, false));
        calls("glyph a:i 0.0 0.0 80FFEEDD");
        assertEquals(15f, draw(S + "o" + S + "Lab", 0f, 0f, false));
        calls("glyph a:bi 0.0 0.0 80FFEEDD", "glyph b:bi 7.5 0.0 80FFEEDD");
        assertEquals(26.5f, draw("a" + S + "lb" + S + "oc" + S + "rd", 0f, 0f, false));
        calls("glyph a 0.0 0.0 80FFEEDD", "glyph b:b 6.0 0.0 80FFEEDD", "glyph c:bi 13.0 0.0 80FFEEDD", "glyph d 20.5 0.0 80FFEEDD");
    }

    @Test
    void underlineAndStrikethroughAreOneBarForNeighbors() {
        assertEquals(28f, draw(S + "nab" + S + "rc", 10f, 20f, false));
        calls("glyph a 10.0 20.0 80FFEEDD", "glyph b 16.0 20.0 80FFEEDD", "bar 9.0 28.0 22.0 29.0 80FFEEDD", "glyph c 22.0 20.0 80FFEEDD");
        draw(S + "Ma b", 10f, 20f, false);
        calls("glyph a 10.0 20.0 80FFEEDD", "glyph b 19.0 20.0 80FFEEDD", "bar 10.0 23.0 25.0 24.0 80FFEEDD");
        draw(S + "m" + S + "na", 0f, 0f, false);
        calls("glyph a 0.0 0.0 80FFEEDD", "bar 0.0 3.0 6.0 4.0 80FFEEDD", "bar -1.0 8.0 6.0 9.0 80FFEEDD");
    }

    @Test
    void aBarEndsWhereTheColorOrTheStyleChanges() {
        draw(S + "na" + S + "c" + S + "nb" + S + "mc", 0f, 0f, false);
        calls("glyph a 0.0 0.0 80FFEEDD", "bar -1.0 8.0 6.0 9.0 80FFEEDD", "glyph b 6.0 0.0 " + code(RED), "bar 5.0 8.0 12.0 9.0 " + code(RED),
                "glyph c 12.0 0.0 " + code(RED), "bar 12.0 3.0 18.0 4.0 " + code(RED), "bar 11.0 8.0 18.0 9.0 " + code(RED));
        draw(S + "n" + S + "r", 0f, 0f, false);
        calls();
    }

    @Test
    void theShadowIsTheShadowOffsetFromTheGlyph() {
        assertEquals(23f, draw("ab", 11f, 21f, true));
        calls("glyph a 10.5 20.5 80FFEEDD", "glyph b 16.5 20.5 80FFEEDD");
        draw(S + "n" + S + "mab", 11f, 21f, true);
        calls("glyph a 10.5 20.5 80FFEEDD", "glyph b 16.5 20.5 80FFEEDD", "bar 10.5 23.5 22.5 24.5 80FFEEDD", "bar 9.5 28.5 22.5 29.5 80FFEEDD");

        FakeGlyphs full = new FakeGlyphs(1f);
        RecordingHost fullHost = new RecordingHost(full);
        assertEquals(17f, LegacyText.draw(full, fullHost, "a", 11f, 21f, COLOR, true));
        assertEquals(Collections.singletonList("glyph a 11.0 21.0 80FFEEDD"), fullHost.calls);
    }

    @Test
    void aShadowOffsetOfZeroDrawsNoShadow() {
        FakeGlyphs none = new FakeGlyphs(0f);
        RecordingHost noneHost = new RecordingHost(none);
        assertEquals(22f, LegacyText.draw(none, noneHost, S + "na#", 11f, 21f, COLOR, true));
        assertEquals(Arrays.asList("game # 17.0 21.0 80FFEEDD 0 shadow", "bar 16.0 29.0 22.0 30.0 80FFEEDD"), noneHost.calls);
        assertEquals(22f, LegacyText.draw(none, noneHost, S + "na#", 11f, 21f, COLOR, false));
    }

    @Test
    void aCharacterWithoutAGlyphGoesToTheGameFont() {
        assertEquals(17f, draw("a#b", 0f, 0f, false));
        calls("glyph a 0.0 0.0 80FFEEDD", "game # 6.0 0.0 80FFEEDD 0", "glyph b 11.0 0.0 80FFEEDD");
        assertEquals(17f, width("a#b"));
    }

    @Test
    void theGameFontGetsTheStylesAndItsBoldIsOneWider() {
        assertEquals(20f, draw(S + "la#b", 0f, 0f, false));
        calls("glyph a:b 0.0 0.0 80FFEEDD", "game # 7.0 0.0 80FFEEDD " + LegacyText.BOLD, "glyph b:b 13.0 0.0 80FFEEDD");
        assertEquals(20f, width(S + "la#b"));
        assertEquals(5f, draw(S + "o" + S + "k" + S + "n" + S + "m#", 0f, 0f, false));
        calls("game # 0.0 0.0 80FFEEDD " + (LegacyText.ITALIC | LegacyText.OBFUSCATED), "bar 0.0 3.0 5.0 4.0 80FFEEDD",
                "bar -1.0 8.0 5.0 9.0 80FFEEDD");
        assertEquals(6f, draw(S + "l\0#", 0f, 0f, false), "a character without a width stays without one in bold");
        assertEquals(6f, width(S + "l\0#"));
    }

    @Test
    void theGameFontKeepsTheShadowOffsetOfTheGame() {
        assertEquals(17f, draw(S + "c#a" + S + "n#", 1f, 1f, true));
        String red = code(RED + SHADOW_COLORS);
        calls("game # 1.0 1.0 " + red + " 0 shadow", "glyph a 5.5 0.5 " + red, "game # 12.0 1.0 " + red + " 0 shadow",
                "bar 11.0 9.0 17.0 10.0 " + red);
        draw(S + "na#", 1f, 1f, true);
        calls("glyph a 0.5 0.5 80FFEEDD", "bar -0.5 8.5 6.5 9.5 80FFEEDD", "game # 7.0 1.0 80FFEEDD 0 shadow", "bar 6.0 9.0 12.0 10.0 80FFEEDD");
    }

    @Test
    void aSurrogatePairWithAGlyphIsOneCharacter() {
        assertEquals(20f, draw("a" + SMILE + "b", 0f, 0f, false));
        calls("glyph a 0.0 0.0 80FFEEDD", "glyph " + SMILE + " 6.0 0.0 80FFEEDD", "glyph b 14.0 0.0 80FFEEDD");
        assertEquals(16f, draw(NO_GLYPH_PAIR + "b", 0f, 0f, false));
        calls("game d83d 0.0 0.0 80FFEEDD 0", "game de01 5.0 0.0 80FFEEDD 0", "glyph b 10.0 0.0 80FFEEDD");
        assertEquals(11f, draw("a\ud83d", 0f, 0f, false));
        assertEquals(11f, draw("\ude00a", 0f, 0f, false));
        assertEquals(20f, width("a" + SMILE + "b"));
        assertEquals(16f, width(NO_GLYPH_PAIR + "b"));

        assertEquals("aa", trim("aa" + SMILE + "a", 19, false));
        assertEquals("aa" + SMILE, trim("aa" + SMILE + "a", 20, false));
        assertEquals(SMILE + "a", trim("aa" + SMILE + "a", 14, true));
        assertEquals("a", trim("aa" + SMILE + "a", 13, true));
        assertEquals("\ude01a", trim("a" + NO_GLYPH_PAIR + "a", 11, true), "without a glyph the game counts and cuts chars");
        assertEquals(2, lineBreak("aa" + SMILE + "a", 19));
        assertEquals(4, lineBreak("aa" + SMILE + "a", 20));
    }

    @Test
    void widthsAreWhatDrawAdvances() {
        String[] texts = {"", "abc", "a b i", "iii", S + "labc", "ab" + S + "lcd" + S + "re", S + "o" + S + "li W#" + S + "r#", "a" + S,
            S + "k" + S + "nab #", "a" + SMILE + NO_GLYPH_PAIR, S + "l\0\u4e2d" + S + "x\u4e2d", "a\nb"};
        for (String text : texts) {
            float width = width(text);
            assertEquals(width, draw(text, 0f, 0f, false), text);
            assertEquals(width, draw(text, 0f, 0f, true), text);
            assertEquals(3.25f + width, draw(text, 3.25f, 9f, false), 1e-4f, text);
            assertEquals((int) Math.ceil(width), LegacyText.stringWidth(glyphs, host, text), text);
        }
        assertEquals(7.5f, width("iii"));
        assertEquals(8, LegacyText.stringWidth(glyphs, host, "iii"));
        assertEquals(0f, width(null));
        assertEquals(0, LegacyText.stringWidth(glyphs, host, null));
    }

    @Test
    void widthsRoundUpButNotForFloatNoise() {
        assertEquals(5, LegacyText.roundUp(5f));
        assertEquals(5, LegacyText.roundUp(5.0000005f));
        assertEquals(5, LegacyText.roundUp(4.9999995f));
        assertEquals(6, LegacyText.roundUp(5.01f));
        assertEquals(0, LegacyText.roundUp(0f));
        glyphs.add('t', 1f / 3f);
        assertEquals(3, LegacyText.stringWidth(glyphs, host, "ttttttttt"));
        assertEquals(4, LegacyText.stringWidth(glyphs, host, "tttttttttt"));
    }

    @Test
    void charWidthsRoundUp() {
        assertEquals(-1, LegacyText.charWidth(glyphs, host, LegacyText.SECTION));
        assertEquals(6, LegacyText.charWidth(glyphs, host, 'a'));
        assertEquals(3, LegacyText.charWidth(glyphs, host, 'i'));
        assertEquals(3, LegacyText.charWidth(glyphs, host, ' '));
        assertEquals(5, LegacyText.charWidth(glyphs, host, '#'));
        assertEquals(0, LegacyText.charWidth(glyphs, host, '\0'));
        assertEquals(5, LegacyText.charWidth(glyphs, host, '\ud83d'));
    }

    @Test
    void trimKeepsTheStartThatFits() {
        String text = "ab" + S + "lcd" + S + "re";
        assertEquals("", trim(text, 0, false));
        assertEquals("", trim(text, -3, false));
        assertEquals("", trim(text, 5, false));
        assertEquals("a", trim(text, 6, false));
        assertEquals("a", trim(text, 11, false));
        assertEquals("ab", trim(text, 12, false), "the code after a character that fits exactly is cut, as in the game");
        assertEquals("ab" + S + "l", trim(text, 13, false));
        assertEquals("ab" + S + "l", trim(text, 18, false), "a bold c is 7 wide");
        assertEquals("ab" + S + "lc", trim(text, 19, false));
        assertEquals("ab" + S + "lcd" + S + "r", trim(text, 31, false));
        assertEquals(text, trim(text, 32, false));
        assertEquals(text, trim(text, 1000, false));
        assertEquals("ii", trim("iii", 7, false));
        assertEquals("iii", trim("iii", 8, false));
        assertEquals("a#", trim("a#b", 11, false));
        assertEquals("", trim("", 10, false));
    }

    @Test
    void trimKeepsTheMarkOfACharacterThatFitsExactly() {
        glyphs.add(0x301, 0f);
        assertEquals("ab\u0301", trim("ab\u0301", 12, false));
        assertEquals("ab\u0301", trim("ab\u0301c", 12, false));
        assertEquals("ab", trim("ab" + S + "l\u0301", 12, false), "the code before it is still cut");
    }

    @Test
    void trimInReverseKeepsTheEndThatFitsAlone() {
        String text = "ab" + S + "lcd" + S + "re";
        assertEquals("", trim(text, 0, true));
        assertEquals("", trim(text, 5, true));
        assertEquals(S + "re", trim(text, 6, true));
        assertEquals("d" + S + "re", trim(text, 12, true), "alone, the d is not bold");
        assertEquals("cd" + S + "re", trim(text, 18, true));
        assertEquals("cd" + S + "re", trim(text, 19, true));
        assertEquals(S + "lcd" + S + "re", trim(text, 20, true), "with its code the end is bold and 7 + 7 + 6 wide");
        assertEquals("b" + S + "lcd" + S + "re", trim(text, 31, true));
        assertEquals(text, trim(text, 32, true));
        assertEquals("ii", trim("iii", 7, true));
        assertEquals("iii", trim("iii", 8, true));
        assertEquals(S + "cb", trim("a" + S + "cb", 6, true), "the letter of a code is not measured");
        assertEquals(S + "cb", trim("aa" + S + "cb", 11, true));
        assertEquals("", trim("", 10, true));
        for (int width = 0; width < 40; width++) {
            String end = trim(text, width, true);
            assertTrue(width(end) <= width && text.endsWith(end), end);
        }
    }

    @Test
    void trimInReverseLooksUpEachCharacterOnlyAFewTimes() {
        glyphs.add('z', 0f);
        String fittingTail = "aaaaa";
        for (String repeated : new String[] {"a", "z", "\0", SMILE, NO_GLYPH_PAIR, S + "l" + "z"}) {
            StringBuilder text = new StringBuilder(S + "l" + S + "o");
            for (int i = 0; i < 4000; i++) text.append(repeated);
            text.append("aaaaaaaaaaaaaaaaaaaa");
            glyphs.lookups = 0;
            assertEquals(fittingTail, trim(text.toString(), 30, true));
            assertTrue(glyphs.lookups < 10 * text.length(), glyphs.lookups + " lookups for " + text.length() + " chars of " + repeated);
        }
    }

    @Test
    void trimInReverseMeasuresTheEndOfALongTextExactly() {
        glyphs.add('t', 1f / 3f);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 100000; i++) text.append('t');
        assertEquals(90, trim(text.toString(), 30, true).length());
        assertEquals(90, trim(text.toString(), 30, false).length());
    }

    @Test
    void aGlyphWiderThanTheNarrowestGameLineGoesToTheGameFont() {
        glyphs.add('M', 40f);
        glyphs.add('X', 40.5f);
        glyphs.add(0x1F680, 110f);
        String widePair = new String(Character.toChars(0x1F680));

        assertEquals(40f, draw("M", 0f, 0f, false));
        calls("glyph M 0.0 0.0 80FFEEDD");
        assertEquals(40, LegacyText.charWidth(glyphs, host, 'M'));
        assertEquals("M", trim("Ma", 40, false));
        assertEquals(1, lineBreak("Ma", 40));

        assertEquals(11f, draw("aX", 0f, 0f, false));
        calls("glyph a 0.0 0.0 80FFEEDD", "game X 6.0 0.0 80FFEEDD 0");
        assertEquals(11f, width("aX"));
        assertEquals(5, LegacyText.charWidth(glyphs, host, 'X'));
        assertEquals("X", trim("Xa", 5, false));
        assertEquals("X", trim("aX", 5, true));
        assertEquals(1, lineBreak("Xa", 5));

        assertEquals(6f, draw(S + "lM", 0f, 0f, false), "the bold M is 41 wide");
        calls("game M 0.0 0.0 80FFEEDD " + LegacyText.BOLD);

        glyphs.add('N', 40.0005f);
        glyphs.samples = new int[] {'N'};
        draw(S + "kM", 0f, 0f, false);
        calls("glyph M 0.0 0.0 80FFEEDD");

        assertEquals(10f, draw(widePair, 0f, 0f, false));
        calls("game d83d 0.0 0.0 80FFEEDD 0", "game de80 5.0 0.0 80FFEEDD 0");
        assertEquals("\ud83d", trim(widePair, 5, false));
    }

    @Test
    void aLineBreaksAtTheLastSpaceThatFits() {
        assertEquals(7, lineBreak("aaa bbb", 39));
        assertEquals(3, lineBreak("aaa bbb", 38));
        assertEquals(3, lineBreak("aaa bbb", 21));
        assertEquals(3, lineBreak("aaa bbb", 20), "the space itself does not fit");
        assertEquals(3, lineBreak("aaa bbb", 18));
        assertEquals(2, lineBreak("aaa bbb", 17));
        assertEquals(7, lineBreak("aaa bbb ccc", 44), "the last of two spaces");
        assertEquals(3, lineBreak("aaa bbb ccc", 38));
        assertEquals(0, lineBreak(" aaaaaa", 20), "a space at the start is a place to break");
        assertEquals(0, lineBreak("", 20));
        assertEquals(3, lineBreak("iii", 8));
        assertEquals(2, lineBreak("iii", 7));
    }

    @Test
    void aWordLongerThanTheLineBreaksInside() {
        assertEquals(5, lineBreak("aaaaaaa", 30));
        assertEquals(5, lineBreak("aaaaaaa", 35));
        assertEquals(6, lineBreak("aaaaaaa", 36));
        assertEquals(7, lineBreak("aaaaaaa", 42));
        assertEquals(3, lineBreak("aaa bbbbbbbbb", 30), "a space before the long word still breaks");
        assertEquals(5, lineBreak("bbbbbbbbb", 30));
    }

    @Test
    void aNewlineEndsTheLine() {
        assertEquals(2, lineBreak("aa\nbb", 100));
        assertEquals(0, lineBreak("\naa", 100));
        assertEquals(2, lineBreak("aa\n", 12));
        assertEquals(1, lineBreak("a a\nbb", 14), "the line is full before the newline");
        assertEquals(3, lineBreak("a a\nbb", 15));
        assertEquals(4, lineBreak("a" + S + "\nb", 100), "a newline after a section sign is the character of a code");
    }

    @Test
    void aFormatCodeAtTheBreakStaysOnTheFirstLine() {
        assertEquals(7, lineBreak("aaaaa" + S + "cb", 30));
        assertEquals(8, lineBreak("aaaaa" + S + "cb", 36));
        assertEquals(6, lineBreak("aaaa" + S + "lbb", 30), "a bold b is 7 wide");
        assertEquals(7, lineBreak("aaaa" + S + "lbb", 31));
        assertEquals(9, lineBreak(S + "laaaa" + S + "cbb", 34), "a color ends bold");
        assertEquals(8, lineBreak(S + "laaaa" + S + "cbb", 33));
        assertEquals(3, lineBreak("aaa " + S + "cbbb", 30));
        assertEquals(5, lineBreak("aaa" + S + "c bbb", 30));
        assertEquals(3, lineBreak("aa" + S, 100));
    }

    @Test
    void aLineAlwaysTakesItsFirstCharacter() {
        assertEquals(1, lineBreak("W", 5));
        assertEquals(1, lineBreak("Wa", 5));
        assertEquals(3, lineBreak(S + "cWa", 5));
        assertEquals(1, lineBreak("#", 0));
        assertEquals(2, lineBreak(SMILE + "a", 3));
        assertEquals(0, lineBreak(" W", 2));
    }

    @Test
    void obfuscatedTextDrawsRandomGlyphsOfTheSameWidth() {
        Random same = new Random(RecordingHost.SEED);
        String[] six = {"a", "b", "c"};
        String first = six[same.nextInt(3)], second = six[same.nextInt(3)];
        same.nextInt(1);
        same.nextInt(1);
        String third = six[same.nextInt(3)] + ":b";
        assertEquals(24.5f, draw(S + "kad i" + S + "le", 0f, 0f, false));
        calls("glyph " + first + " 0.0 0.0 80FFEEDD", "glyph " + second + " 6.0 0.0 80FFEEDD", "glyph i 12.0 0.0 80FFEEDD",
                "glyph i 15.0 0.0 80FFEEDD", "glyph " + third + " 17.5 0.0 80FFEEDD");
        assertEquals(24.5f, width(S + "kad i" + S + "le"));
    }

    @Test
    void obfuscatedTextPicksEachMatchAndFallsBackToTheCharacter() {
        List<String> seen = new ArrayList<String>();
        for (int i = 0; i < 200; i++) {
            LegacyText.draw(glyphs, host, S + "kh", 0f, 0f, COLOR, false);
            String call = host.calls.remove(host.calls.size() - 1);
            if (!seen.contains(call)) seen.add(call);
        }
        Collections.sort(seen);
        assertEquals(Arrays.asList("glyph a 0.0 0.0 80FFEEDD", "glyph b 0.0 0.0 80FFEEDD", "glyph c 0.0 0.0 80FFEEDD"), seen);

        assertEquals(11f, draw(S + "kw", 0f, 0f, false));
        calls("glyph w 0.0 0.0 80FFEEDD");
        draw(S + "kW", 0f, 0f, false);
        calls("glyph W 0.0 0.0 80FFEEDD");
        glyphs.samples = new int[0];
        draw(S + "ka", 0f, 0f, false);
        calls("glyph a 0.0 0.0 80FFEEDD");
        glyphs.samples = new int[] {'#', 'i'};
        draw(S + "ka", 0f, 0f, false);
        calls("glyph a 0.0 0.0 80FFEEDD");
    }

    @Test
    void anObfuscatedShadowKeepsTheShadowOffset() {
        glyphs.samples = new int[] {'i'};
        draw(S + "k i", 1f, 1f, true);
        calls("glyph i 0.5 0.5 80FFEEDD", "glyph i 3.5 0.5 80FFEEDD");
    }
}
