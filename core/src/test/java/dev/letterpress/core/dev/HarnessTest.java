package dev.letterpress.core.dev;

import dev.letterpress.core.Letterpress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HarnessTest {
    private static final Letterpress NO_MOD = null;
    private static final long SCREENSHOT_WAIT_NANOS = 10_000_000_000L;

    @TempDir
    File dir;

    private final FakeHost host = new FakeHost();
    private final HookRuns hookRuns = new HookRuns();
    private Harness harness;

    @BeforeEach
    void startHarness() {
        HarnessLog.open(dir);
        harness = new Harness(dir, NO_MOD, host, hookRuns);
    }

    private void tickWith(String... commands) throws IOException {
        Files.write(new File(dir, "commands.txt").toPath(), Arrays.asList(commands), StandardCharsets.UTF_8);
        harness.tick();
    }

    private void tick(int count) {
        for (int i = 0; i < count; i++) harness.tick();
    }

    private List<String> log() throws IOException {
        File log = new File(dir, "log.txt");
        return log.isFile() ? Files.readAllLines(log.toPath(), StandardCharsets.UTF_8) : Collections.<String>emptyList();
    }

    private List<String> results() throws IOException {
        List<String> results = log();
        results.removeIf(line -> line.startsWith("> "));
        return results;
    }

    @Test
    void theCommandFileIsTakenAndItsLinesRunInOrder() throws IOException {
        tickWith("world Test", "# a note", "waitworld", "hud off", "fnt");
        assertFalse(new File(dir, "commands.txt").exists());
        assertEquals(Arrays.asList("world Test", "# a note", "waitworld", "hud off", "fnt"),
                Files.readAllLines(new File(dir, "commands.taken").toPath(), StandardCharsets.UTF_8));
        assertEquals(Collections.singletonList("world Test"), host.calls);
        host.inWorld = true;
        tick(1);
        assertEquals(Arrays.asList("world Test", "hud false"), host.calls);
        assertEquals(Arrays.asList("> world Test", "> waitworld", "> hud off", "> fnt", "! unknown command: fnt"), log());
    }

    @Test
    void noCommandRunsWhileTheGameLoads() throws IOException {
        host.loading = true;
        tickWith("run say hello");
        tick(3);
        assertEquals(Collections.emptyList(), host.calls);
        host.loading = false;
        tick(1);
        assertEquals(Collections.singletonList("run say hello"), host.calls);
    }

    @Test
    void aHeldControlKeyGoesWithTheKeysAfterIt() throws IOException {
        tickWith("keydown LEFT_CONTROL", "key A", "keyup LEFT_CONTROL", "type a!", "key NO_SUCH_KEY");
        assertEquals(Arrays.asList(
                "key.keyboard.left.control down with ctrl", "key.keyboard.a down with ctrl", "key.keyboard.a up with ctrl",
                "key.keyboard.left.control up", "key.keyboard.a down", "character a", "key.keyboard.a up", "character !"),
                host.calls);
        assertEquals(Collections.singletonList("! unknown key: NO_SUCH_KEY"), results());
    }

    @Test
    void mouseVerbsPressAndReleaseAtGuiPositions() throws IOException {
        tickWith("mousedown 10 20", "mouseup 10 20", "mousedown 10", "mouseup x y");
        assertEquals(Arrays.asList("mouse 10,20 down", "mouse 10,20 up"), host.calls);
        assertEquals(Arrays.asList("! mousedown|mouseup <gui x> <gui y>", "! java.lang.NumberFormatException: For input string: \"x\""),
                results());
    }

    @Test
    void charactersThatTheWindowDropsFailTheTyping() throws IOException {
        host.dropsCharacters = true;
        tickWith("type ab");
        assertEquals(Collections.singletonList("! the window dropped 2 of 2 typed characters"), results());
    }

    @Test
    void expectNeedsTheTextOfTheGlyphs() throws IOException {
        tickWith("expect", "expect glyphs");
        assertEquals(Arrays.asList("! expect glyphs <text>|noglyphs <text>", "! expect glyphs <text>|noglyphs <text>"), results());
    }

    @Test
    void aScreenshotIsSavedUnderItsNameOffTheGameThread() throws IOException, InterruptedException {
        tickWith("screenshot");
        assertEquals(Collections.singletonList("! screenshot <name>"), results());
        tickWith("screenshot title");
        long deadline = System.nanoTime() + SCREENSHOT_WAIT_NANOS;
        while (results().size() < 2 && System.nanoTime() - deadline < 0) Thread.sleep(5);
        assertEquals(Arrays.asList("! screenshot <name>", "saved title.png"), results());
        assertTrue(new File(dir, "title.png").isFile());
        tickWith("quit");
        assertTrue(host.quit, "a saved screenshot does not hold quit");
    }

    @Test
    void framesThatHoldStillAreTheSameAndOtherColorsAreAChange() throws IOException {
        tickWith("framesame early", "keepframe", "framesame still", "framechanged still");
        host.frameColor = 0xFFFFFFFF;
        tickWith("framechanged lit", "framesame lit", "framechanged");
        assertEquals(Arrays.asList(
                "! framesame early: no keepframe before it",
                "framesame still: 0.00% of the pixels changed (limit 0.50%)",
                "! framechanged still: 0.00% of the pixels changed (limit 0.50%): the frame did not change",
                "framechanged lit: 100.00% of the pixels changed (limit 0.50%)",
                "! framesame lit: 100.00% of the pixels changed (limit 0.50%): the frame changed",
                "! framechanged <name>"), results());
    }

    @Test
    void aCompareFailsWhileTheFrameOfTheLastKeepframeIsNotThere() throws IOException {
        host.holdsFrames = true;
        tickWith("keepframe");
        host.giveHeldFrame();
        tickWith("keepframe 0 0 50 50", "framesame early");
        assertEquals(Collections.singletonList("! framesame early: the keepframe before it has no frame yet"), results());
    }

    @Test
    void aCompareOfFramesOfTwoSizesFails() throws IOException {
        tickWith("keepframe");
        host.frameWidth = 8;
        tickWith("framechanged resized", "framesame resized");
        assertEquals(Arrays.asList("! framechanged resized: the frame size changed from 4 x 4 to 8 x 4",
                "! framesame resized: the frame size changed from 4 x 4 to 8 x 4"), results());
    }

    @Test
    void quitWaitsForTheResultOfACompare() throws IOException {
        tickWith("keepframe");
        host.holdsFrames = true;
        tickWith("framesame still", "quit");
        tick(5);
        assertFalse(host.quit);
        host.giveHeldFrame();
        tick(1);
        assertTrue(host.quit);
        assertEquals(Arrays.asList("> keepframe", "> framesame still", "> quit", "framesame still: 0.00% of the pixels changed (limit 0.50%)"),
                log());
    }

    @Test
    void quitFailsForAFrameThatNeverComes() throws IOException {
        host.holdsFrames = true;
        tickWith("screenshot lost", "quit");
        tick(Harness.QUIT_TICKS - 1);
        assertFalse(host.quit);
        tick(1);
        assertTrue(host.quit);
        assertEquals(Collections.singletonList("! quit: 1 screenshots or frame compares still have no result"), results());
    }

    @Test
    void aFrameRequestThatThrowsFailsItsCommandAndDoesNotHoldQuit() throws IOException {
        tickWith("keepframe");
        host.throwsForFrames = true;
        tickWith("framesame thrown", "screenshot thrown", "quit");
        assertTrue(host.quit);
        assertEquals(Arrays.asList("! java.lang.IllegalStateException: no frame", "! java.lang.IllegalStateException: no frame"), results());
    }

    @Test
    void hooksLogsTheCounters() throws IOException {
        hookRuns.count("select");
        tickWith("hooks");
        assertEquals(Collections.singletonList("hooks: select=1"), results());
    }
}
