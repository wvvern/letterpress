package dev.letterpress.core.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class SampleViewTest {
    private static final long WAIT_MILLIS = 10_000;

    private final SampleView view = new SampleView();
    private final FakeGlyphs glyphs = new FakeGlyphs();
    private Thread asking = Thread.currentThread();

    private Sample show(int scale) {
        return view.show(glyphs, text -> {
            assertSame(asking, Thread.currentThread(), "the game knows its font on one thread only");
            return 6f;
        }, Sample.lines(null), 200 * scale, 50 * scale, scale, 9f);
    }

    @Test
    void theNewestSampleComesAndStaysTheSame() throws InterruptedException {
        assertNull(view.last());
        assertNull(show(1));
        for (int scale = 2; scale <= 4; scale++) show(scale);
        long end = System.currentTimeMillis() + WAIT_MILLIS;
        Sample sample = show(4);
        while ((sample == null || sample.width != 800) && System.currentTimeMillis() < end) {
            Thread.sleep(2);
            sample = show(4);
        }
        assertNotNull(sample);
        assertEquals(800, sample.width);
        assertSame(sample, show(4));
        assertSame(sample, view.last());
    }
}
