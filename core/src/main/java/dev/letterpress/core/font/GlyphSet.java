package dev.letterpress.core.font;

/** Any thread may ask; the same code point and style give the same {@link Glyph} instance for as long as the set lives. */
public interface GlyphSet {
    int REGULAR = 0, BOLD = 1, ITALIC = 2, STYLES = (BOLD | ITALIC) + 1;

    GlyphSet NONE = new GlyphSet() {
        @Override public Glyph glyph(int codePoint, int style) { return null; }

        @Override public int[] sampleCodePoints() { return new int[0]; }

        @Override public GlyphSet at(float deviceScale) { return this; }
    };

    Glyph glyph(int codePoint, int style);

    int[] sampleCodePoints();

    /** The same fonts for text that is drawn at another scale than the rest of the game, see {@link Stack#at}. */
    GlyphSet at(float deviceScale);
}
