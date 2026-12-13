package dev.letterpress.core.font;

/** The name of a font in its own letters, white on nothing. All names have capitals of one height, so that a list of them stays calm. */
public final class NamePicture {
    private static final float HEIGHT = 14f, CAPITALS = 7f, BASELINE = 10.5f;
    private static final float LEAST_CAPITALS_OF_EM = 0.5f, MOST_CAPITALS_OF_EM = 1f, TYPICAL_CAPITALS_OF_EM = 0.7f;
    private static final float SPACE_OF_EM = 0.25f;
    private static final int WHITE = 0xFFFFFF;
    private static final String FLAT_CAPITALS = "HIEZ", MORE = "...";

    /** In real pixels. The middle of the capitals is the middle of the picture. */
    public final int width, height;
    /** 0xAARRGGBB, row by row from the top. */
    public final int[] argb;

    private NamePicture(int width, int height, byte[] coverage) {
        this.width = width;
        this.height = height;
        this.argb = new int[coverage.length];
        for (int i = 0; i < argb.length; i++) argb[i] = (coverage[i] & 0xFF) << 24 | WHITE;
    }

    /** scale: real pixels of a GUI pixel. room: real pixels; a longer name ends with dots. Null when the font cannot write the name. */
    static NamePicture draw(Face face, String name, int scale, int room) {
        if (!writes(face, name)) return null;
        float em = CAPITALS * scale / capitalsOfEm(face);
        String shown = name;
        for (int end = name.length(); end > 0 && widthOfEm(face, shown) * em > room;) {
            end = name.offsetByCodePoints(end, -1);
            shown = name.substring(0, end).trim() + (writes(face, MORE) ? MORE : "");
        }
        int width = Math.min(room, (int) Math.ceil(widthOfEm(face, shown) * em)), height = Math.round(HEIGHT * scale);
        Outline line = width < 1 ? null : line(face, shown, em, Math.round(BASELINE * scale));
        return line == null ? null : new NamePicture(width, height, face.cover(line, 0f, width, height));
    }

    private static boolean writes(Face face, String text) {
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
            int cp = text.codePointAt(i);
            // Letters that join or stand on others need more than a place after each other.
            byte direction = Character.getDirectionality(cp);
            boolean rightToLeft = direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT || direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC;
            if (rightToLeft || direction == Character.DIRECTIONALITY_NONSPACING_MARK) return false;
            if (!Character.isSpaceChar(cp) && !hasShape(measure(face, cp))) return false;
        }
        return true;
    }

    private static Measures measure(Face face, int codePoint) {
        return face.has(codePoint) ? face.measure(codePoint, GlyphSet.REGULAR) : null;
    }

    private static boolean hasShape(Measures measures) { return measures != null && measures.hasOutline(); }

    private static float capitalsOfEm(Face face) {
        for (int i = 0; i < FLAT_CAPITALS.length(); i++) {
            Measures measures = measure(face, FLAT_CAPITALS.charAt(i));
            if (hasShape(measures)) return Math.max(LEAST_CAPITALS_OF_EM, Math.min(MOST_CAPITALS_OF_EM, -measures.top));
        }
        return TYPICAL_CAPITALS_OF_EM;
    }

    private static float advance(Measures measures) {
        return measures == null || measures.advance <= 0f ? SPACE_OF_EM : measures.advance;
    }

    /** Ink left of the start, as slanted letters have it, moves the whole text. */
    private static float start(Face face, String text) {
        Measures first = text.isEmpty() ? null : measure(face, text.codePointAt(0));
        return hasShape(first) ? Math.max(0f, -first.left) : 0f;
    }

    private static float widthOfEm(Face face, String text) {
        float pen = start(face, text), ink = 0f;
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
            Measures measures = measure(face, text.codePointAt(i));
            if (hasShape(measures)) ink = Math.max(ink, pen + measures.right);
            pen += advance(measures);
        }
        return ink;
    }

    private static Outline line(Face face, String text, float em, int baseline) {
        Outline.Builder all = new Outline.Builder();
        float pen = start(face, text);
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
            int cp = text.codePointAt(i);
            Measures measures = measure(face, cp);
            Outline letter = hasShape(measures) ? face.outline(cp, GlyphSet.REGULAR) : null;
            for (int polygon = 0, point = 0; letter != null && polygon < letter.ends.length; polygon++) {
                for (; point < letter.ends[polygon]; point++) all.add((pen + letter.x[point]) * em, baseline + letter.y[point] * em);
                all.close();
            }
            pen += advance(measures);
        }
        return all.build();
    }
}
