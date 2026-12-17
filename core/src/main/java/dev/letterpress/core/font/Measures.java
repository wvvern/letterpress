package dev.letterpress.core.font;

/** In em squares, x to the right and y down from the baseline. */
public final class Measures {
    public final float advance;
    public final float left, top, right, bottom;

    public Measures(float advance, float left, float top, float right, float bottom) {
        this.advance = advance;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    boolean hasOutline() {
        return right > left && bottom > top;
    }
}
