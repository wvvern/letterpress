package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class RecordingHost implements LegacyText.Host {
    static final long SEED = 7;
    static final float GAME_ADVANCE = 5f;
    private static final int FORMAT_COLOR = 0xC0DE00;
    private static final char LAST_PRINTABLE = '~';

    final List<String> calls = new ArrayList<String>();
    private final FakeGlyphs glyphs;
    private final Random random = new Random(SEED);

    RecordingHost(FakeGlyphs glyphs) {
        this.glyphs = glyphs;
    }

    static String hex(int argb) {
        return String.format("%08X", argb);
    }

    static int formatColorOf(int index) {
        return FORMAT_COLOR | index;
    }

    @Override
    public void glyph(Glyph glyph, float penX, float lineTop, int argb) {
        calls.add("glyph " + glyphs.nameOf(glyph) + " " + penX + " " + lineTop + " " + hex(argb));
    }

    @Override
    public void bar(float x0, float y0, float x1, float y1, int argb) {
        calls.add("bar " + x0 + " " + y0 + " " + x1 + " " + y1 + " " + hex(argb));
    }

    @Override
    public int formatColor(int index) {
        return formatColorOf(index);
    }

    @Override
    public float gameAdvance(char c) {
        if (c == LegacyText.SECTION) return -1f;
        return c == 0 ? 0f : GAME_ADVANCE;
    }

    @Override
    public void gameChar(char c, float posX, float posY, int argb, int style, boolean shadow) {
        String name = c <= LAST_PRINTABLE ? String.valueOf(c) : Integer.toHexString(c);
        calls.add("game " + name + " " + posX + " " + posY + " " + hex(argb) + " " + style + (shadow ? " shadow" : ""));
    }

    @Override
    public int random(int bound) {
        return random.nextInt(bound);
    }
}
