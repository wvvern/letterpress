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

    /** size: of the font; letters that need more height are smaller. room: a longer text ends with dots. Null when the font cannot write the text. */
    static LinePicture draw(Face face, String text, float size, int room) {
        if (room < 1 || text.isEmpty() || !writes(face, text)) return null;
        int height = Math.round(HEIGHT_OF_EM * size);
        Outline line = face.line(text);
        for (int end = text.length(); line != null && line.width() * size > room;) {
            end = text.offsetByCodePoints(end, -1);
            String cut = text.substring(0, end).trim();
            line = cut.isEmpty() ? null : face.line(cut + (writes(face, MORE) ? MORE : ""));
        }
        if (line == null) return null;
        float em = Math.min(size, height / 2f / line.reachFrom(-HALF_A_CAPITAL_OF_EM));
        int width = Math.max(1, (int) Math.ceil(line.width() * em));
        Outline placed = line.placed(em, Math.round(height / 2f + HALF_A_CAPITAL_OF_EM * em));
        return new LinePicture(width, height, face.cover(placed, 0f, width, height));
    }

    private static boolean writes(Face face, String text) {
        return text.codePoints().filter(cp -> !Character.isSpaceChar(cp)).allMatch(face::has);
    }
}
