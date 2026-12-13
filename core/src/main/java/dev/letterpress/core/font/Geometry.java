package dev.letterpress.core.font;

import dev.letterpress.core.config.Tuning;

final class Geometry {
    static final float GAME_BASELINE = 7f;
    // The side of a font texture of the game, which draws a box for a glyph that does not fit.
    static final int MAX_PICTURE_SIDE = 256;
    private static final float GAME_CAP_HEIGHT = 7f, SIZE_WITH_THE_CAP_HEIGHT_OF_THE_GAME = 9f;
    private static final float LEAST_CAP_HEIGHT = 0.5f, MOST_CAP_HEIGHT = 1f;
    private static final float BOLD_OFFSET_EM = 0.06f;
    private static final float THINNEST_CUT_OF_HAIR = 0.35f;
    private static final float STEM_THAT_CLOSES_THE_LETTERS = 0.22f, LEAST_GROWTH = 0.015f, MOST_GROWTH = 0.05f;
    private static final float SOLID_STROKE = 1f;
    private static final float LEAST_STRETCH = 0.5f, MOST_STRETCH = 2.5f;
    private static final float ROUNDING_SLACK = 1e-3f;
    private static final float LEAST_SIDE_OF_A_STEM = 0.05f, MOST_STEMS_IN_A_STROKE = 2.5f;

    enum Role { LETTER, MARK, MARK_IN_ITS_OWN_CELL }

    static final class Placement {
        final int advance;
        final int left, top;
        final int width, height;
        final Projection projection;

        Placement(int advance, int left, int top, int width, int height, Projection projection) {
            this.advance = advance;
            this.left = left;
            this.top = top;
            this.width = width;
            this.height = height;
            this.projection = projection;
        }
    }

    final float scale;
    final float em;
    final float widthScale;
    final float shear;
    final float outset;
    final int baselineRow;
    final int spacing;
    // In GUI pixels, as a Glyph carries them; every other length here is in font pixels.
    final float shadowOffset, boldOffset;
    private final Rows rows;
    private final float hardness, leastSideOfAStem, mostStem;

    Geometry(Tuning tuning, float deviceScale, Proportions regular, Proportions styled) {
        float device = deviceScale > 0f && deviceScale < Float.POSITIVE_INFINITY ? deviceScale : 1f;
        scale = device / fontPixel(tuning.pixelate, device);
        em = tuning.size * scale * emsOfSize(regular);
        widthScale = tuning.width / 100f;
        shear = (float) Math.tan(Math.toRadians(tuning.slant));
        float change = strokeChange(tuning.weight, styled) * em;
        outset = change + thickening(tuning.smoothing, styled.hair * em + 2f * change);
        rows = Rows.fitted(em, outset, styled.depthOfDescenders(), styled.heightsOfFlatTops());
        hardness = 1f - tuning.smoothing / 100f;
        leastSideOfAStem = LEAST_SIDE_OF_A_STEM * em;
        mostStem = MOST_STEMS_IN_A_STROKE * styled.stem * em;
        baselineRow = Math.round((GAME_BASELINE + tuning.baseline) * scale);
        spacing = Math.round(tuning.spacing / 100f * em);
        shadowOffset = tuning.shadow == 0 ? 0f : Math.max(1, Math.round(tuning.shadow / 100f * scale)) / scale;
        boldOffset = Math.max(1, Math.round(BOLD_OFFSET_EM * em)) / scale;
    }

    static int fontPixel(int pixelate, float deviceScale) {
        return Math.max(1, Math.min(pixelate, Math.round(deviceScale)));
    }

    private static float emsOfSize(Proportions regular) {
        if (!regular.knowsCapHeight()) return 1f;
        float capHeight = Math.max(LEAST_CAP_HEIGHT, Math.min(MOST_CAP_HEIGHT, regular.capHeight()));
        return GAME_CAP_HEIGHT / SIZE_WITH_THE_CAP_HEIGHT_OF_THE_GAME / capHeight;
    }

    private static float strokeChange(int weight, Proportions styled) {
        if (weight < 0) return weight / 100f * THINNEST_CUT_OF_HAIR * styled.hair;
        float mostGrowth = Math.max(LEAST_GROWTH, Math.min(MOST_GROWTH, (STEM_THAT_CLOSES_THE_LETTERS - styled.stem) / 2f));
        return weight / 100f * mostGrowth;
    }

    // Without smooth edges a stroke that is thinner than a font pixel comes and goes with its place on the pixel grid.
    private static float thickening(int smoothing, float hair) {
        return Math.max(0f, ((1f - smoothing / 100f) * SOLID_STROKE - hair) / 2f);
    }

    // The ink of a mark that starts left of the pen is where the font wants it, on the character before, and some of these marks (vowel
    // signs of India) also move the pen. A mark to the right of the pen has a cell of its own, and goes back by that cell.
    static Role roleOfMark(Measures regular) {
        return regular.left >= 0f ? Role.MARK_IN_ITS_OWN_CELL : Role.MARK;
    }

    Placement place(Measures measures, Role role) {
        float ownAdvance = measures.advance * em * widthScale, addedAdvance = 2f * outset + spacing;
        boolean movesThePen = measures.advance > 0f && role != Role.MARK_IN_ITS_OWN_CELL;
        // A mark and its character get the added advance once.
        float exactAdvance = role == Role.LETTER ? ownAdvance + addedAdvance : ownAdvance;
        float back = role == Role.LETTER ? 0f : role == Role.MARK ? addedAdvance : addedAdvance + ownAdvance;
        if (!measures.hasOutline()) return new Placement(movesThePen ? Math.max(0, Math.round(exactAdvance)) : 0, 0, 0, 0, 0, null);
        float riseOfTop = rows.rise(-measures.top), riseOfBottom = rows.rise(-measures.bottom);
        float leanOfLeftEdge = Math.min(shear * riseOfTop, shear * riseOfBottom), leanSpan = Math.abs(shear) * (riseOfTop - riseOfBottom);
        float outlineWidth = (measures.right - measures.left) * em * widthScale, addedWidth = leanSpan + 2f * outset;
        float inkLeft = measures.left * em * widthScale - back + leanOfLeftEdge;
        Cell cell = new Cell(inkLeft, outlineWidth + addedWidth, outlineWidth <= mostStem);
        if (movesThePen) cell.fit(exactAdvance, spacing);
        float stretch = Math.max(LEAST_STRETCH, Math.min(MOST_STRETCH, (cell.width - addedWidth) / outlineWidth));
        int top = (int) Math.floor(-riseOfTop - outset + ROUNDING_SLACK), bottom = (int) Math.ceil(-riseOfBottom + outset - ROUNDING_SLACK);
        int width = Math.max(1, (int) Math.ceil(outlineWidth * stretch + addedWidth - ROUNDING_SLACK)), height = Math.max(1, bottom - top);
        if (width > MAX_PICTURE_SIDE || height > MAX_PICTURE_SIDE) return null;
        float xScale = em * widthScale * stretch;
        return new Placement(cell.advance, cell.left, top, width, height,
                new Projection(xScale, outset - measures.left * xScale - leanOfLeftEdge, shear, -top, rows));
    }

    Outline inPicture(Outline inEms, Placement placement) {
        Outline fitted = Snap.fitted(inEms.projected(placement.projection), outset, hardness, leastSideOfAStem, mostStem);
        return outset > 0f ? fitted.grown(outset) : fitted;
    }

    float cut() {
        return Math.max(0f, -outset);
    }
}
