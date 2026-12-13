package dev.letterpress.core.ui;

import dev.letterpress.core.config.Tuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KnobTest {
    @Test
    void theSlidersCoverTheRangesOfTheTuning() {
        Tuning low = Tuning.DEFAULT, high = Tuning.DEFAULT;
        for (Knob k : Knob.values()) {
            low = k.with(low, k.minSteps);
            high = k.with(high, k.maxSteps);
        }
        assertEquals(new Tuning(Tuning.MIN_SIZE, -Tuning.MAX_WEIGHT, -Tuning.MAX_SLANT, Tuning.MIN_WIDTH, Tuning.MIN_SPACING, -Tuning.MAX_BASELINE,
                0, 1, 0, Tuning.DEFAULT.color, -Tuning.MAX_WARMTH), low);
        assertEquals(new Tuning(Tuning.MAX_SIZE, Tuning.MAX_WEIGHT, Tuning.MAX_SLANT, Tuning.MAX_WIDTH, Tuning.MAX_SPACING, Tuning.MAX_BASELINE,
                100, Tuning.MAX_PIXELATE, 100, Tuning.DEFAULT.color, Tuning.MAX_WARMTH), high);
        for (Knob k : Knob.values()) {
            assertEquals(k.minSteps, k.steps(k.with(Tuning.DEFAULT, k.minSteps - 1)), k + " ends at its first step");
            assertEquals(k.maxSteps, k.steps(k.with(Tuning.DEFAULT, k.maxSteps + 1)), k + " ends at its last step");
        }
    }

    @Test
    void everyStepIsAValueOfTheTuning() {
        for (Knob k : Knob.values()) {
            for (int steps = k.minSteps; steps <= k.maxSteps; steps++) {
                assertEquals(steps, k.steps(k.with(Tuning.DEFAULT, steps)), k + " at " + steps);
            }
        }
        assertEquals(9.5f, Knob.SIZE.with(Tuning.DEFAULT, 19).size);
        assertEquals(-3.75f, Knob.BASELINE.with(Tuning.DEFAULT, -15).baseline);
        assertEquals(23, Knob.SIZE.maxSteps - Knob.SIZE.minSteps + 1, "5 to 16 in halves");
        assertEquals(33, Knob.BASELINE.maxSteps - Knob.BASELINE.minSteps + 1, "-4 to 4 in quarters");
    }

    @Test
    void theValueTextShowsHalvesQuartersSignsAndUnits() {
        assertEquals("9", Knob.SIZE.text(18));
        assertEquals("9.5", Knob.SIZE.text(19));
        assertEquals("0", Knob.BASELINE.text(0));
        assertEquals("+0.25", Knob.BASELINE.text(1));
        assertEquals("+0.5", Knob.BASELINE.text(2));
        assertEquals("-3.75", Knob.BASELINE.text(-15));
        assertEquals("-4", Knob.BASELINE.text(-16));
        assertEquals("+100", Knob.WEIGHT.text(100));
        assertEquals("-20\u00b0", Knob.SLANT.text(-20));
        assertEquals("100%", Knob.WIDTH.text(100));
        assertEquals("-10", Knob.SPACING.text(-10));
        assertEquals("50%", Knob.SHADOW.text(50));
        assertEquals("8\u00d7", Knob.PIXELATE.text(8));
        assertEquals("-100", Knob.WARMTH.text(-100));
    }

    @Test
    void eachTooltipIsOneSentence() {
        for (Knob k : Knob.values()) {
            assertTrue(k.tip.endsWith("."), k.tip);
            assertFalse(k.tip.substring(0, k.tip.length() - 1).contains(". "), k.tip);
        }
    }
}
