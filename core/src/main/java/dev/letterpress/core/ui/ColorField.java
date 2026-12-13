package dev.letterpress.core.ui;

import java.util.Locale;

final class ColorField {
    static final int NO_COLOR = -1;
    private static final String WIDEST = "#DDDDDD";

    private final Ui ui;
    private final TextField hex = new TextField(7, c -> Character.digit(c, 16) >= 0 || c == '#');

    ColorField(Ui ui) {
        this.ui = ui;
    }

    static int fullWidth(Ui ui) {
        return ui.width(WIDEST) + 2 * Ui.INSET + 4;
    }

    static String format(int rgb) {
        return String.format(Locale.ROOT, "#%06X", rgb);
    }

    static int parse(String text) {
        String digits = text.startsWith("#") ? text.substring(1) : text;
        if (digits.length() != 3 && digits.length() != 6) return NO_COLOR;
        int rgb = 0;
        for (char c : digits.toCharArray()) {
            int digit = Character.digit(c, 16);
            if (digit < 0) return NO_COLOR;
            rgb = digits.length() == 3 ? rgb << 8 | digit * 17 : rgb << 4 | digit;
        }
        return rgb;
    }

    int draw(String id, int x, int y, int w, int h, int rgb) {
        if (!ui.isFocused(id)) {
            hex.set(format(rgb));
            hex.selectAll();
        }
        boolean edited = ui.textField(id, hex, x, y, w, h, null, "#RRGGBB", "Type a color as #RGB or #RRGGBB.");
        int typed = edited ? parse(hex.text()) : NO_COLOR;
        return typed == NO_COLOR ? rgb : typed;
    }
}
