package dev.letterpress.core.font;

/**
 * A variable font as a regular one. Java draws only the weight with which the file of a variable font starts, and in some families that is the
 * thinnest one. The strokes grow here to those of plain text, and the letters keep their height.
 */
public final class RaisedFace implements Face {
    private static final float MOST_GROWTH = 0.04f, FULL_WIDTH = 0.95f;
    private static final int[] SAMPLES = {'H', 'E', 'n', 'o', 'e', 'l'};

    private final Face thin;
    private final float growth, heightScale;

    private RaisedFace(Face thin, float growth, float capHeight) {
        this.thin = thin;
        this.growth = growth;
        this.heightScale = capHeight / (capHeight + 2f * growth);
    }

    /** The same face when its strokes are not thin. */
    public static Face of(Face face) {
        for (int sample : SAMPLES) if (!face.has(sample)) return face;
        Proportions proportions = Proportions.of(face, GlyphSet.REGULAR, SAMPLES);
        float growth = Math.min(MOST_GROWTH, (Proportions.TYPICAL.stem - proportions.stem) / 2f);
        return growth <= 0f || !proportions.knowsCapHeight() ? face : new RaisedFace(face, growth, proportions.capHeight());
    }

    @Override
    public boolean has(int codePoint) { return thin.has(codePoint); }

    @Override
    public Measures measure(int codePoint, int style) {
        Measures m = thin.measure(codePoint, style);
        if (m == null || !m.hasOutline()) return m;
        float shift = shift(m);
        return new Measures(m.advance + 2f * shift, m.left - growth + shift, y(m.top - growth), m.right + growth + shift, y(m.bottom + growth));
    }

    @Override
    public Outline outline(int codePoint, int style) {
        Outline outline = thin.outline(codePoint, style);
        if (outline == null) return null;
        Outline grown = outline.grown(growth);
        float shift = shift(thin.measure(codePoint, style));
        float[] x = grown.x.clone(), y = grown.y.clone();
        for (int i = 0; i < x.length; i++) {
            x[i] += shift;
            y[i] = y(y[i]);
        }
        return new Outline(x, y, grown.ends);
    }

    /** A mark stays on its letter, and the characters of East Asia in their square. */
    private float shift(Measures measures) { return measures.advance <= 0f || measures.advance >= FULL_WIDTH ? 0f : growth; }

    /** The baseline and the height of the capitals stay. */
    private float y(float grown) { return (grown - growth) * heightScale; }

    @Override
    public byte[] cover(Outline outline, float cut, int width, int height) { return thin.cover(outline, cut, width, height); }
}
