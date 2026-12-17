package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

final class Cursor {
    private final GlyphSet glyphs;
    private final LegacyText.Host host;
    private final String text;
    private int start, end, style, code;
    private boolean atCode;
    private Glyph glyph;
    private float advance;

    Cursor(GlyphSet glyphs, LegacyText.Host host, String text) {
        this.glyphs = glyphs;
        this.host = host;
        this.text = text;
    }

    Cursor restartAt(int index, int style) {
        end = index;
        this.style = style;
        return this;
    }

    boolean next() {
        if (end >= text.length()) return false;
        start = end;
        char c = text.charAt(start);
        atCode = c == LegacyText.SECTION && start + 1 < text.length();
        if (atCode) {
            code = FormatCode.of(text.charAt(start + 1));
            style = FormatCode.styleAfter(style, code);
            glyph = null;
            advance = 0f;
            end = start + 2;
        } else {
            int codePoint = text.codePointAt(start);
            glyph = FontChoice.ownGlyph(glyphs, codePoint, style & LegacyText.FACES);
            advance = FontChoice.advance(glyph, host, c, style);
            end = start + (glyph == null ? 1 : Character.charCount(codePoint));
        }
        return true;
    }

    int start() {
        return start;
    }

    int end() {
        return end;
    }

    int style() {
        return style;
    }

    boolean atCode() {
        return atCode;
    }

    int code() {
        return code;
    }

    char firstChar() {
        return text.charAt(start);
    }

    Glyph glyph() {
        return glyph;
    }

    float advance() {
        return advance;
    }
}
