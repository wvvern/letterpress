package dev.letterpress.core.font;

import dev.letterpress.core.config.Layer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class FontStack implements Stack {
    private final List<LoadedLayer> layers;
    private final boolean keepPackGlyphs;
    private float lastScale;
    private GlyphSet last;
    private Layer lastFirst;
    private Stack startingWithIt;

    private FontStack(List<LoadedLayer> layers, boolean keepPackGlyphs) {
        this.layers = Collections.unmodifiableList(new ArrayList<LoadedLayer>(layers));
        this.keepPackGlyphs = keepPackGlyphs;
    }

    static Stack of(List<LoadedLayer> layers, boolean keepPackGlyphs) {
        return layers.isEmpty() ? Stack.EMPTY : new FontStack(layers, keepPackGlyphs);
    }

    @Override
    public String sample() {
        String text = layers.get(0).font.sample();
        return text == null || keepPackGlyphs && text.codePoints().anyMatch(StackGlyphs::isPrivateUse) ? null : text;
    }

    @Override
    public synchronized GlyphSet at(float deviceScale) {
        if (last == null || Float.compare(deviceScale, lastScale) != 0) {
            last = new StackGlyphs(layers, keepPackGlyphs, deviceScale);
            lastScale = deviceScale;
        }
        return last;
    }

    @Override
    public synchronized Stack startingWith(Layer layer) {
        if (layer.equals(lastFirst)) return startingWithIt;
        for (LoadedLayer loaded : layers) {
            if (!loaded.layer.equals(layer)) continue;
            List<LoadedLayer> order = new ArrayList<LoadedLayer>(layers);
            order.remove(loaded);
            order.add(0, loaded);
            lastFirst = layer;
            // Also a new stack when the layer is the first already: another scale here must not change the last set of the game's text.
            startingWithIt = of(order, keepPackGlyphs);
            return startingWithIt;
        }
        return null;
    }
}
