package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

final class FontChoice {
    // The game's GuiUtilRenderComponents.splitText never ends on a character wider than its line; its narrowest line is the narrowest chat.
    private static final float NARROWEST_GAME_LINE = 40f;
    private static final float GAME_BOLD_EXTRA = 1f;

    private FontChoice() {}

    static Glyph ownGlyph(GlyphSet glyphs, int codePoint, int face) {
        if (codePoint >= Character.MIN_SURROGATE && codePoint <= Character.MAX_SURROGATE) return null;
        Glyph glyph = glyphs.glyph(codePoint, face);
        return glyph != null && glyph.advance > NARROWEST_GAME_LINE ? null : glyph;
    }

    static float advance(Glyph ownGlyph, LegacyText.Host host, char c, int style) {
        if (ownGlyph != null) return ownGlyph.advance;
        float advance = host.gameAdvance(c);
        if (advance <= 0f) return 0f;
        return (style & LegacyText.BOLD) != 0 ? advance + GAME_BOLD_EXTRA : advance;
    }
}
