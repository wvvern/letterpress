package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

import java.text.Bidi;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Plain lines of text as one picture, in real pixels, drawn with glyphs of the mod. It needs no font of the game and changes nothing in it. */
public final class Sample {
    public interface GameFont {
        /** The width in GUI pixels of a text in the font that the game uses for what no font of the player has. */
        float width(String text);
    }

    /** What only the game can draw, over the picture. argb is the color, also of a shadow. */
    public static final class GameText {
        public final String text;
        /** Real pixels, and size those for each pixel of the font. */
        public final int x, y, size, argb;

        private GameText(String text, int x, int y, int size, int argb) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.size = size;
            this.argb = argb;
        }
    }

    private static final String ENGLISH = "The quick brown fox jumps 0123", CHAT = "<Steve> gg, rematch?";
    private static final int WHITE = 0xFFFFFFFF, SHADOW = 0xFF3F3F3F;
    private static final float SHADOW_OFFSET = 1f, GAME_LINE = 9f, LINE_OF_EM = 1.25f;

    public final int width, height;
    /** 0xAARRGGBB, not premultiplied, row by row from the top. */
    public final int[] argb;
    public final List<GameText> gameTexts;

    private Sample(Painter painter) {
        width = painter.width;
        height = painter.height;
        argb = painter.argb;
        gameTexts = Collections.unmodifiableList(painter.gameTexts);
    }

    /** other: a text in the language of a font that does not write English, or null. */
    public static List<String> lines(String other) { return Arrays.asList(ENGLISH, other == null ? CHAT : inTheOrderOnTheScreen(other)); }

    private static String inTheOrderOnTheScreen(String text) {
        return Bidi.requiresBidi(text.toCharArray(), 0, text.length()) ? new StringBuilder(text).reverse().toString() : text;
    }

    /** The largest scale with room for so many lines of the usual size. height: real pixels. */
    public static int scaleFor(int lines, int height) { return Math.max(1, (int) (height / (lines * GAME_LINE * LINE_OF_EM))); }

    /**
     * As many of the lines as there is height for, from the first on, and what is too wide is cut. width and height: real pixels. scale: real
     * pixels of a GUI pixel, the same that the glyphs are made for. size: the em square of the first font.
     */
    public static Sample draw(GlyphSet glyphs, GameFont game, List<String> lines, int width, int height, int scale, float size) {
        Painter painter = new Painter(game, width, height, scale);
        float room = (float) height / scale;
        int rows = Math.max(1, Math.min(lines.size(), (int) (room / (size * LINE_OF_EM))));
        float pitch = room / rows, top = (pitch - GAME_LINE) / 2f + (size - GAME_LINE) / 2f;
        for (int row = 0; row < rows; row++) {
            float y = painter.onPixels(top + row * pitch);
            LegacyText.draw(glyphs, painter, lines.get(row), SHADOW_OFFSET, y + SHADOW_OFFSET, SHADOW, true);
            LegacyText.draw(glyphs, painter, lines.get(row), 0f, y, WHITE, false);
        }
        painter.endRun();
        return new Sample(painter);
    }

    private static final class Painter implements LegacyText.Host {
        private static final float SAME_PLACE = 0.01f;

        final int width, height;
        final int[] argb;
        final List<GameText> gameTexts = new ArrayList<GameText>();
        private final GameFont game;
        private final int scale;
        private final Map<Glyph, int[]> pictures = new IdentityHashMap<Glyph, int[]>();
        private StringBuilder run = new StringBuilder();
        private float runX, runY, runEnd;
        private int runInk;

        Painter(GameFont game, int width, int height, int scale) {
            this.game = game;
            this.width = width;
            this.height = height;
            this.scale = scale;
            this.argb = new int[width * height];
        }

        float onPixels(float length) {
            return (float) Math.round(length * scale) / scale;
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

        @Override public int formatColor(int index) { return WHITE; }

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
        void endRun() {
            String text = run.toString();
            run = new StringBuilder();
            if (text.trim().isEmpty()) return;
            gameTexts.add(new GameText(text, Math.round(runX * scale), Math.round(runY * scale), scale, runInk));
        }

        @Override
        public int random(int bound) {
            return 0;
        }
    }
}
