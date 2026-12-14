package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Draws text and boxes into a picture. Lengths are GUI pixels. */
final class SamplePainter implements LegacyText.Host {
    private static final float SAME_PLACE = 0.01f, SHADOW_OFFSET = 1f;
    private static final int WHITE = 0xFFFFFFFF, SHADOW = 0xFF3F3F3F, GOLD = 6;

    final int width, height;
    final int[] argb;
    final List<Sample.GameText> gameTexts = new ArrayList<Sample.GameText>();
    private final GlyphSet glyphs;
    private final Sample.GameFont game;
    private final int scale;
    private final Map<Glyph, int[]> pictures = new IdentityHashMap<Glyph, int[]>();
    private StringBuilder run = new StringBuilder();
    private float runX, runY, runEnd;
    private int runInk;

    SamplePainter(GlyphSet glyphs, Sample.GameFont game, int width, int height, int scale) {
        this.glyphs = glyphs;
        this.game = game;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.argb = new int[width * height];
    }

    void text(String text, int x, int y, boolean shadow) {
        if (shadow) LegacyText.draw(glyphs, this, text, x + SHADOW_OFFSET, y + SHADOW_OFFSET, SHADOW, true);
        LegacyText.draw(glyphs, this, text, x, y, WHITE, false);
        endRun();
    }

    int widthOf(String text) { return LegacyText.stringWidth(glyphs, this, text); }

    String cut(String text, int room) { return LegacyText.trim(glyphs, this, text, room, false); }

    int lineBreak(String text, int room) { return LegacyText.lineBreak(glyphs, this, text, room); }

    void fill(int x, int y, int w, int h, int color) { fill(x, y, w, h, color, color); }

    /** From one color at the top to another one at the bottom. */
    void fill(int x, int y, int w, int h, int from, int to) {
        int top = y * scale, high = h * scale;
        for (int row = Math.max(0, -top); row < high && top + row < height; row++) {
            int color = from == to ? from : between(from, to, (row + 0.5f) / high);
            for (int at = Math.max(0, x * scale); at < Math.min(width, (x + w) * scale); at++) blend((top + row) * width + at, color);
        }
    }

    private static int between(int from, int to, float part) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = from >>> shift & 0xFF, b = to >>> shift & 0xFF;
            out |= Math.round(a + (b - a) * part) << shift;
        }
        return out;
    }

    @Override
    public void glyph(Glyph glyph, float penX, float lineTop, int ink) {
        int[] picture = pictures.computeIfAbsent(glyph, Glyph::pixels);
        float fontPixel = scale / glyph.scale;
        int left = Math.round((penX + glyph.left) * scale), top = Math.round((lineTop + glyph.top) * scale);
        int right = left + Math.round(glyph.width * fontPixel), bottom = top + Math.round(glyph.height * fontPixel);
        for (int y = Math.max(0, top); y < Math.min(height, bottom); y++) {
            int row = Math.min(glyph.height - 1, (int) ((y - top) / fontPixel)) * glyph.width;
            for (int x = Math.max(0, left); x < Math.min(width, right); x++) {
                blend(y * width + x, times(picture[row + Math.min(glyph.width - 1, (int) ((x - left) / fontPixel))], ink));
            }
        }
    }

    @Override public void bar(float x0, float y0, float x1, float y1, int ink) {}

    private static int times(int color, int ink) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) out |= ((color >>> shift & 0xFF) * (ink >>> shift & 0xFF) + 127) / 255 << shift;
        return out;
    }

    private void blend(int index, int over) {
        int alpha = over >>> 24, under = argb[index];
        if (alpha == 0) return;
        int underShown = ((under >>> 24) * (255 - alpha) + 127) / 255, all = alpha + underShown, out = all << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= ((over >> shift & 0xFF) * alpha + (under >> shift & 0xFF) * underShown + all / 2) / all << shift;
        }
        argb[index] = out;
    }

    /** As the game makes its 16 colors, and those of their shadows. */
    @Override
    public int formatColor(int index) {
        int light = (index >> 3 & 1) * 85;
        int red = (index >> 2 & 1) * 170 + light + (index % 16 == GOLD ? 85 : 0);
        int green = (index >> 1 & 1) * 170 + light, blue = (index & 1) * 170 + light;
        int rgb = red << 16 | green << 8 | blue;
        return index < 16 ? rgb : rgb >> 2 & 0x3F3F3F;
    }

    @Override
    public float gameAdvance(char c) {
        return game.width(String.valueOf(c));
    }

    @Override
    public void gameChar(char c, float posX, float posY, int ink, int style, boolean shadow) {
        boolean goesOn = posY == runY && ink == runInk && Math.abs(posX - runEnd) < SAME_PLACE;
        if (!goesOn) {
            endRun();
            runX = posX;
            runY = posY;
            runInk = ink;
        }
        run.append(c);
        runEnd = posX + gameAdvance(c);
    }

    // The game draws a run of its characters at once.
    private void endRun() {
        String text = run.toString();
        run = new StringBuilder();
        if (text.trim().isEmpty()) return;
        gameTexts.add(new Sample.GameText(text, Math.round(runX * scale), Math.round(runY * scale), scale, runInk));
    }

    @Override
    public int random(int bound) {
        return 0;
    }
}
