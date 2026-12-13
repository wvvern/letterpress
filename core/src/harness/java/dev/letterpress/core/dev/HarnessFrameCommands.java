package dev.letterpress.core.dev;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

final class HarnessFrameCommands {
    private static final class KeptFrame {
        private final FrameRegion region;
        private final int width, height;
        private final int[] pixels;

        KeptFrame(FrameRegion region, int width, int height, int[] argb) {
            this.region = region;
            this.width = width;
            this.height = height;
            this.pixels = region.cut(argb, width, height);
        }

        String compareLine(String verb, String name, boolean wantChange, int laterWidth, int laterHeight, int[] laterArgb) {
            if (laterWidth != width || laterHeight != height) {
                return HarnessLog.FAIL_PREFIX + String.format(Locale.ROOT, "%s %s: the frame size changed from %d x %d to %d x %d", verb, name,
                        width, height, laterWidth, laterHeight);
            }
            return FrameChange.line(verb, name, FrameChange.share(pixels, region.cut(laterArgb, laterWidth, laterHeight)), wantChange);
        }
    }

    private final HarnessHost host;
    private final File dir;
    private final ExecutorService pngWriter = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "letterpress-screenshot");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicInteger framesWithoutResult = new AtomicInteger();
    private CompletableFuture<KeptFrame> kept;

    HarnessFrameCommands(HarnessHost host, File dir) {
        this.host = host;
        this.dir = dir;
    }

    int framesWithoutResult() {
        return framesWithoutResult.get();
    }

    void screenshot(String name) {
        String file = name.endsWith(".png") ? name : name + ".png";
        if (file.equals(".png")) throw new IllegalArgumentException("screenshot <name>");
        awaitFrame((width, height, argb) -> pngWriter.execute(() -> {
            try {
                Png.saveRgb(argb, width, height, new File(dir, file));
                HarnessLog.log("saved " + file);
            } catch (IOException e) {
                HarnessLog.fail("cannot save " + file + ": " + e);
            } finally {
                framesWithoutResult.decrementAndGet();
            }
        }));
    }

    void keep(FrameRegion region) {
        CompletableFuture<KeptFrame> frame = new CompletableFuture<>();
        kept = frame;
        host.framePixels((width, height, argb) -> frame.complete(new KeptFrame(region, width, height, argb)));
    }

    void compare(String verb, String name, boolean wantChange) {
        if (name.isEmpty()) throw new IllegalArgumentException(verb + " <name>");
        KeptFrame before = kept == null ? null : kept.getNow(null);
        if (before == null) {
            HarnessLog.fail(verb + " " + name + (kept == null ? ": no keepframe before it" : ": the keepframe before it has no frame yet"));
            return;
        }
        awaitFrame((width, height, argb) -> {
            try {
                HarnessLog.log(before.compareLine(verb, name, wantChange, width, height, argb));
            } finally {
                framesWithoutResult.decrementAndGet();
            }
        });
    }

    private void awaitFrame(Harness.FramePixels result) {
        framesWithoutResult.incrementAndGet();
        try {
            host.framePixels(result);
        } catch (RuntimeException noFrame) {
            framesWithoutResult.decrementAndGet();
            throw noFrame;
        }
    }
}
