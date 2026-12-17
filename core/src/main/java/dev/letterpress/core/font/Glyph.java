package dev.letterpress.core.font;

public final class Glyph {
    public interface Painter {
        int[] paint();
    }

    public final float advance;
    public final float boldOffset;
    public final float shadowOffset;
    public final float left;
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

    public int[] pixels() {
        return blank() ? new int[0] : painter.paint();
    }
}
