package dev.letterpress.core.font;

public interface GlyphSet {
    int REGULAR = 0, BOLD = 1, ITALIC = 2, STYLES = (BOLD | ITALIC) + 1;

    GlyphSet NONE = new GlyphSet() {
        @Override public Glyph glyph(int codePoint, int style) { return null; }

        @Override public int[] sampleCodePoints() { return new int[0]; }

        @Override public GlyphSet at(float deviceScale) { return this; }
    };

    Glyph glyph(int codePoint, int style);

    int[] sampleCodePoints();

    GlyphSet at(float deviceScale);
}
