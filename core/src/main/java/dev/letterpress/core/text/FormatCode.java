package dev.letterpress.core.text;

final class FormatCode {
    static final int RESET = 21;

    private static final String CHARS = "0123456789abcdefklmnor";
    private static final int COLORS = 16, WHITE = 15;
    private static final int[] STYLES = {
        LegacyText.OBFUSCATED, LegacyText.BOLD, LegacyText.STRIKETHROUGH, LegacyText.UNDERLINE, LegacyText.ITALIC
    };

    private FormatCode() {}

    static int of(char c) {
        int code = CHARS.indexOf(Character.toLowerCase(c));
        return code < 0 ? WHITE : code;
    }

    static boolean isColor(int code) {
        return code < COLORS;
    }

    static int shadowColorOf(int color) {
        return color + COLORS;
    }

    static int styleAfter(int style, int code) {
        return isColor(code) || code == RESET ? LegacyText.PLAIN : style | STYLES[code - COLORS];
    }
}
