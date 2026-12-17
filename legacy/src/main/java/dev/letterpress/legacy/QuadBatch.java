package dev.letterpress.legacy;

import net.minecraft.client.renderer.Tessellator;

import java.nio.ByteOrder;

abstract class QuadBatch {
    private static final int INITIAL_BUFFER_INTS = 8192;
    private static final int VERTEX_INTS = 6, QUAD_INTS = 4 * VERTEX_INTS;
    private static final boolean LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;

    // Not the shared tessellator: the caller of a text draw may be mid-batch on it.
    final Tessellator tessellator = new Tessellator(INITIAL_BUFFER_INTS);
    private final int[] quad = new int[QUAD_INTS];
    private int quadInts;

    // Starts quads of the format POSITION_TEX_COLOR.
    abstract void begin();

    abstract void addQuad(int[] ints);

    // A quad is added as the raw ints of its vertices, whose color bytes are R, G, B, A in memory order.
    final void vertex(float x, float y, float u, float v, int argb) {
        int[] ints = quad;
        int at = quadInts;
        ints[at] = Float.floatToRawIntBits(x);
        ints[at + 1] = Float.floatToRawIntBits(y);
        ints[at + 2] = 0;
        ints[at + 3] = Float.floatToRawIntBits(u);
        ints[at + 4] = Float.floatToRawIntBits(v);
        ints[at + 5] = LITTLE_ENDIAN ? argb & 0xFF00FF00 | argb >> 16 & 0xFF | (argb & 0xFF) << 16 : argb << 8 | argb >>> 24;
        quadInts = at + VERTEX_INTS;
        if (quadInts < QUAD_INTS) return;
        quadInts = 0;
        addQuad(ints);
    }

    final void draw() {
        tessellator.draw();
    }
}
