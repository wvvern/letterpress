package dev.letterpress.core.font;

public interface Face {
    boolean has(int codePoint);

    Measures measure(int codePoint, int style);

    /** Curves as short lines, in em squares with y down from the baseline; null for a character without a shape. */
    Outline outline(int codePoint, int style);

    /** A text of one direction, its letters joined and placed as the font says; null without a shape. The style is the regular one. */
    Outline line(String text);

    /**
     * The outline is in pixels of the picture; {@code cut} pixels inside its edge stay empty.
     * The result is 0 to 255 for each pixel, rows from the top, or null when the outline has too many sides for a cut.
     */
    byte[] cover(Outline outline, float cut, int width, int height);
}
