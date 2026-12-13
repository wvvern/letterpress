package dev.letterpress.core.text;

final class BarRun {
    private static final float STRIKETHROUGH_TOP = 3f, UNDERLINE_TOP = 8f, HEIGHT = 1f, UNDERLINE_OVERHANG = 1f;

    private final LegacyText.Host host;
    private final float y;
    private int bars, argb;
    private float start, shift;

    BarRun(LegacyText.Host host, float y) {
        this.host = host;
        this.y = y;
    }

    void cover(float pen, int bars, int argb, float shift) {
        if (bars == this.bars && argb == this.argb && shift == this.shift) return;
        end(pen);
        this.bars = bars;
        this.argb = argb;
        this.shift = shift;
        start = pen;
    }

    void end(float pen) {
        if (bars == 0 || pen <= start) return;
        if ((bars & LegacyText.STRIKETHROUGH) != 0) bar(start, pen, STRIKETHROUGH_TOP);
        if ((bars & LegacyText.UNDERLINE) != 0) bar(start - UNDERLINE_OVERHANG, pen, UNDERLINE_TOP);
    }

    private void bar(float x0, float x1, float top) {
        host.bar(x0 + shift, y + top + shift, x1 + shift, y + top + HEIGHT + shift, argb);
    }
}
