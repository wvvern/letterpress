package dev.letterpress.core.font;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

final class FakeFace implements Face {
    private final int[] firstAndLastOfEachRange;
    /** In the font, but without a shape, as the letters of a font of color pictures are. */
    final Set<Integer> blank = new TreeSet<Integer>(Collections.singleton((int) ' '));
    float advance = 0.5f, left = 0.05f, top = -0.7f, right = 0.45f, bottom = 0f;
    float shiftOfItalic, thinnestCoveredHeight;
    int coverage = 255, lostToACut, coverageOfOddPixels = -1;
    volatile boolean failsToMeasure, failsToCover, refusesToCut;
    volatile Runnable beforeEachMeasure = () -> {};
    final AtomicInteger measured = new AtomicInteger();
    final Set<Integer> stylesCovered = Collections.synchronizedSet(new TreeSet<Integer>());

    FakeFace(int... firstAndLastOfEachRange) {
        this.firstAndLastOfEachRange = firstAndLastOfEachRange;
    }

    @Override
    public boolean has(int codePoint) {
        for (int i = 0; i < firstAndLastOfEachRange.length; i += 2) {
            if (codePoint >= firstAndLastOfEachRange[i] && codePoint <= firstAndLastOfEachRange[i + 1]) return true;
        }
        return false;
    }

    @Override
    public Measures measure(int codePoint, int style) {
        if (failsToMeasure) throw new IllegalStateException("cannot measure");
        if (!has(codePoint)) return null;
        beforeEachMeasure.run();
        measured.incrementAndGet();
        float shift = (style & GlyphSet.ITALIC) == 0 ? 0f : shiftOfItalic;
        return blank.contains(codePoint) ? new Measures(advance, 0f, 0f, 0f, 0f) : new Measures(advance, left + shift, top, right + shift, bottom);
    }

    @Override
    public Outline outline(int codePoint, int style) {
        if (failsToCover) throw new IllegalStateException("cannot draw");
        if (!has(codePoint) || blank.contains(codePoint)) return null;
        stylesCovered.add(style);
        return new Outline(new float[] {left, right, right, left}, new float[] {top, top, bottom, bottom}, new int[] {4});
    }

    @Override
    public Outline line(String text) {
        Outline.Builder letters = new Outline.Builder();
        float pen = 0f;
        for (int cp : text.codePoints().toArray()) {
            Outline letter = outline(cp, GlyphSet.REGULAR);
            for (int i = 0; letter != null && i < letter.x.length; i++) letters.add(pen + letter.x[i], letter.y[i]);
            letters.close();
            pen += advance;
        }
        return letters.build();
    }

    @Override
    public byte[] cover(Outline outline, float cut, int width, int height) {
        if (failsToCover) throw new IllegalStateException("cannot draw");
        if (refusesToCut && cut > 0f) return null;
        byte[] out = new byte[width * height];
        if (heightOf(outline) < thinnestCoveredHeight) return out;
        Arrays.fill(out, (byte) (cut > 0f ? coverage - lostToACut : coverage));
        for (int i = 1; i < out.length && coverageOfOddPixels >= 0; i += 2) out[i] = (byte) coverageOfOddPixels;
        return out;
    }

    private static float heightOf(Outline outline) {
        float least = Float.POSITIVE_INFINITY, most = Float.NEGATIVE_INFINITY;
        for (float y : outline.y) {
            least = Math.min(least, y);
            most = Math.max(most, y);
        }
        return most - least;
    }
}
