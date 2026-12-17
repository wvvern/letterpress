package dev.letterpress.core.text;

import dev.letterpress.core.font.GlyphSet;

import java.util.Collections;
import java.util.List;

public final class Sample {
    public interface GameFont {
        float width(String text);
    }

    public static final class GameText {
        public final String text;
        public final int x, y, size, argb;

        GameText(String text, int x, int y, int size, int argb) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.size = size;
            this.argb = argb;
        }
    }

    static final int WIDE = 300;
    private static final int HIGH = 50, LOW = 40, EASY_SCALE = 2;

    public final int width, height;
    public final int[] argb;
    public final List<GameText> gameTexts;

    private Sample(SamplePainter painter) {
        width = painter.width;
        height = painter.height;
        argb = painter.argb;
        gameTexts = Collections.unmodifiableList(painter.gameTexts);
    }

    public static int scaleFor(int width, int height) {
        return Math.max(1, Math.max(Math.min(width / WIDE, height / HIGH), Math.min(EASY_SCALE, height / LOW)));
    }

    public static Sample draw(GlyphSet glyphs, GameFont game, String other, int width, int height, int scale) {
        SamplePainter painter = new SamplePainter(glyphs, game, width, height, scale);
        GameScene.draw(painter, other, width / scale, height / scale);
        return new Sample(painter);
    }
}
