package dev.letterpress.core.font;

import dev.letterpress.core.config.Layer;

public interface Stack {
    Stack EMPTY = new Stack() {
        @Override public GlyphSet at(float deviceScale) { return null; }

        @Override public Stack startingWith(Layer layer) { return null; }

        @Override public String sample() { return null; }
    };

    /** {@code deviceScale} is the device pixels of one GUI pixel. The same scale twice in a row gives the same set. */
    GlyphSet at(float deviceScale);

    /** The same fonts with this layer before the others, or null when it is not among them. The same layer twice in a row gives the same stack. */
    Stack startingWith(Layer layer);

    /** A text in a language that the first font writes, or null when that is English. */
    String sample();
}
