package dev.letterpress.core.font;

// The ink of a character and the room around it, in whole font pixels.
final class Cell {
    private static final float MOST_OVERLAP_OF_THE_FONT_THAT_STILL_GETS_A_GAP = 0.5f;
    private static final float LEAST_SHARE_OF_A_WIDTH = 0.75f;

    private final float exactLeft, exactWidth;
    private final boolean singleStroke;
    int left, width, advance;

    // The width of a single stroke is rounded by itself, because strokes that differ by a pixel stand out.
    Cell(float exactLeft, float exactWidth, boolean singleStroke) {
        this.exactLeft = exactLeft;
        this.exactWidth = exactWidth;
        this.singleStroke = singleStroke;
        this.left = Math.round(exactLeft);
        this.width = Math.max(1, singleStroke ? Math.round(exactWidth) : Math.round(exactLeft + exactWidth) - left);
    }

    // The advance is rounded by itself, so that equal advances of the font (monospaced fonts, digits) stay equal. The rooms at both
    // sides are rounded by themselves too, which keeps the rhythm of the letters, and the width of the ink takes up the difference.
    // A single stroke keeps its width, and its two sides share the difference.
    // Space that is added comes after the fit, so that a letter has the same shape at each spacing from 0 up.
    void fit(float exactAdvance, int spacing) {
        int addedSpace = Math.max(0, spacing);
        float exactRoom = exactAdvance - addedSpace - exactLeft - exactWidth;
        boolean lettersStayApart = exactRoom - Math.min(0, spacing) > -MOST_OVERLAP_OF_THE_FONT_THAT_STILL_GETS_A_GAP;
        int room = lettersStayApart ? Math.max(1, Math.round(exactRoom)) : Math.round(exactRoom);
        int leastLeft = Math.min(0, left);
        advance = Math.max(1, Math.round(exactAdvance - addedSpace));
        if (!singleStroke) {
            int widthWithAGap = advance - 1 - leastLeft;
            int least = Math.max((int) Math.ceil(LEAST_SHARE_OF_A_WIDTH * exactWidth), Math.min((int) Math.floor(exactWidth), widthWithAGap));
            width = Math.max(least, Math.min((int) Math.ceil(exactWidth), advance - left - room));
        }
        left += Math.floorDiv(advance - left - width - room, 2);
        if (lettersStayApart) {
            left = Math.max(leastLeft, Math.min(left, advance - 1 - width));
            advance = Math.max(advance, left + width + 1);
        } else if (room < 0) {
            left = Math.max(left, advance + 1 - width);
        }
        advance += addedSpace;
    }
}
