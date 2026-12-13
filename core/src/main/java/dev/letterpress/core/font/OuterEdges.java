package dev.letterpress.core.font;

import java.util.Arrays;

/**
 * The parts of the sides of an outline that have no ink on one of their sides. The polygons of a letter can lie over each other, as in most
 * variable fonts, and then a part of a side is inside the ink, where nothing may be cut off.
 */
public final class OuterEdges {
    /** A letter needs some thousands. With more a single character could hold up a frame. */
    private static final int MOST_STEPS = 600_000;
    private static final double BESIDE = 1e-3;

    private final Outline outline;
    private final int[] next;
    /** The sides that touch each row of pixels, so that a side is only compared with those near it. */
    private final int[][] sidesOfRow;
    private final int[] sidesInRow;
    private final int firstRow;
    private double[] crossings = new double[16];
    private float[] parts = new float[256];
    private int used, steps;

    private OuterEdges(Outline outline) {
        this.outline = outline;
        this.next = new int[outline.x.length];
        for (int polygon = 0, first = 0; polygon < outline.ends.length; first = outline.ends[polygon++]) {
            for (int i = first; i < outline.ends[polygon]; i++) next[i] = i + 1 < outline.ends[polygon] ? i + 1 : first;
        }
        float top = Float.POSITIVE_INFINITY, bottom = Float.NEGATIVE_INFINITY;
        for (float y : outline.y) {
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        this.firstRow = (int) Math.floor(top);
        this.sidesOfRow = new int[(int) Math.floor(bottom) - firstRow + 1][];
        this.sidesInRow = new int[sidesOfRow.length];
        for (int side = 0; side < next.length; side++) {
            for (int row = rowOf(Math.min(y(side), y(next[side]))); row <= rowOf(Math.max(y(side), y(next[side]))); row++) {
                int[] sides = sidesOfRow[row] == null ? new int[8] : sidesOfRow[row];
                if (sidesInRow[row] == sides.length) sides = Arrays.copyOf(sides, 2 * sides.length);
                sides[sidesInRow[row]++] = side;
                sidesOfRow[row] = sides;
            }
        }
    }

    /** The two ends of each part, x and y. Null for an outline in which it would take too long to find them. It is in pixels of a picture. */
    public static float[] of(Outline outline) {
        OuterEdges edges = new OuterEdges(outline);
        for (int side = 0; side < edges.next.length; side++) {
            edges.add(side);
            if (edges.steps > MOST_STEPS) return null;
        }
        return Arrays.copyOf(edges.parts, edges.used);
    }

    private float x(int point) { return outline.x[point]; }

    private float y(int point) { return outline.y[point]; }

    private int rowOf(double y) { return (int) Math.floor(y) - firstRow; }

    private void add(int side) {
        double x = x(side), y = y(side), dx = x(next[side]) - x, dy = y(next[side]) - y, length = Math.sqrt(dx * dx + dy * dy);
        if (length == 0) return;
        int count = findCrossings(side, x, y, dx, dy);
        double besideX = -dy / length * BESIDE, besideY = dx / length * BESIDE, from = 0;
        for (int i = 0; i <= count && steps <= MOST_STEPS; i++) {
            double to = i < count ? crossings[i] : 1, middle = (from + to) / 2, middleX = x + dx * middle, middleY = y + dy * middle;
            if (to > from && (!hasInk(middleX + besideX, middleY + besideY) || !hasInk(middleX - besideX, middleY - besideY))) {
                if (used == parts.length) parts = Arrays.copyOf(parts, 2 * used);
                parts[used++] = (float) (x + dx * from);
                parts[used++] = (float) (y + dy * from);
                parts[used++] = (float) (x + dx * to);
                parts[used++] = (float) (y + dy * to);
            }
            from = to;
        }
    }

    /** As shares of the side, in order. One that is found in two rows is there twice. */
    private int findCrossings(int side, double x, double y, double dx, double dy) {
        double left = Math.min(x, x + dx), right = Math.max(x, x + dx);
        int count = 0, last = rowOf(Math.max(y(side), y(next[side])));
        for (int row = rowOf(Math.min(y(side), y(next[side]))); row <= last; row++) {
            steps += sidesInRow[row];
            for (int i = 0; i < sidesInRow[row]; i++) {
                int other = sidesOfRow[row][i];
                double otherX = x(other), otherDx = x(next[other]) - otherX;
                if (Math.max(otherX, otherX + otherDx) < left || Math.min(otherX, otherX + otherDx) > right) continue;
                double otherY = y(other), otherDy = y(next[other]) - otherY, divisor = dx * otherDy - dy * otherDx;
                if (divisor == 0) continue;
                double at = ((otherX - x) * otherDy - (otherY - y) * otherDx) / divisor;
                double atOther = ((otherX - x) * dy - (otherY - y) * dx) / divisor;
                if (!(at > 0 && at < 1 && atOther >= 0 && atOther <= 1)) continue;
                if (count == crossings.length) crossings = Arrays.copyOf(crossings, 2 * count);
                crossings[count++] = at;
            }
        }
        Arrays.sort(crossings, 0, count);
        return count;
    }

    private boolean hasInk(double x, double y) {
        int row = rowOf(y), turns = 0;
        if (row < 0 || row >= sidesInRow.length) return false;
        steps += sidesInRow[row];
        for (int i = 0; i < sidesInRow[row]; i++) {
            int side = sidesOfRow[row][i];
            double from = y(side), to = y(next[side]);
            if (from <= y == to <= y) continue;
            if (x(side) + (y - from) / (to - from) * (x(next[side]) - x(side)) > x) turns += to > from ? 1 : -1;
        }
        return turns != 0;
    }
}
