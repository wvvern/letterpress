package dev.letterpress.core.config;

import java.util.Objects;

public final class Tuning {
    public static final float MIN_SIZE = 5f, MAX_SIZE = 16f;
    public static final int MAX_WEIGHT = 100, MAX_SLANT = 20, MIN_WIDTH = 50, MAX_WIDTH = 150;
    public static final int MIN_SPACING = -10, MAX_SPACING = 30, MAX_PIXELATE = 8, MAX_WARMTH = 100;
    public static final float MAX_BASELINE = 4f;
    private static final float SIZE_STEPS_PER_PIXEL = 2f, BASELINE_STEPS_PER_PIXEL = 4f;
    public static final Tuning DEFAULT = new Tuning(9f, 0, 0, 100, 0, 0f, 50, 1, 100, 0xFFFFFF, 0);

    // GUI pixels of the em square.
    public final float size;
    // Percent of the strongest change of the strokes; below 0 thins them.
    public final int weight;
    // Degrees to the right.
    public final int slant;
    // Percent of the width that the font has.
    public final int width;
    // Percent of the em square, added after each glyph.
    public final int spacing;
    // GUI pixels down from the baseline of the game's own font.
    public final float baseline;
    // Percent of one GUI pixel, which is the shadow offset of the game's own font.
    public final int shadow;
    // Device pixels in one font pixel.
    public final int pixelate;
    // Percent: 100 keeps the smooth edges, 0 turns every pixel fully on or off.
    public final int smoothing;
    // 0xRRGGBB.
    public final int color;
    // Above 0 moves the color to orange, below 0 to blue.
    public final int warmth;

    public Tuning(float size, int weight, int slant, int width, int spacing, float baseline, int shadow, int pixelate, int smoothing,
                  int color, int warmth) {
        this.size = Math.round(clamp(size, MIN_SIZE, MAX_SIZE) * SIZE_STEPS_PER_PIXEL) / SIZE_STEPS_PER_PIXEL;
        this.weight = clamp(weight, -MAX_WEIGHT, MAX_WEIGHT);
        this.slant = clamp(slant, -MAX_SLANT, MAX_SLANT);
        this.width = clamp(width, MIN_WIDTH, MAX_WIDTH);
        this.spacing = clamp(spacing, MIN_SPACING, MAX_SPACING);
        this.baseline = Math.round(clamp(baseline, -MAX_BASELINE, MAX_BASELINE) * BASELINE_STEPS_PER_PIXEL) / BASELINE_STEPS_PER_PIXEL;
        this.shadow = clamp(shadow, 0, 100);
        this.pixelate = clamp(pixelate, 1, MAX_PIXELATE);
        this.smoothing = clamp(smoothing, 0, 100);
        this.color = color & 0xFFFFFF;
        this.warmth = clamp(warmth, -MAX_WARMTH, MAX_WARMTH);
    }

    public Tuning withSize(float value) {
        return new Tuning(value, weight, slant, width, spacing, baseline, shadow, pixelate, smoothing, color, warmth);
    }

    public Tuning withWeight(int value) {
        return new Tuning(size, value, slant, width, spacing, baseline, shadow, pixelate, smoothing, color, warmth);
    }

    public Tuning withSlant(int value) {
        return new Tuning(size, weight, value, width, spacing, baseline, shadow, pixelate, smoothing, color, warmth);
    }

    public Tuning withWidth(int value) {
        return new Tuning(size, weight, slant, value, spacing, baseline, shadow, pixelate, smoothing, color, warmth);
    }

    public Tuning withSpacing(int value) {
        return new Tuning(size, weight, slant, width, value, baseline, shadow, pixelate, smoothing, color, warmth);
    }

    public Tuning withBaseline(float value) {
        return new Tuning(size, weight, slant, width, spacing, value, shadow, pixelate, smoothing, color, warmth);
    }

    public Tuning withShadow(int value) {
        return new Tuning(size, weight, slant, width, spacing, baseline, value, pixelate, smoothing, color, warmth);
    }

    public Tuning withPixelate(int value) {
        return new Tuning(size, weight, slant, width, spacing, baseline, shadow, value, smoothing, color, warmth);
    }

    public Tuning withSmoothing(int value) {
        return new Tuning(size, weight, slant, width, spacing, baseline, shadow, pixelate, value, color, warmth);
    }

    public Tuning withColor(int value) {
        return new Tuning(size, weight, slant, width, spacing, baseline, shadow, pixelate, smoothing, value, warmth);
    }

    public Tuning withWarmth(int value) {
        return new Tuning(size, weight, slant, width, spacing, baseline, shadow, pixelate, smoothing, color, value);
    }

    private static float clamp(float value, float min, float max) {
        return Float.isNaN(value) ? min : Math.max(min, Math.min(max, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Tuning)) return false;
        Tuning other = (Tuning) o;
        return size == other.size && weight == other.weight && slant == other.slant && width == other.width && spacing == other.spacing
                && baseline == other.baseline && shadow == other.shadow && pixelate == other.pixelate && smoothing == other.smoothing
                && color == other.color && warmth == other.warmth;
    }

    @Override
    public int hashCode() {
        return Objects.hash(size, weight, slant, width, spacing, baseline, shadow, pixelate, smoothing, color, warmth);
    }
}
