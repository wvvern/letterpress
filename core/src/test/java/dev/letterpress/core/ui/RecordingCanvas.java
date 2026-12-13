package dev.letterpress.core.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class RecordingCanvas implements Canvas {
    static final int LINE = 9;
    private static final int BASELINE = 7;

    static final class Text {
        final String text;
        final int x, y, w;
        private final float em;

        Text(String text, int x, int y, int w, float em) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.w = w;
            this.em = em;
        }

        Rect rect() {
            return new Rect(x, y + BASELINE - Math.round(em * BASELINE / LINE), w, Math.round(em));
        }
    }

    static final class Fill {
        final int x0, y0, x1, y1, argb;

        Fill(int x0, int y0, int x1, int y1, int argb) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.argb = argb;
        }

        boolean covers(int x, int y) {
            return x >= x0 && x < x1 && y >= y0 && y < y1;
        }

        boolean inside(Rect area) {
            return x0 >= area.x && y0 >= area.y && x1 <= area.right() && y1 <= area.bottom();
        }

        @Override
        public String toString() {
            return x0 + "," + y0 + " " + x1 + "," + y1 + " " + Integer.toHexString(argb);
        }
    }

    final int w, h;
    private final int charWidth;
    private final float em;
    final Map<String, int[]> centers = new LinkedHashMap<String, int[]>();
    final List<Text> texts = new ArrayList<Text>();
    final List<Fill> fills = new ArrayList<Fill>();
    final List<String> shadowed = new ArrayList<String>();

    RecordingCanvas(int w, int h) {
        this(w, h, 6);
    }

    RecordingCanvas(int w, int h, int charWidth) {
        this(w, h, charWidth, LINE);
    }

    RecordingCanvas(int w, int h, int charWidth, float em) {
        this.w = w;
        this.h = h;
        this.charWidth = charWidth;
        this.em = em;
    }

    void clear() {
        centers.clear();
        texts.clear();
        fills.clear();
        shadowed.clear();
    }

    int[] find(String label) {
        int[] exact = centers.get(label);
        if (exact != null) return exact;
        for (Map.Entry<String, int[]> e : centers.entrySet()) if (e.getKey().contains(label)) return e.getValue();
        return null;
    }

    boolean filled(int x, int y, int argb) {
        for (Fill fill : fills) if (fill.argb == argb && fill.covers(x, y)) return true;
        return false;
    }

    @Override public int width() { return w; }
    @Override public int height() { return h; }

    @Override
    public void fill(int x0, int y0, int x1, int y1, int argb) {
        assertTrue(x0 >= 0 && y0 >= 0 && x1 <= w && y1 <= h, "fill outside the screen: " + x0 + "," + y0 + " " + x1 + "," + y1);
        fills.add(new Fill(x0, y0, x1, y1, argb));
    }

    @Override
    public void text(String text, int x, int y, int argb, boolean shadow) {
        Text drawn = new Text(text, x, y, textWidth(text), em);
        Rect area = drawn.rect();
        assertTrue(area.x >= 0 && area.right() <= w && area.y >= 0 && area.bottom() <= h, "text outside the screen: " + text + " at " + x + "," + y);
        centers.put(text, new int[]{x + area.w / 2, y + 4});
        texts.add(drawn);
        if (shadow) shadowed.add(text);
    }

    @Override
    public int textWidth(String text) {
        int shown = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\u00a7') i++;
            else shown++;
        }
        return shown * charWidth;
    }
}
