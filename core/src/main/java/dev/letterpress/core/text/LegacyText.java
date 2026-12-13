package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

public final class LegacyText {
    public static final char SECTION = '\u00a7';
    public static final int BOLD = GlyphSet.BOLD, ITALIC = GlyphSet.ITALIC, OBFUSCATED = 4;

    static final int PLAIN = 0, STRIKETHROUGH = 8, UNDERLINE = 16, FACES = BOLD | ITALIC;

    private static final int BARS = STRIKETHROUGH | UNDERLINE, GAME_STYLES = FACES | OBFUSCATED;
    private static final int ALPHA = 0xFF000000, RGB = 0xFFFFFF;
    private static final float GAME_SHADOW_OFFSET = 1f;
    // Advances are whole font pixels, so a sum of them is this close to a whole number of GUI pixels only by float noise.
    private static final float EPSILON = 1f / 1024f;

    public interface Host {
        void glyph(Glyph glyph, float penX, float lineTop, int argb);

        void bar(float x0, float y0, float x1, float y1, int argb);

        // FontRenderer.colorCode[index]: 0xRRGGBB, and 16 to 31 are the shadow colors.
        int formatColor(int index);

        // The game's own getCharWidth, not the method that the adapter took over, which calls back here.
        float gameAdvance(char c);

        void gameChar(char c, float posX, float posY, int argb, int style, boolean shadow);

        int random(int bound);
    }

    private LegacyText() {}

    public static float draw(GlyphSet glyphs, Host host, String text, float posX, float posY, int argb, boolean shadow) {
        Cursor cursor = new Cursor(glyphs, host, text);
        BarRun barRun = new BarRun(host, posY);
        float pen = posX;
        int ink = argb;
        while (cursor.next()) {
            if (cursor.atCode()) {
                ink = inkAfter(cursor.code(), ink, argb, host, shadow);
                continue;
            }
            int style = cursor.style();
            Glyph glyph = cursor.glyph();
            boolean ownShadow = shadow && glyph != null;
            boolean noShadow = ownShadow && glyph.shadowOffset <= 0f;
            float shift = ownShadow ? glyph.shadowOffset - GAME_SHADOW_OFFSET : 0f;
            barRun.cover(pen, noShadow ? 0 : style & BARS, ink, shift);
            if (glyph == null) {
                host.gameChar(cursor.firstChar(), pen, posY, ink, style & GAME_STYLES, shadow);
            } else if (!noShadow) {
                Glyph picture = (style & OBFUSCATED) != 0 ? scrambled(glyphs, host, glyph, style & FACES) : glyph;
                if (!picture.blank()) host.glyph(picture, pen + shift, posY + shift, ink);
            }
            pen += cursor.advance();
        }
        barRun.end(pen);
        return pen;
    }

    public static float width(GlyphSet glyphs, Host host, String text) {
        if (text == null) return 0f;
        Cursor cursor = new Cursor(glyphs, host, text);
        float sum = 0f;
        while (cursor.next()) sum += cursor.advance();
        return sum;
    }

    public static int stringWidth(GlyphSet glyphs, Host host, String text) {
        return roundUp(width(glyphs, host, text));
    }

    public static int charWidth(GlyphSet glyphs, Host host, char c) {
        if (c == SECTION) return -1;
        return roundUp(FontChoice.advance(FontChoice.ownGlyph(glyphs, c, GlyphSet.REGULAR), host, c, PLAIN));
    }

    public static String trim(GlyphSet glyphs, Host host, String text, int width, boolean reverse) {
        if (width <= 0) return "";
        return reverse ? text.substring(fittingTailStart(glyphs, host, text, width)) : text.substring(0, fittingHeadEnd(glyphs, host, text, width));
    }

    public static int lineBreak(GlyphSet glyphs, Host host, String text, int wrapWidth) {
        Cursor cursor = new Cursor(glyphs, host, text);
        float limit = wrapWidth + EPSILON;
        float sum = 0f;
        int space = -1;
        boolean empty = true;
        while (cursor.next()) {
            if (cursor.atCode()) continue;
            char c = cursor.firstChar();
            if (c == '\n') return cursor.start();
            if (c == ' ') space = cursor.start();
            sum += cursor.advance();
            // The game's wrapFormattedStringToWidth calls itself without end for a line that takes no character.
            if (sum > limit && !empty) return space >= 0 ? space : cursor.start();
            empty = false;
        }
        return text.length();
    }

    public static int roundUp(float length) {
        return (int) Math.ceil(length - EPSILON);
    }

    private static int inkAfter(int code, int ink, int argb, Host host, boolean shadow) {
        if (code == FormatCode.RESET) return argb;
        if (!FormatCode.isColor(code)) return ink;
        return (argb & ALPHA) | (host.formatColor(shadow ? FormatCode.shadowColorOf(code) : code) & RGB);
    }

    private static Glyph scrambled(GlyphSet glyphs, Host host, Glyph original, int face) {
        int[] samples = glyphs.sampleCodePoints();
        int width = roundUp(original.advance);
        int matches = 0;
        for (int codePoint : samples) {
            if (isAsWide(FontChoice.ownGlyph(glyphs, codePoint, face), width)) matches++;
        }
        if (matches == 0) return original;
        int pick = host.random(matches);
        for (int codePoint : samples) {
            Glyph sample = FontChoice.ownGlyph(glyphs, codePoint, face);
            if (isAsWide(sample, width) && pick-- == 0) return sample;
        }
        return original;
    }

    private static boolean isAsWide(Glyph sample, int width) {
        return sample != null && roundUp(sample.advance) == width;
    }

    private static int fittingHeadEnd(GlyphSet glyphs, Host host, String text, int width) {
        Cursor cursor = new Cursor(glyphs, host, text);
        float room = width;
        while (cursor.next()) {
            // The game cuts the codes after a character that fits exactly. A mark without an advance belongs to that character.
            if (room <= EPSILON && cursor.atCode()) return cursor.start();
            room -= cursor.advance();
            if (room < -EPSILON) return cursor.start();
        }
        return cursor.end();
    }

    private static int fittingTailStart(GlyphSet glyphs, Host host, String text, int width) {
        float[] widthAlone = restWidthsByFace(glyphs, host, text)[GlyphSet.REGULAR];
        Cursor cursor = new Cursor(glyphs, host, text);
        while (cursor.end() < text.length() && widthAlone[cursor.end()] > width + EPSILON) cursor.next();
        return cursor.end();
    }

    private static float[][] restWidthsByFace(GlyphSet glyphs, Host host, String text) {
        float[][] restWidth = new float[FACES + 1][text.length() + 1];
        Cursor cursor = new Cursor(glyphs, host, text);
        for (int index = text.length() - 1; index >= 0; index--) {
            for (int face = GlyphSet.REGULAR; face <= FACES; face++) {
                cursor.restartAt(index, face).next();
                restWidth[face][index] = cursor.advance() + restWidth[cursor.style() & FACES][cursor.end()];
            }
        }
        return restWidth;
    }
}
