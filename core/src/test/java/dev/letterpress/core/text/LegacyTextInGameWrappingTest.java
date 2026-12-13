package dev.letterpress.core.text;

import dev.letterpress.core.text.GameWrapping.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyTextInGameWrappingTest {
    private static final String S = String.valueOf(LegacyText.SECTION);
    private static final int NARROWEST_CHAT = 40, SIGN = 90, BOOK = 116;
    private static final int[] GAME_WIDTHS = {NARROWEST_CHAT, SIGN, BOOK};
    private static final char WIDE = 'X', WIDEST_OWN = 'M';
    private static final String[] FUZZ_TOKENS = {"a", "b", "i", "W", "w", "#", " ", " ", "\n", "X", "M", "\uD83D\uDE00", "\uD83D\uDE01",
        S + "l", S + "o", S + "c", S + "r", S + "k"};
    private static final String[] FUZZ_FORMATS = {"", "", S + "l", S + "c", S + "c" + S + "o" + S + "l", S + "k" + S + "n"};
    private static final int FUZZ_TEXTS = 20000, FUZZ_TOKENS_IN_A_TEXT = 30, FUZZ_COMPONENTS = 3, FUZZ_WIDEST_LINE = 130;

    private final FakeGlyphs glyphs = new FakeGlyphs();
    private final RecordingHost host = new RecordingHost(glyphs);
    private final GameWrapping game = new GameWrapping(glyphs, host);

    LegacyTextInGameWrappingTest() {
        glyphs.add(WIDE, 110f);
        glyphs.add(WIDEST_OWN, 40f);
    }

    private static Component plain(String text) {
        return new Component("", text);
    }

    private static String visible(String text) {
        return text.replaceAll(S + ".", "").replace(" ", "").replace("\n", "");
    }

    private List<String> splitText(int maxWidth, boolean dropSpaceAtBreak, Component... components) {
        List<List<Component>> lines = game.splitText(Arrays.asList(components), maxWidth, dropSpaceAtBreak);
        String context = GameWrapping.getFormattedText(Arrays.asList(components)).replace(S, "&") + " at " + maxWidth;
        List<String> unformatted = new ArrayList<String>();
        for (List<Component> line : lines) {
            assertTrue(LegacyText.stringWidth(glyphs, host, GameWrapping.getFormattedText(line)) <= maxWidth, context);
            unformatted.add(GameWrapping.getUnformattedText(line));
        }
        assertEquals(visible(GameWrapping.getUnformattedText(Arrays.asList(components))), visible(String.join("", unformatted)), context);
        return unformatted;
    }

    @Test
    void splitTextEndsOnAGlyphWiderThanTheLine() {
        for (int maxWidth : GAME_WIDTHS) {
            assertEquals(Arrays.asList("X"), splitText(maxWidth, false, plain("X")));
            assertEquals(Arrays.asList(S + "cX"), splitText(maxWidth, false, plain(S + "cX")));
            assertEquals(Arrays.asList(S + "l" + S + "oXX"), splitText(maxWidth, false, plain(S + "l" + S + "oXX")));
            assertEquals(Arrays.asList(S + "lXX"), splitText(maxWidth, false, new Component(S + "l", "XX")));
        }
        assertEquals(Arrays.asList("ab X cd"), splitText(SIGN, false, plain("ab X cd")));
        assertEquals(Arrays.asList("abcde", " X cd"), splitText(NARROWEST_CHAT, false, plain("abcde X cd")));
        assertEquals(Arrays.asList("XXXXXXXX", "XX"), splitText(NARROWEST_CHAT, false, plain("XXXXXXXXXX")));
    }

    @Test
    void splitTextEndsOnAGlyphAsWideAsTheNarrowestChat() {
        assertEquals(Arrays.asList("M", "M", "a"), splitText(NARROWEST_CHAT, false, plain("MMa")));
        assertEquals(Arrays.asList("a", "M", "a"), splitText(NARROWEST_CHAT, false, plain("aMa")));
        assertEquals(Arrays.asList("abcdef", S + "cM", S + "ca"), splitText(NARROWEST_CHAT, false, plain("abcdef"), plain(S + "cMa")));
    }

    @Test
    void splitTextAfterAnotherComponentEndsOnAWideGlyph() {
        for (int maxWidth : GAME_WIDTHS) {
            assertEquals("abXXX", visible(String.join("", splitText(maxWidth, true, plain("ab"), plain("X"), plain(S + "cX X")))));
        }
    }

    @Test
    void splitTextPutsTheFormatOfAComponentInFrontOfEveryPart() {
        String bold = S + "l";
        assertEquals(Arrays.asList(bold + "aaaaa", bold + bold + "a", bold + bold + bold + " aaaaa", bold + bold + bold + bold + "a"),
                splitText(NARROWEST_CHAT, false, new Component(bold, "aaaaaa aaaaaa")));
        assertEquals(Arrays.asList(bold + "a", bold + "aaaaa", bold + bold + "a"),
                splitText(NARROWEST_CHAT, false, new Component(bold, "a\naaaaaa")));
    }

    @Test
    void splitTextMeasuresEachComponentOfALineAlone() {
        assertEquals(Arrays.asList(S + "laaabbb"), splitText(NARROWEST_CHAT, false, new Component(S + "l", "aaa"), plain("bbb")),
                "21 bold and 18 plain; in one string the bold would go on and make 42");
    }

    @Test
    void splitTextEndsAndKeepsEveryCharacterInLinesThatFit() {
        Random random = new Random(1);
        for (int i = 0; i < FUZZ_TEXTS; i++) {
            Component[] components = new Component[1 + random.nextInt(FUZZ_COMPONENTS)];
            for (int c = 0; c < components.length; c++) {
                components[c] = new Component(FUZZ_FORMATS[random.nextInt(FUZZ_FORMATS.length)], fuzzText(random));
            }
            int maxWidth = NARROWEST_CHAT + random.nextInt(FUZZ_WIDEST_LINE - NARROWEST_CHAT);
            splitText(maxWidth, false, components);
            splitText(maxWidth, true, components);
        }
    }

    @Test
    void wrapFormattedStringToWidthEndsAndKeepsEveryCharacterAtAnyWidth() {
        assertEquals("X\nX\na", game.wrapFormattedStringToWidth("XXa", 3));
        assertEquals(S + "cw\n" + S + "cw", game.wrapFormattedStringToWidth(S + "cww", 0));
        assertEquals("W\nW", game.wrapFormattedStringToWidth("W W", 1));
        Random random = new Random(2);
        for (int i = 0; i < FUZZ_TEXTS; i++) {
            String text = fuzzText(random);
            int wrapWidth = random.nextInt(FUZZ_WIDEST_LINE);
            String wrapped = game.wrapFormattedStringToWidth(text, wrapWidth);
            assertEquals(visible(text), visible(wrapped), text.replace(S, "&") + " at " + wrapWidth);
        }
    }

    private static String fuzzText(Random random) {
        StringBuilder text = new StringBuilder();
        int tokens = random.nextInt(FUZZ_TOKENS_IN_A_TEXT);
        for (int i = 0; i < tokens; i++) text.append(FUZZ_TOKENS[random.nextInt(FUZZ_TOKENS.length)]);
        return text.toString();
    }
}
