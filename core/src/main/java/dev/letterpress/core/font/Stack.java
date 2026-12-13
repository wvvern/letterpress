package dev.letterpress.core.font;

public interface Stack {
    Stack EMPTY = deviceScale -> null;

    /** {@code deviceScale} is the device pixels of one GUI pixel. The same scale twice in a row gives the same set. */
    GlyphSet at(float deviceScale);
}
