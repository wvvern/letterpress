package dev.letterpress.core.font;

final class PixelMath {
    private static final float GREEN_LOSS = 0.2f, FAR_CHANNEL_LOSS = 0.45f;

    private PixelMath() {}

    static int smooth(int coverage, int smoothing) {
        if (smoothing == 100) return coverage;
        if (smoothing == 0) return coverage >= 128 ? 255 : 0;
        float steeper = 127.5f + (coverage - 127.5f) * 100f / smoothing;
        return Math.max(0, Math.min(255, Math.round(steeper)));
    }

    static int[] curve(int smoothing) {
        int[] alphaByCoverage = new int[256];
        for (int i = 0; i < alphaByCoverage.length; i++) alphaByCoverage[i] = smooth(i, smoothing);
        return alphaByCoverage;
    }

    static int tint(int rgb, int warmth) {
        float factor = warmth / 100f;
        float r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
        g *= 1f - GREEN_LOSS * Math.abs(factor);
        if (factor > 0) b *= 1f - FAR_CHANNEL_LOSS * factor;
        else r *= 1f + FAR_CHANNEL_LOSS * factor;
        return Math.round(r) << 16 | Math.round(g) << 8 | Math.round(b);
    }

    static int strongest(byte[] coverage) {
        int strongest = 0;
        for (byte alpha : coverage) strongest = Math.max(strongest, alpha & 0xFF);
        return strongest;
    }

    static int leastCoverage(int[] curve, int alpha) {
        int coverage = 0;
        while (curve[coverage] < alpha) coverage++;
        return coverage;
    }

    static int[] scaledTo(int newStrongest, int[] curve) {
        int[] scaled = new int[curve.length];
        for (int i = 0; i < scaled.length; i++) scaled[i] = Math.round(curve[i] * newStrongest / 255f);
        return scaled;
    }

    static byte[] stretched(byte[] coverage) {
        int strongest = Math.max(1, strongest(coverage));
        byte[] out = new byte[coverage.length];
        for (int i = 0; i < out.length; i++) out[i] = (byte) ((coverage[i] & 0xFF) * 255 / strongest);
        return out;
    }

    static int[] argb(byte[] coverage, int[] curve, int rgb) {
        int[] out = new int[coverage.length];
        for (int i = 0; i < out.length; i++) out[i] = curve[coverage[i] & 0xFF] << 24 | rgb;
        return out;
    }
}
