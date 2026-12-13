package dev.letterpress.core.ui;

import dev.letterpress.core.config.Tuning;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public final class Sliders {
    private Sliders() {}

    public static String names() {
        return Arrays.stream(Knob.values()).map(Sliders::name).collect(Collectors.joining(" "));
    }

    private static String name(Knob knob) {
        return knob.name().toLowerCase(Locale.ROOT);
    }

    public static Tuning tuned(Tuning tuning, String name, float value) {
        for (Knob knob : Knob.values()) if (name(knob).equals(name)) return tuned(tuning, knob, value);
        throw new IllegalArgumentException("unknown slider: " + name + "; the sliders are: " + names());
    }

    private static Tuning tuned(Tuning tuning, Knob knob, float value) {
        float steps = value * knob.stepsPerUnit;
        if (steps == Math.rint(steps) && steps >= knob.minSteps && steps <= knob.maxSteps) return knob.with(tuning, (int) steps);
        throw new IllegalArgumentException("the slider " + name(knob) + " has " + knob.text(knob.minSteps) + " to " + knob.text(knob.maxSteps)
                + " in steps of 1/" + knob.stepsPerUnit);
    }
}
