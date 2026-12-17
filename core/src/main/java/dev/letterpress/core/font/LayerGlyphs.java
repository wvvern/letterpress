package dev.letterpress.core.font;

import dev.letterpress.core.config.Tuning;

final class LayerGlyphs {
    private static final int WEAKEST_VISIBLE_ALPHA = 64;
    // Java rasterizes with 8 vertical subpixel rows; thinner strokes can fall between samples.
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

    private Geometry.Role role(int codePoint) {
        int type = Character.getType(codePoint);
        boolean mark = type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK;
        return mark ? Geometry.roleOfMark(layer.font.measure(codePoint, GlyphSet.REGULAR)) : Geometry.Role.LETTER;
    }

    private Glyph glyph(int codePoint, int style, Geometry geometry, Geometry.Placement placement) {
        float scale = geometry.scale, advance = placement.advance / scale;
        float boldOffset = placement.advance == 0 ? 0f : geometry.boldOffset;
        if (placement.width == 0) return new Glyph(advance, boldOffset, geometry.shadowOffset, 0f, 0f, 0, 0, scale, null);
        return new Glyph(advance, boldOffset, geometry.shadowOffset, placement.left / scale, (geometry.baselineRow + placement.top) / scale,
                placement.width, placement.height, scale, () -> paint(codePoint, style, geometry, placement));
    }

    private int[] paint(int codePoint, int style, Geometry geometry, Geometry.Placement placement) {
        try {
            Outline outline = layer.font.outline(codePoint, style);
            if (outline != null) return visible(geometry.inPicture(outline, placement), geometry.cut(), placement);
        } catch (Throwable e) {
            layer.font.warnOnce(e);
        }
        return new int[placement.width * placement.height];
    }

    // Never hide a character completely: if cut or hard edges erase it, fall back to an uncut, dimmed render.
    private int[] visible(Outline outline, float cut, Geometry.Placement placement) {
        int width = placement.width, height = placement.height;
        byte[] coverage = layer.font.cover(outline, cut, width, height);
        if (coverage == null) coverage = layer.font.cover(outline.fittedInto(width, height), 0f, width, height);
        if (PixelMath.strongest(coverage) >= weakestVisibleCoverage) return PixelMath.argb(coverage, alphaByCoverage, rgb);
        Outline whole = outline.fittedInto(width, height);
        if (cut > 0f) coverage = layer.font.cover(whole, 0f, width, height);
        if (PixelMath.strongest(coverage) == 0) coverage = layer.font.cover(whole.grown(MARGIN_THAT_MEETS_A_SAMPLE), 0f, width, height);
        return PixelMath.argb(PixelMath.stretched(coverage), faintAlphaByCoverage, rgb);
    }
}
