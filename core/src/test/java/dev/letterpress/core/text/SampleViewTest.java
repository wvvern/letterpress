package dev.letterpress.core.text;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class SampleViewTest {
    private static final long WAIT_MILLIS = 10_000;

    private final SampleView view = new SampleView();
    private final FakeGlyphs glyphs = new FakeGlyphs();
    private Thread asking = Thread.currentThread();

    private Sample show(int scale) { return show(glyphs, scale); }

    private Sample show(GlyphSet glyphs, int scale) {
        return view.show(glyphs, text -> {
            assertSame(asking, Thread.currentThread(), "the game knows its font on one thread only");
            return 6f;
        }, null, 200 * scale, 50 * scale, scale);
    }

    private Sample await(GlyphSet glyphs, int scale, Sample before) throws InterruptedException {
        long end = System.currentTimeMillis() + WAIT_MILLIS;
        Sample sample = show(glyphs, scale);
        while (sample == before && System.currentTimeMillis() < end) {
            Thread.sleep(2);
            sample = show(glyphs, scale);
        }
        return sample;
    }

    /** Fonts that load only when the test lets them, so a sample cannot be ready before the test looks. */
    private static final class Held implements GlyphSet {
        private final GlyphSet glyphs = new FakeGlyphs();
        private final CountDownLatch loaded = new CountDownLatch(1);

        void load() { loaded.countDown(); }

        private void waitToLoad() {
            try {
                loaded.await(WAIT_MILLIS, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @Override public Glyph glyph(int codePoint, int style) { waitToLoad(); return glyphs.glyph(codePoint, style); }
        @Override public int[] sampleCodePoints() { waitToLoad(); return glyphs.sampleCodePoints(); }
        @Override public GlyphSet at(float deviceScale) { throw new UnsupportedOperationException(); }
    }

    @Test
    void theNewestSampleComesAndStaysTheSame() throws InterruptedException {
        Held loading = new Held();
        assertNull(show(loading, 1));
        loading.load();
        Sample first = await(loading, 1, null);
        assertNotNull(first);
        assertSame(first, show(loading, 1));
        assertSame(first, view.last(200, 50, 1));
        Held other = new Held();
        assertSame(first, show(other, 1), "the last one stays until the next one is there");
        other.load();
        Sample second = await(other, 1, first);
        assertNotSame(first, second);
        assertSame(second, show(other, 1));
    }

    @Test
    void oneOfAnotherSizeIsThereAtOnce() throws InterruptedException {
        show(1);
        for (int scale : new int[] {2, 4, 1, 3, 2}) {
            Sample sample = show(scale);
            assertEquals(200 * scale, sample.width);
            Thread.sleep(20);
            assertSame(sample, show(scale), "an older request never takes its place");
        }
    }

    @Test
    void whileFontsLoadItFollowsTheSizeToo() throws InterruptedException {
        assertNull(view.last(200, 50, 1));
        await(glyphs, 1, null);
        assertEquals(400, view.last(400, 100, 2).width);
    }
}
