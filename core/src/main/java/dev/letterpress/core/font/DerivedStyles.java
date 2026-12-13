package dev.letterpress.core.font;

/** Bold and italic as a game makes them that knows only the regular face: bold is drawn twice, and italic leans. */
public final class DerivedStyles implements GlyphSet {
    // BakedGlyph.render: the slant of a row, from its place under the top of the line.
    private static final float LEAN = 0.25f, LEAN_AT_THE_TOP = 1f;

    private final GlyphSet glyphs;

    public DerivedStyles(GlyphSet glyphs) {
        this.glyphs = glyphs;
    }

    @Override
    public Glyph glyph(int codePoint, int style) {
        Glyph regular = glyphs.glyph(codePoint, REGULAR);
        if (regular == null || style == REGULAR) return regular;
        boolean bold = (style & BOLD) != 0, italic = (style & ITALIC) != 0;
        float advance = regular.advance + (bold ? regular.boldOffset : 0f);
        if (regular.blank()) return new Glyph(advance, 0f, regular.shadowOffset, 0f, 0f, 0, 0, regular.scale, null);
        int second = bold ? Math.round(regular.boldOffset * regular.scale) : 0;
        int highest = italic ? lean(regular, 0) : 0, lowest = italic ? lean(regular, regular.height - 1) : 0;
        int width = regular.width + second + highest - lowest;
        return new Glyph(advance, 0f, regular.shadowOffset, regular.left + lowest / regular.scale, regular.top, width, regular.height,
                regular.scale, () -> paint(regular, italic, second, lowest, width));
    }

    private static int lean(Glyph glyph, int row) {
        return Math.round((LEAN_AT_THE_TOP - LEAN * (glyph.top + row / glyph.scale)) * glyph.scale);
    }

    private static int[] paint(Glyph glyph, boolean italic, int second, int lowest, int width) {
        int[] from = glyph.pixels(), to = new int[width * glyph.height];
        for (int y = 0; y < glyph.height; y++) {
            int start = y * width + (italic ? lean(glyph, y) - lowest : 0);
            for (int x = 0; x < glyph.width; x++) {
                int pixel = from[y * glyph.width + x];
                to[start + x] = both(to[start + x], pixel);
                if (second > 0) to[start + x + second] = both(to[start + x + second], pixel);
            }
        }
        return to;
    }

    // A glyph has one color, so only the alpha adds up.
    private static int both(int under, int over) {
        int a = under >>> 24, b = over >>> 24;
        return a == 0 ? over : a + b - a * b / 255 << 24 | over & 0xFFFFFF;
    }

    @Override public int[] sampleCodePoints() { return glyphs.sampleCodePoints(); }

    @Override public GlyphSet at(float deviceScale) { return new DerivedStyles(glyphs.at(deviceScale)); }
}
