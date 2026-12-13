package dev.letterpress.core.font;

/** Takes a point of an outline, in em squares with y down from the baseline, to pixels from the top left corner of a picture. */
public final class Projection {
    private final float xScale, xOrigin, leanPerPixelOfRise, baselineRow;
    private final Rows rows;

    Projection(float xScale, float xOrigin, float leanPerPixelOfRise, float baselineRow, Rows rows) {
        this.xScale = xScale;
        this.xOrigin = xOrigin;
        this.leanPerPixelOfRise = leanPerPixelOfRise;
        this.baselineRow = baselineRow;
        this.rows = rows;
    }

    static Projection plain(float pixelsPerEm, float xOrigin, float baselineRow) {
        return new Projection(pixelsPerEm, xOrigin, 0f, baselineRow, Rows.plain(pixelsPerEm));
    }

    public float x(float emX, float emY) {
        return xOrigin + xScale * emX + leanPerPixelOfRise * rows.rise(-emY);
    }

    public float y(float emY) {
        return baselineRow - rows.rise(-emY);
    }
}
