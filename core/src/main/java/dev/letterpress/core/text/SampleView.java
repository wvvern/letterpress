package dev.letterpress.core.text;

import dev.letterpress.core.font.GlyphSet;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Draws samples on a thread of its own, because the letters of one take some milliseconds. Of several requests only the newest counts. */
public final class SampleView {
    private static final String THREAD_NAME = "Letterpress sample";
    private static final int SECONDS_TO_LIVE = 5;

    private static final class Request {
        final GlyphSet glyphs;
        final List<String> lines;
        final int width, height, scale;
        final float size;

        Request(GlyphSet glyphs, List<String> lines, int width, int height, int scale, float size) {
            this.glyphs = glyphs;
            this.lines = lines;
            this.width = width;
            this.height = height;
            this.scale = scale;
            this.size = size;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Request)) return false;
            Request r = (Request) o;
            return glyphs == r.glyphs && lines.equals(r.lines) && width == r.width && height == r.height && scale == r.scale && size == r.size;
        }

        @Override
        public int hashCode() {
            return Objects.hash(System.identityHashCode(glyphs), lines, width, height, scale, size);
        }
    }

    private final ThreadPoolExecutor drawer = new ThreadPoolExecutor(1, 1, SECONDS_TO_LIVE, TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(1), SampleView::thread, new ThreadPoolExecutor.DiscardOldestPolicy());
    private Request asked;
    private volatile Sample ready;

    public SampleView() {
        drawer.allowCoreThreadTimeOut(true);
    }

    private static Thread thread(Runnable work) {
        Thread thread = new Thread(work, THREAD_NAME);
        thread.setDaemon(true);
        return thread;
    }

    /** The newest sample that is ready, or null before the first one. See {@link Sample#draw}. Call it on the client thread. */
    public Sample show(GlyphSet glyphs, Sample.GameFont game, List<String> lines, int width, int height, int scale, float size) {
        Request wanted = new Request(glyphs, lines, width, height, scale, size);
        if (!wanted.equals(asked)) {
            asked = wanted;
            Map<String, Float> widths = new HashMap<String, Float>();
            for (char c : String.join("", lines).toCharArray()) widths.computeIfAbsent(String.valueOf(c), game::width);
            drawer.execute(() -> ready = Sample.draw(glyphs, widths::get, lines, width, height, scale, size));
        }
        return ready;
    }

    /** The last sample, while the fonts for the next one load. */
    public Sample last() {
        return ready;
    }
}
