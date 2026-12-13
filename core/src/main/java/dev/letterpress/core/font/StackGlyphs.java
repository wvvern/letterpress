package dev.letterpress.core.font;

import java.util.Arrays;
import java.util.List;

final class StackGlyphs implements GlyphSet {
    private static final String SAMPLES = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private final LayerGlyphs[] layers;
    private final boolean keepPackGlyphs;
    private final Stack otherScales;
    private volatile int[] samples;

    StackGlyphs(List<LoadedLayer> layers, boolean keepPackGlyphs, float deviceScale) {
        this.layers = new LayerGlyphs[layers.size()];
        for (int i = 0; i < this.layers.length; i++) this.layers[i] = new LayerGlyphs(layers.get(i), deviceScale);
        this.keepPackGlyphs = keepPackGlyphs;
        this.otherScales = FontStack.of(layers, keepPackGlyphs);
    }

    @Override
    public Glyph glyph(int codePoint, int style) {
        if (!isText(codePoint) || keepPackGlyphs && isPrivateUse(codePoint)) return null;
        for (LayerGlyphs layer : layers) {
            Glyph glyph = layer.draws(codePoint) ? layer.glyph(codePoint, style) : null;
            if (glyph != null) return glyph;
        }
        return null;
    }

    private static boolean isText(int codePoint) {
        return codePoint >= ' ' && codePoint <= Character.MAX_CODE_POINT && !Character.isISOControl(codePoint);
    }

    private static boolean isPrivateUse(int codePoint) {
        return codePoint >= 0xE000 && codePoint <= 0xF8FF || codePoint >= 0xF0000;
    }

    @Override
    public int[] sampleCodePoints() {
        int[] found = samples;
        if (found == null) {
            found = new int[SAMPLES.length()];
            int count = 0;
            for (int i = 0; i < SAMPLES.length(); i++) {
                Glyph glyph = glyph(SAMPLES.charAt(i), REGULAR);
                if (glyph != null && !glyph.blank()) found[count++] = SAMPLES.charAt(i);
            }
            samples = found = Arrays.copyOf(found, count);
        }
        return found.clone();
    }

    @Override
    public GlyphSet at(float deviceScale) {
        return otherScales.at(deviceScale);
    }
}
