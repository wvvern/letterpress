package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Lines of text as one picture, in real pixels, drawn with glyphs of the mod. It needs no font of the game and changes nothing in it. */
public final class Sample {
    /** Sizes and places are GUI pixels. */
    public interface GameFont {
        /** The width of a text in the font that the game uses for what no font of the player has. */
        float width(String text);
    }

    /** A character that only the game can draw, over the picture. The text has its format codes, and argb is the color, also of a shadow. */
    public static final class GameText {
        public final String text;
        public final float x, y;
        public final int argb;

        private GameText(String text, float x, float y, int argb) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.argb = argb;
        }
    }

    private static final String[][] ROWS = {
            {"Sphinx", "of", "black", "quartz,", "judge", "my", "vow.", "0123456789"},
            {"\u00a7lBold", "\u00a7oItalic", "\u00a7nUnderline", "\u00a7cRed", "\u00a7aGreen", "\u00a79Blue", "\u00a7mStrike"},
            {"\u00c5\u00e9\u00f1\u00f6\u00df", "\u041f\u0440\u0438\u0432\u0435\u0442", "\u0393\u03b5\u03b9\u03ac", "\u4f60\u597d",
                "\u3053\u3093\u306b\u3061\u306f", "\uc548\ub155", "\u2605", "\u2764", "\u2192"},
    };
    private static final String RESET = "\u00a7r";
    private static final int WHITE = 0xFFFFFFFF, SHADOW = 0xFF3F3F3F;
    private static final float SHADOW_OFFSET = 1f, GAME_LINE = 9f, NARROWEST_PITCH = 13f, PITCH_OF_AN_EM = 1.35f;
    private static final float SIDE = 10f, EDGES = 8f;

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

    /**
     * As many rows as fit, each with the words that fit. width and height: GUI pixels. scale: real pixels in one of them, the same that the
     * glyphs are made for. size: the em square of the first font.
     */
    public static Sample draw(GlyphSet glyphs, GameFont game, float width, float height, int scale, float size) {
        Painter painter = new Painter(game, Math.round(width * scale), Math.round(height * scale), scale);
        float pitch = Math.max(NARROWEST_PITCH, (float) Math.ceil(size * PITCH_OF_AN_EM));
        int rows = Math.max(1, Math.min(ROWS.length, (int) ((height - EDGES) / pitch)));
        float top = (height - rows * pitch) / 2f + (pitch - GAME_LINE) / 2f + (size - GAME_LINE) / 2f;
        for (int row = 0; row < rows; row++) {
            String line = line(glyphs, painter, ROWS[row], width - 2f * SIDE);
            float y = painter.onPixels(top + row * pitch);
            LegacyText.draw(glyphs, painter, line, SIDE + SHADOW_OFFSET, y + SHADOW_OFFSET, SHADOW, true);
            LegacyText.draw(glyphs, painter, line, SIDE, y, WHITE, false);
        }
        painter.endRun();
        return new Sample(painter);
    }

    private static String line(GlyphSet glyphs, Painter painter, String[] words, float room) {
        String line = "";
        for (String word : words) {
            String longer = line.isEmpty() ? word + RESET : line + ' ' + word + RESET;
            if (LegacyText.width(glyphs, painter, longer) > room) break;
            line = longer;
        }
        return line.isEmpty() ? LegacyText.trim(glyphs, painter, words[0], (int) room, false) : line;
    }

    /** Every character of the rows, for a thread that cannot ask the game for a width. */
    static String characters() {
        StringBuilder all = new StringBuilder(" ");
        for (String[] row : ROWS) {
            for (String word : row) all.append(word);
        }
        return all.toString();
    }

    private static final class Painter implements LegacyText.Host {
        private static final int COLORS = 16, GOLD = 6;
        private static final float SAME_PLACE = 0.01f;
        private static final String BOLD = "\u00a7l";

        final int width, height;
        final int[] argb;
        final List<GameText> gameTexts = new ArrayList<GameText>();
        private final GameFont game;
        private final int scale;
        private final Map<Glyph, int[]> pictures = new IdentityHashMap<Glyph, int[]>();
        private StringBuilder run = new StringBuilder();
        private String runCodes;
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

        @Override
        public void bar(float x0, float y0, float x1, float y1, int ink) {
            for (int y = Math.max(0, Math.round(y0 * scale)); y < Math.min(height, Math.round(y1 * scale)); y++) {
                for (int x = Math.max(0, Math.round(x0 * scale)); x < Math.min(width, Math.round(x1 * scale)); x++) blend(y * width + x, ink);
            }
        }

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

        @Override
        public int formatColor(int index) {
            int code = index % COLORS, light = (code >> 3) * 0x55;
            int red = (code >> 2 & 1) * 0xAA + light + (code == GOLD ? 0x55 : 0), green = (code >> 1 & 1) * 0xAA + light;
            int color = red << 16 | green << 8 | (code & 1) * 0xAA + light;
            return index < COLORS ? color : color >> 2 & 0x3F3F3F;
        }

        @Override
        public float gameAdvance(char c) {
            return game.width(String.valueOf(c));
        }

        @Override
        public void gameChar(char c, float posX, float posY, int ink, int style, boolean shadow) {
            String codes = ((style & LegacyText.BOLD) != 0 ? BOLD : "") + ((style & LegacyText.ITALIC) != 0 ? "\u00a7o" : "");
            boolean goesOn = codes.equals(runCodes) && posY == runY && ink == runInk && Math.abs(posX - runEnd) < SAME_PLACE;
            if (!goesOn) {
                endRun();
                runCodes = codes;
                runX = posX;
                runY = posY;
                runInk = ink;
            }
            run.append(c);
            runEnd = posX + gameAdvance(c) + (codes.startsWith(BOLD) ? 1f : 0f);
        }

        // The game draws a run of its characters at once.
        void endRun() {
            String text = run.toString();
            run = new StringBuilder();
            if (!text.trim().isEmpty()) gameTexts.add(new GameText(runCodes + text, runX, runY, runInk));
        }

        @Override
        public int random(int bound) {
            return 0;
        }
    }
}
