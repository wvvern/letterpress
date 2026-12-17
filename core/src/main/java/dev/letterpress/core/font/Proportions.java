package dev.letterpress.core.font;

import java.util.Arrays;

final class Proportions {
    static final Proportions TYPICAL = new Proportions(0f, 0f, 0f, 0f, 0.07f, 0.085f);
    private static final String FLAT_CAPITALS = "HIEZ", FLAT_SMALL_LETTERS = "xzv", TALL_SMALL_LETTERS = "ldbhk", DEEP_SMALL_LETTERS = "pq";
    private static final float LEAST_CAP_HEIGHT = 0.2f, MOST_CAP_HEIGHT = 1.5f, LEAST_X_HEIGHT_OF_CAP = 0.4f, MOST_X_HEIGHT_OF_CAP = 0.9f;
    private static final float LEAST_ASCENDER_OF_CAP = 0.9f, MOST_ASCENDER_OF_CAP = 1.4f, MOST_DESCENDER_OF_CAP = 0.7f;
    private static final int REFERENCE_EM = 128, MARGIN = 1, MOST_SIDE = 2 * REFERENCE_EM + 2 * MARGIN;
    private static final float HAIR_SHARE_OF_INK = 0.1f, STEM_SHARE_OF_INK = 0.5f;
    private static final int COVERED = 128;

    private final float capHeight, xHeight, ascender, descender;
    final float hair, stem;

    Proportions(float capHeight, float xHeight, float ascender, float descender, float hair, float stem) {
        this.capHeight = capHeight;
        this.xHeight = xHeight;
        this.ascender = ascender;
        this.descender = descender;
        this.hair = hair;
        this.stem = stem;
    }

    static Proportions of(OpenFont font, int style, int[] strokeSamples) {
        float cap = -topOfFirst(font, style, FLAT_CAPITALS), x = -topOfFirst(font, style, FLAT_SMALL_LETTERS);
        float ascender = -topOfFirst(font, style, TALL_SMALL_LETTERS), descender = bottomOfFirst(font, style, DEEP_SMALL_LETTERS);
        if (!(cap >= LEAST_CAP_HEIGHT && cap <= MOST_CAP_HEIGHT)) cap = 0f;
        if (!(x >= LEAST_X_HEIGHT_OF_CAP * cap && x <= MOST_X_HEIGHT_OF_CAP * cap)) x = 0f;
        if (!(ascender >= LEAST_ASCENDER_OF_CAP * cap && ascender <= MOST_ASCENDER_OF_CAP * cap)) ascender = 0f;
        if (!(descender > 0f && descender <= MOST_DESCENDER_OF_CAP * cap)) descender = 0f;
        int[] inkByThickness = new int[MOST_SIDE + 1];
        for (int codePoint : strokeSamples) countInk(font, codePoint, style, inkByThickness);
        float hair = thicknessBelow(inkByThickness, HAIR_SHARE_OF_INK), stem = thicknessBelow(inkByThickness, STEM_SHARE_OF_INK);
        if (hair <= 0f) return new Proportions(cap, x, ascender, descender, TYPICAL.hair, TYPICAL.stem);
        return new Proportions(cap, x, ascender, descender, hair, stem);
    }

    private static float topOfFirst(OpenFont font, int style, String letters) {
        Measures measures = first(font, style, letters);
        return measures == null ? 0f : measures.top;
    }

    private static float bottomOfFirst(OpenFont font, int style, String letters) {
        Measures measures = first(font, style, letters);
        return measures == null ? 0f : measures.bottom;
    }

    private static Measures first(OpenFont font, int style, String letters) {
        for (int i = 0; i < letters.length(); i++) {
            Measures measures = font.has(letters.charAt(i)) ? font.measure(letters.charAt(i), style) : null;
            if (measures != null && measures.hasOutline()) return measures;
        }
        return null;
    }

    private static void countInk(OpenFont font, int codePoint, int style, int[] inkByThickness) {
        Measures measures = font.measure(codePoint, style);
        if (measures == null || !measures.hasOutline()) return;
        int width = (int) Math.ceil((measures.right - measures.left) * REFERENCE_EM) + 2 * MARGIN;
        int height = (int) Math.ceil((measures.bottom - measures.top) * REFERENCE_EM) + 2 * MARGIN;
        if (width > MOST_SIDE || height > MOST_SIDE) return;
        Outline outline = font.outline(codePoint, style);
        if (outline == null) return;
        Projection projection = Projection.plain(REFERENCE_EM, MARGIN - measures.left * REFERENCE_EM, MARGIN - measures.top * REFERENCE_EM);
        byte[] coverage = font.cover(outline.projected(projection), 0f, width, height);
        int[] across = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0, start = 0; x <= width; x++) {
                if (x < width && (coverage[y * width + x] & 0xFF) >= COVERED) continue;
                for (int i = start; i < x; i++) across[y * width + i] = x - start;
                start = x + 1;
            }
        }
        for (int x = 0; x < width; x++) {
            for (int y = 0, start = 0; y <= height; y++) {
                if (y < height && (coverage[y * width + x] & 0xFF) >= COVERED) continue;
                for (int i = start; i < y; i++) inkByThickness[Math.min(y - start, across[i * width + x])]++;
                start = y + 1;
            }
        }
    }

    private static float thicknessBelow(int[] inkByThickness, float shareOfInk) {
        long all = 0;
        for (int ink : inkByThickness) all += ink;
        long below = 0;
        for (int thickness = 1; thickness < inkByThickness.length; thickness++) {
            below += inkByThickness[thickness];
            if (below > all * shareOfInk) return thickness / (float) REFERENCE_EM;
        }
        return 0f;
    }

    boolean knowsCapHeight() {
        return capHeight > 0f;
    }

    float capHeight() {
        return capHeight;
    }

    float depthOfDescenders() {
        return descender;
    }

    float[] heightsOfFlatTops() {
        float[] heights = {xHeight, Math.min(capHeight, ascender), Math.max(capHeight, ascender)};
        int count = 0;
        for (float height : heights) if (height > 0f) heights[count++] = height;
        return Arrays.copyOf(heights, count);
    }
}
