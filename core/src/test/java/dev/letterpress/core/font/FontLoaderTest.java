package dev.letterpress.core.font;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FontLoaderTest {
    private static final int CODE_POINTS = 0x5200;
    private static final long NANOS_OF_A_MEASURE = CrashGuard.STUCK_AFTER_NANOS / 1000;

    @TempDir File dir;
    private long nanoTime;
    private Boolean blamedWhenTheGameEnded;

    @Test
    void aFontThatTakesLongToLoadTellsTheGuardThatItIsNotStuck() {
        TestPlatform platform = new TestPlatform(dir);
        CrashGuard guard = new CrashGuard(dir, platform, () -> nanoTime);
        File guardFile = new File(dir, CrashGuard.FILE);
        FakeFace large = new FakeFace(0x4E00, 0x4E00 + CODE_POINTS - 1);
        large.beforeEachMeasure = () -> {
            nanoTime += NANOS_OF_A_MEASURE;
            boolean last = large.measured.get() == CODE_POINTS - 1;
            if (!last) return;
            guard.gameEnds();
            blamedWhenTheGameEnded = guardFile.exists();
        };
        FontLoader loader = new FontLoader(platform, new FakeBackend().font("Large", large), guard);
        loader.scan();
        FontLoader.Loaded loaded = loader.load(Config.defaults().withLayers(Collections.singletonList(new Layer("Large"))));
        assertEquals(LayerStatus.State.OK, loaded.status.get(0).state);
        assertTrue(nanoTime > 10 * CrashGuard.STUCK_AFTER_NANOS, "the load took many times as long as a font may make no progress");
        assertEquals(Boolean.FALSE, blamedWhenTheGameEnded, "the game ended while the font still loaded");
    }
}
