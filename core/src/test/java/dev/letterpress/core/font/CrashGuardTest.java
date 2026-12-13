package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrashGuardTest {
    @TempDir File dir;
    private long nanoTime;

    private File file() {
        return new File(dir, CrashGuard.FILE);
    }

    private CrashGuard guard() {
        return new CrashGuard(dir, new TestPlatform(dir), () -> nanoTime);
    }

    private String content() throws IOException {
        return new String(Files.readAllBytes(file().toPath()), StandardCharsets.UTF_8);
    }

    @Test
    void noFileMeansTheLastRunEndedWell() {
        assertNull(guard().takeCrashed());
        assertFalse(file().exists());
    }

    @Test
    void theFileNamesTheFontOnlyWhileItLoads() throws IOException {
        CrashGuard guard = guard();
        guard.begin("Bad Font.ttf");
        assertEquals("Bad Font.ttf\n", content());
        guard.end();
        assertFalse(file().exists());
        guard.end();
        guard.begin("Inter");
        assertEquals("Inter\n", content(), "the font before it is open and no longer named");
        guard.end();
        assertFalse(file().exists());
    }

    @Test
    void aNameIsOneLine() throws IOException {
        guard().begin("Evil\nInter\r");
        assertEquals("Evil Inter \n", content());
        assertEquals("Evil Inter", guard().takeCrashed());
    }

    @Test
    void aFileLeftBehindNamesTheFontOnceAndIsRemoved() {
        guard().begin("Bad Font.ttf");
        assertTrue(file().isFile(), "the game died here");
        CrashGuard next = guard();
        assertFalse(file().exists());
        assertEquals("Bad Font.ttf", next.takeCrashed());
        assertNull(next.takeCrashed(), "handed out once");
        assertNull(guard().takeCrashed(), "the run after that starts clean");
    }

    @Test
    void anOrderlyEndOfTheGameRemovesTheFile() {
        CrashGuard guard = guard();
        guard.begin("Inter");
        nanoTime += CrashGuard.STUCK_AFTER_NANOS - 1;
        guard.gameEnds();
        assertFalse(file().exists());
        assertNull(guard().takeCrashed());
    }

    @Test
    void aFontThatMadeNoProgressForLongWhenTheGameEndsCountsAsStuck() {
        CrashGuard guard = guard();
        guard.begin("Stuck");
        nanoTime += CrashGuard.STUCK_AFTER_NANOS;
        guard.gameEnds();
        assertTrue(file().isFile());
        assertEquals("Stuck", guard().takeCrashed());
    }

    @Test
    void aLargeFontThatStillMakesProgressIsNotStuck() {
        CrashGuard guard = guard();
        guard.begin("Large");
        for (int i = 0; i < 10; i++) {
            nanoTime += CrashGuard.STUCK_AFTER_NANOS / 2;
            guard.progress();
        }
        nanoTime += CrashGuard.STUCK_AFTER_NANOS / 2;
        guard.gameEnds();
        assertFalse(file().exists(), "the game ended in the middle of a long load, which is not the fault of the font");
    }

    @Test
    void theEndOfTheGameWithNoFontLoadingLeavesNoFile() {
        CrashGuard guard = guard();
        guard.begin("Inter");
        guard.end();
        nanoTime += 10 * CrashGuard.STUCK_AFTER_NANOS;
        guard.gameEnds();
        assertFalse(file().exists());
    }

    @Test
    void aFontThatStartsToLoadAfterTheGameEndedLeavesNoFile() {
        CrashGuard guard = guard();
        guard.gameEnds();
        guard.begin("Late");
        assertFalse(file().exists(), "nothing would remove it, and the next run would block the font");
    }

    @Test
    void aFontThatWasStuckAndThenLoadsRemovesTheFile() {
        CrashGuard guard = guard();
        guard.begin("Slow");
        nanoTime += CrashGuard.STUCK_AFTER_NANOS;
        guard.gameEnds();
        assertTrue(file().isFile());
        guard.end();
        assertFalse(file().exists());
    }

    @Test
    void aFileTooLargeForANameCountsAsNone() throws IOException {
        Files.write(file().toPath(), new byte[1 << 17]);
        assertNull(guard().takeCrashed());
        assertFalse(file().exists());
    }

    @Test
    void aFolderThatDoesNotExistYetGetsTheFile() {
        File sub = new File(dir, "letterpress");
        CrashGuard guard = new CrashGuard(sub, new TestPlatform(dir));
        guard.begin("Inter");
        assertTrue(new File(sub, CrashGuard.FILE).isFile());
        guard.end();
    }
}
