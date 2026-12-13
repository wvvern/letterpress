package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class FontStack implements Stack {
    private final List<LoadedLayer> layers;
    private final boolean keepPackGlyphs;
    private float lastScale;
    private GlyphSet last;

    private FontStack(List<LoadedLayer> layers, boolean keepPackGlyphs) {
        this.layers = Collections.unmodifiableList(new ArrayList<LoadedLayer>(layers));
        this.keepPackGlyphs = keepPackGlyphs;
    }

    static Stack of(List<LoadedLayer> layers, boolean keepPackGlyphs) {
        return layers.isEmpty() ? Stack.EMPTY : new FontStack(layers, keepPackGlyphs);
    }

    @Override
    public synchronized GlyphSet at(float deviceScale) {
        if (last == null || Float.compare(deviceScale, lastScale) != 0) {
            last = new StackGlyphs(layers, keepPackGlyphs, deviceScale);
            lastScale = deviceScale;
        }
        return last;
    }
}
