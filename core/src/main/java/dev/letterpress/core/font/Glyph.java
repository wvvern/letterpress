package dev.letterpress.core.font;

/** Lengths are in GUI pixels; the picture and its width and height are in font pixels, {@code scale} of which make one GUI pixel. */
public final class Glyph {
    public interface Painter {
        /** Width x height pixels as 0xAARRGGBB, not premultiplied, row by row from the top. */
        int[] paint();
    }

    public final float advance;
    public final float boldOffset;
    public final float shadowOffset;
    public final float left;
    /** From the y that the game passes to its draw calls, which is 7 above the baseline of its own font. */
    public final float top;
    public final int width, height;
    public final float scale;
    private final Painter painter;

    public Glyph(float advance, float boldOffset, float shadowOffset, float left, float top, int width, int height, float scale, Painter painter) {
        this.advance = advance;
        this.boldOffset = boldOffset;
        this.shadowOffset = shadowOffset;
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.painter = painter;
    }

    public boolean blank() {
        return width <= 0 || height <= 0;
    }

    /** Draws the picture again on every call. */
    public int[] pixels() {
        return blank() ? new int[0] : painter.paint();
    }
}
