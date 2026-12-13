package dev.letterpress.core.font;

import dev.letterpress.core.config.Tuning;

final class LayerGlyphs {
    private static final int WEAKEST_VISIBLE_ALPHA = 64;
    // Java samples the edges of a pixel in 8 rows, and a thinner stroke can lie between two of them.
    private static final float MARGIN_THAT_MEETS_A_SAMPLE = 0.25f;

    private final LoadedLayer layer;
    private final Geometry[] geometryByStyle = new Geometry[GlyphSet.STYLES];
    private final int[] alphaByCoverage;
    private final int[] faintAlphaByCoverage;
    private final int weakestVisibleCoverage;
    private final int rgb;
    private final CodePointCache<Glyph> glyphs = new CodePointCache<Glyph>(this::make);

    LayerGlyphs(LoadedLayer layer, float deviceScale) {
        Tuning tuning = layer.layer.tuning;
        this.layer = layer;
        for (int style = 0; style < GlyphSet.STYLES; style++) {
            geometryByStyle[style] = new Geometry(tuning, deviceScale, layer.font.proportions(GlyphSet.REGULAR), layer.font.proportions(style));
        }
        this.alphaByCoverage = PixelMath.curve(tuning.smoothing);
        this.weakestVisibleCoverage = PixelMath.leastCoverage(alphaByCoverage, WEAKEST_VISIBLE_ALPHA);
        this.faintAlphaByCoverage = PixelMath.scaledTo(alphaByCoverage[weakestVisibleCoverage], alphaByCoverage);
        this.rgb = PixelMath.tint(tuning.color, tuning.warmth);
    }

    boolean draws(int codePoint) {
        return layer.draws(codePoint);
    }

    Glyph glyph(int codePoint, int style) {
        return glyphs.get(codePoint, style);
    }

    private Glyph make(int codePoint, int style) {
        if (LoadedLayer.isInvisible(codePoint)) return new Glyph(0f, 0f, 0f, 0f, 0f, 0, 0, geometryByStyle[style].scale, null);
        try {
            Measures measures = layer.font.measure(codePoint, style);
            Geometry geometry = geometryByStyle[style];
            Geometry.Placement placement = measures == null ? null : geometry.place(measures, role(codePoint));
            return placement == null ? null : glyph(codePoint, style, geometry, placement);
        } catch (Throwable e) {
            layer.font.warnOnce(e);
            return null;
        }
    }

    // The upright face decides for every style: a slant moves ink across the pen, and a mark must not change its place with the style.
    private Geometry.Role role(int codePoint) {
        int type = Character.getType(codePoint);
        boolean mark = type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK;
        return mark ? Geometry.roleOfMark(layer.font.measure(codePoint, GlyphSet.REGULAR)) : Geometry.Role.LETTER;
    }

    private Glyph glyph(int codePoint, int style, Geometry geometry, Geometry.Placement p) {
        float scale = geometry.scale, advance = p.advance / scale;
        // The game adds the offset of its bold text to the advance.
        float boldOffset = p.advance == 0 ? 0f : geometry.boldOffset;
        if (p.width == 0) return new Glyph(advance, boldOffset, geometry.shadowOffset, 0f, 0f, 0, 0, scale, null);
        return new Glyph(advance, boldOffset, geometry.shadowOffset, p.left / scale, (geometry.baselineRow + p.top) / scale,
                p.width, p.height, scale, () -> paint(codePoint, style, geometry, p));
    }

    private int[] paint(int codePoint, int style, Geometry geometry, Geometry.Placement p) {
        try {
            Outline outline = layer.font.outline(codePoint, style);
            if (outline != null) return visible(geometry.inPicture(outline, p), geometry.cut(), p);
        } catch (Throwable e) {
            layer.font.warnOnce(e);
        }
        return new int[p.width * p.height];
    }

    // No slider may take a whole character away. One that the cut or the hard edges would hide is drawn without the cut and then dimmed
    // as a whole, so that it does not stand out among its neighbours. Smoothing 0 has no faint pixels, so there it keeps its full strength.
    private int[] visible(Outline outline, float cut, Geometry.Placement p) {
        byte[] coverage = layer.font.cover(outline, cut, p.width, p.height);
        // Too many sides for a cut, so it keeps its own weight.
        if (coverage == null) {
            Outline uncut = outline.fittedInto(p.width, p.height);
            return PixelMath.argb(layer.font.cover(uncut, 0f, p.width, p.height), alphaByCoverage, rgb);
        }
        if (PixelMath.strongest(coverage) >= weakestVisibleCoverage) return PixelMath.argb(coverage, alphaByCoverage, rgb);
        // The picture has the size of the ink after the cut, so the outline can be larger.
        Outline whole = outline.fittedInto(p.width, p.height);
        if (cut > 0f) coverage = layer.font.cover(whole, 0f, p.width, p.height);
        if (PixelMath.strongest(coverage) == 0) coverage = layer.font.cover(whole.grown(MARGIN_THAT_MEETS_A_SAMPLE), 0f, p.width, p.height);
        return PixelMath.argb(PixelMath.stretched(coverage), faintAlphaByCoverage, rgb);
    }
}
