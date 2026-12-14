package dev.letterpress.core.text;

import dev.letterpress.core.font.GlyphSet;

import java.util.Collections;
import java.util.List;

/**
 * Text in its places in the game as one picture, in real pixels, drawn with glyphs of the mod. It needs no font and no picture of the game and
 * changes nothing in it.
 */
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

        GameText(String text, int x, int y, int size, int argb) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.size = size;
            this.argb = argb;
        }
    }

    /** GUI pixels: what all places need with the room around them, and the height in a small window. */
    static final int WIDE = 300;
    private static final int HIGH = 50, LOW = 40, EASY_SCALE = 2;

    public final int width, height;
    /** 0xAARRGGBB, not premultiplied, row by row from the top. */
    public final int[] argb;
    public final List<GameText> gameTexts;

    private Sample(SamplePainter painter) {
        width = painter.width;
        height = painter.height;
        argb = painter.argb;
        gameTexts = Collections.unmodifiableList(painter.gameTexts);
    }

    /** The largest scale with room for everything, or for less when that is too small to read. Real pixels. */
    public static int scaleFor(int width, int height) {
        return Math.max(1, Math.max(Math.min(width / WIDE, height / HIGH), Math.min(EASY_SCALE, height / LOW)));
    }

    /**
     * other: a text in the language of a font that does not write English, or null. width and height: real pixels. scale: real pixels of a GUI
     * pixel, the same that the glyphs are made for.
     */
    public static Sample draw(GlyphSet glyphs, GameFont game, String other, int width, int height, int scale) {
        SamplePainter painter = new SamplePainter(glyphs, game, width, height, scale);
        GameScene.draw(painter, other, width / scale, height / scale);
        return new Sample(painter);
    }
}
