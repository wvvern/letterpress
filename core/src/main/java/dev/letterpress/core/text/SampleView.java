package dev.letterpress.core.text;

import dev.letterpress.core.font.GlyphSet;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Draws samples on a thread of its own, because the letters of one take some milliseconds. Of several requests only the newest counts. One of
 * another size is drawn at once, because the last one does not fit in its box.
 */
public final class SampleView {
    private static final String THREAD_NAME = "Letterpress sample";
    private static final int SECONDS_TO_LIVE = 5;

    private static final class Request {
        final GlyphSet glyphs;
        final String other;
        final int width, height, scale;
        Map<String, Float> widths;

        Request(GlyphSet glyphs, String other, int width, int height, int scale) {
            this.glyphs = glyphs;
            this.other = other;
            this.width = width;
            this.height = height;
            this.scale = scale;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Request)) return false;
            Request r = (Request) o;
            return glyphs == r.glyphs && Objects.equals(other, r.other) && width == r.width && height == r.height && scale == r.scale;
        }

        @Override
        public int hashCode() {
            return Objects.hash(System.identityHashCode(glyphs), other, width, height, scale);
        }
    }

    private final ThreadPoolExecutor drawer = new ThreadPoolExecutor(1, 1, SECONDS_TO_LIVE, TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(1), SampleView::thread, new ThreadPoolExecutor.DiscardOldestPolicy());
    private Request asked;
    private Sample ready;
    /** Counts the requests, so that an older one that takes longer does not replace a newer one. */
    private int requests, shown;

    public SampleView() {
        drawer.allowCoreThreadTimeOut(true);
    }

    private static Thread thread(Runnable work) {
        Thread thread = new Thread(work, THREAD_NAME);
        thread.setDaemon(true);
        return thread;
    }

    /** The newest sample that is ready, or null before the first one. See {@link Sample#draw}. Call it on the client thread. */
    public Sample show(GlyphSet glyphs, Sample.GameFont game, String other, int width, int height, int scale) {
        Request wanted = new Request(glyphs, other, width, height, scale);
        if (!wanted.equals(asked)) {
            wanted.widths = new HashMap<String, Float>();
            for (char c : String.join("", GameScene.texts(other)).toCharArray()) wanted.widths.computeIfAbsent(String.valueOf(c), game::width);
            ask(wanted);
        }
        return ready();
    }

    /** The last sample in this size, while the fonts for the next one load. Null before the first one. */
    public Sample last(int width, int height, int scale) {
        if (asked != null && (asked.width != width || asked.height != height)) {
            Request again = new Request(asked.glyphs, asked.other, width, height, scale);
            again.widths = asked.widths;
            ask(again);
        }
        return ready();
    }

    private void ask(Request wanted) {
        Request before = asked;
        asked = wanted;
        int number = ++requests;
        if (before == null || before.width == wanted.width && before.height == wanted.height) drawer.execute(() -> keep(number, draw(wanted)));
        else keep(number, draw(wanted));
    }

    private static Sample draw(Request r) { return Sample.draw(r.glyphs, r.widths::get, r.other, r.width, r.height, r.scale); }

    private synchronized void keep(int number, Sample sample) {
        if (number < shown) return;
        shown = number;
        ready = sample;
    }

    private synchronized Sample ready() { return ready; }
}
