package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

final class FakeGlyphs implements GlyphSet {
    static final int SMILE = 0x1F600;
    static final float DEFAULT_SHADOW_OFFSET = 0.5f;
    private static final float BOLD_EXTRA = 1f, ITALIC_EXTRA = 0.5f, SCALE = 4f;
    private static final int PICTURE_SIZE = 4;
    private static final String[] FACE_SUFFIX = {"", ":b", ":i", ":bi"};

    int[] samples = {'a', 'b', 'c', 'i', 'W'};
    int lookups;
    private final Map<Long, Glyph> glyphs = new HashMap<Long, Glyph>();
    private final Map<Glyph, String> names = new IdentityHashMap<Glyph, String>();
    private final float shadowOffset;

    FakeGlyphs() {
        this(DEFAULT_SHADOW_OFFSET);
    }

    FakeGlyphs(float shadowOffset) {
        this.shadowOffset = shadowOffset;
        for (char c = 'a'; c <= 'h'; c++) add(c, 6f);
        add('i', 2.5f);
        add('W', 9f);
        add('w', 11f);
        addBlank(' ', 3f);
        add(SMILE, 8f);
    }

    void add(int codePoint, float advance) {
        add(codePoint, advance, PICTURE_SIZE);
    }

    void addBlank(int codePoint, float advance) {
        add(codePoint, advance, 0);
    }

    String nameOf(Glyph glyph) {
        return names.get(glyph);
    }

    @Override
    public Glyph glyph(int codePoint, int style) {
        lookups++;
        return glyphs.get(key(codePoint, style));
    }

    @Override
    public int[] sampleCodePoints() {
        return samples;
    }

    @Override
    public GlyphSet at(float deviceScale) {
        throw new UnsupportedOperationException();
    }

    private void add(int codePoint, float advance, int pictureSize) {
        for (int face = 0; face < FACE_SUFFIX.length; face++) {
            float styled = advance + ((face & BOLD) != 0 ? BOLD_EXTRA : 0f) + ((face & ITALIC) != 0 ? ITALIC_EXTRA : 0f);
            Glyph glyph = new Glyph(styled, 0.25f, shadowOffset, 0f, 0f, pictureSize, pictureSize, SCALE, () -> new int[pictureSize * pictureSize]);
            glyphs.put(key(codePoint, face), glyph);
            names.put(glyph, new String(Character.toChars(codePoint)) + FACE_SUFFIX[face]);
        }
    }

    private static long key(int codePoint, int face) {
        return (long) codePoint << 2 | face;
    }
}
