package dev.letterpress.core.ui;

import dev.letterpress.core.config.Tuning;

import java.util.Locale;

enum Knob {
    SIZE(Group.SHAPE, "Size", "Sets how large the letters are.",
            Tuning.MIN_SIZE, Tuning.MAX_SIZE, Tuning.MIN_SIZE, 2, "", false, t -> t.size, Tuning::withSize),
    WEIGHT(Group.SHAPE, "Weight", "Makes the strokes of the letters bolder, or thinner below 0.",
            -Tuning.MAX_WEIGHT, Tuning.MAX_WEIGHT, 0, 1, "", true, t -> t.weight, (t, v) -> t.withWeight(Math.round(v))),
    SLANT(Group.SHAPE, "Slant", "Leans the letters to the right, or to the left below 0.",
            -Tuning.MAX_SLANT, Tuning.MAX_SLANT, 0, 1, "\u00b0", true, t -> t.slant, (t, v) -> t.withSlant(Math.round(v))),
    WIDTH(Group.SHAPE, "Width", "Makes the letters wider, or narrower below 100%.",
            Tuning.MIN_WIDTH, Tuning.MAX_WIDTH, 100, 1, "%", false, t -> t.width, (t, v) -> t.withWidth(Math.round(v))),
    SPACING(Group.SPACING, "Spacing", "Adds space between the letters, or takes some away below 0.",
            Tuning.MIN_SPACING, Tuning.MAX_SPACING, 0, 1, "", true, t -> t.spacing, (t, v) -> t.withSpacing(Math.round(v))),
    BASELINE(Group.SPACING, "Baseline", "Moves the text down in its line, or up below 0.",
            -Tuning.MAX_BASELINE, Tuning.MAX_BASELINE, 0, 4, "", true, t -> t.baseline, Tuning::withBaseline),
    SHADOW(Group.RENDERING, "Shadow", "Moves the shadow away from the text, and hides it at 0.",
            0, 100, 0, 1, "%", false, t -> t.shadow, (t, v) -> t.withShadow(Math.round(v))),
    PIXELATE(Group.RENDERING, "Pixelate", "Makes the pixels of the letters larger, and is sharpest at 1.",
            1, Tuning.MAX_PIXELATE, 1, 1, "\u00d7", false, t -> t.pixelate, (t, v) -> t.withPixelate(Math.round(v))),
    SMOOTHING(Group.RENDERING, "Smoothing", "Softens the edges of the letters, and gives hard pixels at 0.",
            0, 100, 0, 1, "%", false, t -> t.smoothing, (t, v) -> t.withSmoothing(Math.round(v))),
    WARMTH(Group.COLOR, "Warmth", "Shifts the color toward orange, or toward blue below 0.",
            -Tuning.MAX_WARMTH, Tuning.MAX_WARMTH, 0, 1, "", true, t -> t.warmth, (t, v) -> t.withWarmth(Math.round(v)));

    enum Group { SHAPE, SPACING, RENDERING, COLOR }

    interface Read {
        float of(Tuning t);
    }

    interface Write {
        Tuning to(Tuning t, float value);
    }

    final Group group;
    final String label, tip;
    final int minSteps, maxSteps, originSteps, stepsPerUnit;
    private final String unit;
    private final boolean plusSign;
    private final Read read;
    private final Write write;

    Knob(Group group, String label, String tip, float min, float max, float origin, int stepsPerUnit, String unit, boolean plusSign,
         Read read, Write write) {
        this.group = group;
        this.label = label;
        this.tip = tip;
        this.minSteps = Math.round(min * stepsPerUnit);
        this.maxSteps = Math.round(max * stepsPerUnit);
        this.originSteps = Math.round(origin * stepsPerUnit);
        this.stepsPerUnit = stepsPerUnit;
        this.unit = unit;
        this.plusSign = plusSign;
        this.read = read;
        this.write = write;
    }

    String id() { return "knob." + name().toLowerCase(Locale.ROOT); }

    int steps(Tuning t) {
        return Math.round(read.of(t) * stepsPerUnit);
    }

    Tuning with(Tuning t, int steps) {
        return write.to(t, steps / (float) stepsPerUnit);
    }

    String text(int steps) {
        int whole = Math.abs(steps) / stepsPerUnit, hundredths = Math.abs(steps) % stepsPerUnit * 100 / stepsPerUnit;
        String fraction = hundredths == 0 ? "" : "." + (hundredths % 10 == 0 ? hundredths / 10 : hundredths);
        String sign = steps < 0 ? "-" : plusSign && steps > 0 ? "+" : "";
        return sign + whole + fraction + unit;
    }
}
