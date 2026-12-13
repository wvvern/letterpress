package dev.letterpress.core.font.awt;

import dev.letterpress.core.font.Face;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.core.font.Measures;
import dev.letterpress.core.font.OuterEdges;
import dev.letterpress.core.font.Outline;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.TextAttribute;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.Collections;

final class AwtFace implements Face {
    // AWT gives advances and outlines in 1/64 of a pixel, so they are taken at a large size and scaled down.
    private static final float REFERENCE_SIZE = 256f;
    private static final float LARGEST_SANE_MEASURE = 64f;
    private static final float FLATNESS = 0.2f;
    // Antialiasing with fractional metrics is the one combination with which the JDK, from Java 16 on at least,
    // loads a glyph for its advance without running the hinting programs of the font. Java 8 runs them anyway.
    private static final FontRenderContext CONTEXT = new FontRenderContext(null, true, true);
    private static final Color COVERED = Color.WHITE, UNCOVERED = Color.BLACK;

    private final Font[] byStyle = new Font[GlyphSet.STYLES];

    AwtFace(Font[] byStyle) {
        for (int style = 0; style < GlyphSet.STYLES; style++) this.byStyle[style] = byStyle[style].deriveFont(REFERENCE_SIZE);
    }

    @Override
    public boolean has(int codePoint) {
        return byStyle[0].canDisplay(codePoint);
    }

    @Override
    public Measures measure(int codePoint, int style) {
        GlyphVector glyph = glyph(codePoint, style);
        if (glyph == null) return null;
        float advance = em(glyph.getGlyphPosition(glyph.getNumGlyphs()).getX());
        Rectangle2D bounds = glyph.getVisualBounds();
        float left = em(bounds.getMinX()), top = em(bounds.getMinY()), right = em(bounds.getMaxX()), bottom = em(bounds.getMaxY());
        for (float measure : new float[] {advance, left, top, right, bottom}) if (!(Math.abs(measure) <= LARGEST_SANE_MEASURE)) return null;
        return new Measures(Math.max(0f, advance), left, top, right, bottom);
    }

    private static float em(double atReferenceSize) {
        return (float) (atReferenceSize / REFERENCE_SIZE);
    }

    private GlyphVector glyph(int codePoint, int style) {
        Font styled = byStyle[style];
        Font font = styled.canDisplay(codePoint) ? styled : byStyle[0].canDisplay(codePoint) ? byStyle[0] : null;
        return font == null ? null : font.createGlyphVector(CONTEXT, Character.toChars(codePoint));
    }

    @Override
    public Outline outline(int codePoint, int style) {
        GlyphVector glyph = glyph(codePoint, style);
        return glyph == null ? null : outline(glyph);
    }

    @Override
    public Outline line(String text) {
        byte direction = Character.getDirectionality(text.codePointAt(0));
        boolean leftwards = direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT || direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC;
        Font font = byStyle[0].deriveFont(Collections.singletonMap(TextAttribute.KERNING, TextAttribute.KERNING_ON));
        return outline(font.layoutGlyphVector(CONTEXT, text.toCharArray(), 0, text.length(),
            leftwards ? Font.LAYOUT_RIGHT_TO_LEFT : Font.LAYOUT_LEFT_TO_RIGHT));
    }

    private static Outline outline(GlyphVector glyph) {
        Outline.Builder polygons = new Outline.Builder();
        float[] point = new float[6];
        for (PathIterator path = glyph.getOutline().getPathIterator(null, FLATNESS); !path.isDone(); path.next()) {
            int segment = path.currentSegment(point);
            if (segment != PathIterator.SEG_LINETO) polygons.close();
            if (segment != PathIterator.SEG_CLOSE) polygons.add(point[0] / REFERENCE_SIZE, point[1] / REFERENCE_SIZE);
        }
        return polygons.build();
    }

    @Override
    public byte[] cover(Outline outline, float cut, int width, int height) {
        float[] edges = cut > 0f ? OuterEdges.of(outline) : null;
        if (cut > 0f && edges == null) return null;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Path2D.Float path = new Path2D.Float(Path2D.WIND_NON_ZERO, outline.x.length + 2 * outline.ends.length);
        for (int polygon = 0, first = 0; polygon < outline.ends.length; first = outline.ends[polygon++]) {
            path.moveTo(outline.x[first], outline.y[first]);
            for (int i = first + 1; i < outline.ends[polygon]; i++) path.lineTo(outline.x[i], outline.y[i]);
            path.closePath();
        }
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(COVERED);
            g.fill(path);
            if (cut > 0f) {
                g.setColor(UNCOVERED);
                g.setStroke(new BasicStroke(2f * cut, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D.Float sides = new Path2D.Float(Path2D.WIND_NON_ZERO, edges.length / 2);
                for (int i = 0; i < edges.length; i += 4) {
                    sides.moveTo(edges[i], edges[i + 1]);
                    sides.lineTo(edges[i + 2], edges[i + 3]);
                }
                g.draw(sides);
            }
        } finally {
            g.dispose();
        }
        return ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
    }
}
