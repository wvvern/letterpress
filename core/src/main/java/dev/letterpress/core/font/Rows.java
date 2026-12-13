package dev.letterpress.core.font;

import java.util.Arrays;

final class Rows {
    private final float[] heights, rises;
    private final float pixelsPerEm;

    private Rows(float[] heights, float[] rises, float pixelsPerEm) {
        this.heights = heights;
        this.rises = rises;
        this.pixelsPerEm = pixelsPerEm;
    }

    static Rows plain(float pixelsPerEm) {
        return new Rows(new float[] {0f}, new float[] {0f}, pixelsPerEm);
    }

    /**
     * Takes the baseline, the depth of the descenders and the heights of the flat tops, lowest first, to whole pixel rows.
     * The ink ends {@code margin} outside the outline, so the outline ends that far inside the row of each line.
     */
    static Rows fitted(float pixelsPerEm, float margin, float depthOfDescenders, float... heightsOfFlatTops) {
        float[] heights = new float[heightsOfFlatTops.length + 2], rises = new float[heights.length];
        int count = 0;
        int rowsOfDepth = Math.round(depthOfDescenders * pixelsPerEm);
        if (rowsOfDepth >= 1) {
            heights[count] = -depthOfDescenders;
            rises[count++] = margin - rowsOfDepth;
        }
        rises[count++] = margin;
        int rowBelow = 1;
        for (float height : heightsOfFlatTops) {
            int row = Math.max(rowBelow, Math.round(height * pixelsPerEm));
            if (!(height > heights[count - 1]) || row - margin < rises[count - 1]) continue;
            heights[count] = height;
            rises[count++] = row - margin;
            rowBelow = row;
        }
        return new Rows(Arrays.copyOf(heights, count), Arrays.copyOf(rises, count), pixelsPerEm);
    }

    float rise(float height) {
        int last = heights.length - 1;
        if (height <= heights[0]) return rises[0] + (height - heights[0]) * pixelsPerEm;
        if (height >= heights[last]) return rises[last] + (height - heights[last]) * pixelsPerEm;
        int above = 1;
        while (heights[above] < height) above++;
        float share = (height - heights[above - 1]) / (heights[above] - heights[above - 1]);
        return rises[above - 1] + share * (rises[above] - rises[above - 1]);
    }
}
