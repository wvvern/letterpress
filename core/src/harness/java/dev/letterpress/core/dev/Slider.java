package dev.letterpress.core.dev;

import dev.letterpress.core.config.Tuning;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/** The numbers of a layer that the command "tune" sets. */
enum Slider {
    SIZE(Tuning.MIN_SIZE, Tuning.MAX_SIZE, 0.5f, Tuning::withSize),
    WEIGHT(-Tuning.MAX_WEIGHT, Tuning.MAX_WEIGHT, 1, (t, v) -> t.withWeight(Math.round(v))),
    SLANT(-Tuning.MAX_SLANT, Tuning.MAX_SLANT, 1, (t, v) -> t.withSlant(Math.round(v))),
    WIDTH(Tuning.MIN_WIDTH, Tuning.MAX_WIDTH, 1, (t, v) -> t.withWidth(Math.round(v))),
    SPACING(Tuning.MIN_SPACING, Tuning.MAX_SPACING, 1, (t, v) -> t.withSpacing(Math.round(v))),
    BASELINE(-Tuning.MAX_BASELINE, Tuning.MAX_BASELINE, 0.25f, Tuning::withBaseline),
    SHADOW(0, 100, 1, (t, v) -> t.withShadow(Math.round(v))),
    PIXELATE(1, Tuning.MAX_PIXELATE, 1, (t, v) -> t.withPixelate(Math.round(v))),
    SMOOTHING(0, 100, 1, (t, v) -> t.withSmoothing(Math.round(v))),
    WARMTH(-Tuning.MAX_WARMTH, Tuning.MAX_WARMTH, 1, (t, v) -> t.withWarmth(Math.round(v)));

    private final float min, max, step;
    private final BiFunction<Tuning, Float, Tuning> write;

    Slider(float min, float max, float step, BiFunction<Tuning, Float, Tuning> write) {
        this.min = min;
        this.max = max;
        this.step = step;
        this.write = write;
    }

    static String names() {
        return Arrays.stream(values()).map(Slider::id).collect(Collectors.joining(" "));
    }

    static Slider named(String name) {
        for (Slider slider : values()) if (slider.id().equals(name)) return slider;
        throw new IllegalArgumentException("unknown slider: " + name + "; the sliders are: " + StackEdit.SLIDERS);
    }

    private String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    Tuning set(Tuning tuning, float value) {
        boolean onAStep = value / step == Math.rint(value / step);
        if (onAStep && value >= min && value <= max) return write.apply(tuning, value);
        throw new IllegalArgumentException("the slider " + id() + " has " + text(min) + " to " + text(max) + " in steps of " + text(step));
    }

    private static String text(float number) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(number);
    }
}
