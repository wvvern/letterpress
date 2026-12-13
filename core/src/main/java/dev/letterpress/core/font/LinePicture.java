package dev.letterpress.core.font;

/** A short text in one font, white on nothing, in real pixels. */
public final class LinePicture {
    private static final float HEIGHT_OF_EM = 1.6f, HALF_A_CAPITAL_OF_EM = 0.35f;
    private static final int WHITE = 0xFFFFFF;
    private static final String MORE = "...";

    /** The middle of the capitals is the middle of the picture. */
    public final int width, height;
    /** 0xAARRGGBB, row by row from the top. */
    public final int[] argb;

    private LinePicture(int width, int height, byte[] coverage) {
        this.width = width;
        this.height = height;
        this.argb = new int[coverage.length];
        for (int i = 0; i < argb.length; i++) argb[i] = (coverage[i] & 0xFF) << 24 | WHITE;
    }

    /** em: the size of the font. room: a longer text ends with dots. Null when the font cannot write the text. */
    static LinePicture draw(Face face, String text, float em, int room) {
        if (room < 1 || text.isEmpty() || !writes(face, text)) return null;
        Outline line = face.line(text);
        for (int end = text.length(); line != null && line.width() * em > room;) {
            if (end == 0) return null;
            end = text.offsetByCodePoints(end, -1);
            line = face.line(text.substring(0, end).trim() + (writes(face, MORE) ? MORE : ""));
        }
        if (line == null) return null;
        int width = Math.max(1, (int) Math.ceil(line.width() * em)), height = Math.round(HEIGHT_OF_EM * em);
        Outline placed = line.placed(em, Math.round(height / 2f + HALF_A_CAPITAL_OF_EM * em));
        return new LinePicture(width, height, face.cover(placed, 0f, width, height));
    }

    private static boolean writes(Face face, String text) {
        return text.codePoints().filter(cp -> !Character.isSpaceChar(cp)).allMatch(face::has);
    }
}
