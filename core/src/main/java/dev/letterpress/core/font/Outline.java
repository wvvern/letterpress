package dev.letterpress.core.font;

import java.util.Arrays;

/** Closed polygons; {@code ends[i]} is the index after the last point of polygon {@code i}. Where polygons overlap, their ink adds up. */
public final class Outline {
    private static final float SAME_DIRECTION = 0.999f;

    public final float[] x, y;
    public final int[] ends;

    public Outline(float[] x, float[] y, int[] ends) {
        this.x = x;
        this.y = y;
        this.ends = ends;
    }

    public static final class Builder {
        private float[] x = new float[64], y = new float[64];
        private int[] ends = new int[4];
        private int points, polygons, first;

        public void add(float pointX, float pointY) {
            if (points > first && x[points - 1] == pointX && y[points - 1] == pointY) return;
            if (points == x.length) {
                x = Arrays.copyOf(x, 2 * points);
                y = Arrays.copyOf(y, 2 * points);
            }
            x[points] = pointX;
            y[points++] = pointY;
        }

        public void close() {
            while (points - first > 1 && x[points - 1] == x[first] && y[points - 1] == y[first]) points--;
            if (points - first < 3) {
                points = first;
                return;
            }
            if (polygons == ends.length) ends = Arrays.copyOf(ends, 2 * polygons);
            ends[polygons++] = first = points;
        }

        /** Null without a polygon. */
        public Outline build() {
            close();
            return polygons == 0 ? null : new Outline(Arrays.copyOf(x, points), Arrays.copyOf(y, points), Arrays.copyOf(ends, polygons));
        }
    }

    /** From the start of the text, or from ink before it, to the last ink. */
    float width() {
        float most = 0f;
        for (float place : x) most = Math.max(most, place);
        return most - left();
    }

    private float left() {
        float least = 0f;
        for (float place : x) least = Math.min(least, place);
        return least;
    }

    /** How far the ink goes up or down from this height. */
    float reachFrom(float middle) {
        float farthest = 0f;
        for (float place : y) farthest = Math.max(farthest, Math.abs(place - middle));
        return farthest;
    }

    /** From em squares to pixels, with nothing left of the left edge. */
    Outline placed(float em, int baseline) {
        float left = left();
        float[] px = new float[x.length], py = new float[y.length];
        for (int i = 0; i < x.length; i++) {
            px[i] = (x[i] - left) * em;
            py[i] = baseline + y[i] * em;
        }
        return new Outline(px, py, ends);
    }

    Outline projected(Projection projection) {
        float[] px = new float[x.length], py = new float[y.length];
        for (int i = 0; i < x.length; i++) {
            px[i] = projection.x(x[i], y[i]);
            py[i] = projection.y(y[i]);
        }
        return new Outline(px, py, ends);
    }

    Outline fittedInto(float width, float height) {
        return new Outline(fittedInto(x, width), fittedInto(y, height), ends);
    }

    private static float[] fittedInto(float[] places, float room) {
        float least = Float.POSITIVE_INFINITY, most = Float.NEGATIVE_INFINITY;
        for (float place : places) {
            least = Math.min(least, place);
            most = Math.max(most, place);
        }
        float scale = most - least > room ? room / (most - least) : 1f;
        float start = Math.max(0f, Math.min(least, room - (most - least) * scale));
        float[] fitted = new float[places.length];
        for (int i = 0; i < fitted.length; i++) fitted[i] = start + (places[i] - least) * scale;
        return fitted;
    }

    // Positive when the ink is on the right of the way along a polygon, in a picture with y down.
    float turn() {
        double twiceTheArea = 0;
        for (int polygon = 0, first = 0; polygon < ends.length; first = ends[polygon++]) {
            for (int i = first, before = ends[polygon] - 1; i < ends[polygon]; before = i++) {
                twiceTheArea += (double) x[before] * y[i] - (double) x[i] * y[before];
            }
        }
        return twiceTheArea < 0 ? -1f : 1f;
    }

    /** Adds, outside each side, a strip that is {@code margin} wide, and a corner piece at each point where the sides turn. */
    Outline grown(float margin) {
        Outline distinct = withoutRepeatedPoints();
        return distinct == null ? this : distinct.withStrips(margin);
    }

    // Points that are apart in the font can fall together on the pixel grid, and a side without a length has no outside.
    private Outline withoutRepeatedPoints() {
        Builder distinct = new Builder();
        for (int polygon = 0, i = 0; polygon < ends.length; polygon++) {
            for (; i < ends[polygon]; i++) distinct.add(x[i], y[i]);
            distinct.close();
        }
        return distinct.build();
    }

    private Outline withStrips(float margin) {
        float turn = turn();
        Builder pieces = new Builder();
        for (int polygon = 0, first = 0; polygon < ends.length; first = ends[polygon++]) {
            int count = ends[polygon] - first;
            float[] outX = new float[count], outY = new float[count];
            for (int i = 0; i < count; i++) {
                int from = first + i, to = first + (i + 1) % count;
                float dx = x[to] - x[from], dy = y[to] - y[from], length = (float) Math.sqrt(dx * dx + dy * dy);
                outX[i] = turn * dy / length * margin;
                outY[i] = -turn * dx / length * margin;
            }
            for (int i = 0; i < count; i++) {
                int from = first + i, to = first + (i + 1) % count, before = (i + count - 1) % count;
                // Each piece runs the same way around as the polygons, so that the ink of overlapping pieces adds up and never cancels.
                pieces.add(x[to], y[to]);
                pieces.add(x[from], y[from]);
                pieces.add(x[from] + outX[i], y[from] + outY[i]);
                pieces.add(x[to] + outX[i], y[to] + outY[i]);
                pieces.close();
                addCorner(pieces, x[from], y[from], outX[before], outY[before], outX[i], outY[i], margin, turn);
            }
        }
        Outline strips = pieces.build();
        float[] allX = Arrays.copyOf(x, x.length + strips.x.length), allY = Arrays.copyOf(y, allX.length);
        System.arraycopy(strips.x, 0, allX, x.length, strips.x.length);
        System.arraycopy(strips.y, 0, allY, y.length, strips.y.length);
        int[] allEnds = Arrays.copyOf(ends, ends.length + strips.ends.length);
        for (int i = 0; i < strips.ends.length; i++) allEnds[ends.length + i] = x.length + strips.ends[i];
        return new Outline(allX, allY, allEnds);
    }

    private static void addCorner(Builder pieces, float x, float y, float beforeX, float beforeY, float afterX, float afterY, float margin,
                                  float turn) {
        float cosine = (beforeX * afterX + beforeY * afterY) / (margin * margin);
        if (cosine > SAME_DIRECTION) return;
        float middleX = beforeX + afterX, middleY = beforeY + afterY, length = (float) Math.sqrt(middleX * middleX + middleY * middleY);
        float reach = cosine < 0f ? length == 0f ? 0f : margin / length
                : Math.min(1f / (1f + cosine), margin / Math.max(Math.abs(middleX), Math.abs(middleY)));
        boolean runsLikeThePolygons = (beforeX * afterY - beforeY * afterX) * turn > 0f;
        float firstX = runsLikeThePolygons ? beforeX : afterX, firstY = runsLikeThePolygons ? beforeY : afterY;
        float lastX = runsLikeThePolygons ? afterX : beforeX, lastY = runsLikeThePolygons ? afterY : beforeY;
        pieces.add(x, y);
        pieces.add(x + firstX, y + firstY);
        pieces.add(x + middleX * reach, y + middleY * reach);
        pieces.add(x + lastX, y + lastY);
        pieces.close();
    }
}
