package dev.letterpress.core.dev;

import java.util.Locale;

final class FrameChange {
    static final int NOISE_STEPS = 48;
    static final double CHANGED_SHARE = 0.005;

    private FrameChange() {}

    static double share(int[] before, int[] after) {
        int changed = 0;
        for (int i = 0; i < before.length; i++) {
            if (channelSteps(before[i], after[i]) > NOISE_STEPS) changed++;
        }
        return changed / (double) before.length;
    }

    private static int channelSteps(int argb, int otherArgb) {
        int largest = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            largest = Math.max(largest, Math.abs((argb >> shift & 0xFF) - (otherArgb >> shift & 0xFF)));
        }
        return largest;
    }

    static String line(String verb, String name, double share, boolean wantChange) {
        boolean changed = share > CHANGED_SHARE;
        String result = String.format(Locale.ROOT, "%s %s: %.2f%% of the pixels changed (limit %.2f%%)", verb, name, share * 100,
                CHANGED_SHARE * 100);
        if (changed == wantChange) return result;
        return HarnessLog.FAIL_PREFIX + result + (wantChange ? ": the frame did not change" : ": the frame changed");
    }
}
