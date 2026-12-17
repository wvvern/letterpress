package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeout;

class OuterEdgesTest {
    private static final float EPS = 1e-3f;

    private static void box(Outline.Builder out, float left, float top, float right, float bottom, boolean hole) {
        out.add(left, top);
        out.add(hole ? left : right, hole ? bottom : top);
        out.add(right, bottom);
        out.add(hole ? right : left, hole ? top : bottom);
        out.close();
    }

    /** So many teeth lie over each other that each side crosses most others. */
    static Outline comb(int teeth) {
        Outline.Builder out = new Outline.Builder();
        for (int i = 0; i < teeth; i++) box(out, 1f + i * 0.001f, 1f + i % 7, 30f + i * 0.001f, 30f + i % 7, false);
        return out.build();
    }

    private static float length(Outline outline) {
        float[] edges = OuterEdges.of(outline);
        float length = 0f;
        for (int i = 0; i < edges.length; i += 4) length += (float) Math.hypot(edges[i + 2] - edges[i], edges[i + 3] - edges[i + 1]);
        return length;
    }

    @Test
    void aSingleShapeHasAllItsSidesAndThoseOfItsHole() {
        Outline.Builder out = new Outline.Builder();
        box(out, 2f, 2f, 12f, 12f, false);
        assertEquals(40f, length(out.build()), EPS);
        box(out = new Outline.Builder(), 2f, 2f, 12f, 12f, false);
        box(out, 5f, 5f, 8f, 8f, true);
        assertEquals(52f, length(out.build()), EPS);
    }

    @Test
    void whatIsInsideTheInkIsNoEdge() {
        Outline.Builder cross = new Outline.Builder();
        box(cross, 0f, 5f, 15f, 10f, false);
        box(cross, 5f, 0f, 10f, 15f, false);
        assertEquals(60f, length(cross.build()), EPS, "the twelve sides of a cross");
        Outline.Builder neighbours = new Outline.Builder();
        box(neighbours, 0f, 0f, 5f, 5f, false);
        box(neighbours, 5f, 0f, 10f, 5f, false);
        assertEquals(30f, length(neighbours.build()), EPS, "they touch without a seam");
        Outline.Builder within = new Outline.Builder();
        box(within, 0f, 0f, 10f, 10f, false);
        box(within, 2f, 2f, 4f, 4f, false);
        assertEquals(40f, length(within.build()), EPS);
    }

    @Test
    void givesUpOnAnOutlineThatWouldHoldUpTheGame() {
        assertNull(OuterEdges.of(comb(4000)));
        Outline.Builder oneLongSide = new Outline.Builder();
        oneLongSide.add(0f, 0.5f);
        oneLongSide.add(100f, 0.5f);
        oneLongSide.add(100f, 0.6f);
        oneLongSide.close();
        for (int i = 0; i < 16_000; i++) box(oneLongSide, 1f + i * 0.006f, 0.1f, 1.003f + i * 0.006f, 0.9f, false);
        Outline outline = oneLongSide.build();
        assertTimeout(Duration.ofSeconds(2), () -> assertNull(OuterEdges.of(outline)));
    }
}
