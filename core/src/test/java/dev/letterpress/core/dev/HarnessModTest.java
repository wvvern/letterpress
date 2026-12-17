package dev.letterpress.core.dev;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.AfterEach;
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
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class HarnessModTest {
    private static final long LOADER_WAIT_NANOS = 60_000_000_000L;

    @TempDir
    File dir;

    private final Letterpress mod = NoGame.mod();
    private Config configBefore;
    private Harness harness;

    @BeforeEach
    void startHarness() {
        HarnessLog.open(dir);
        configBefore = mod.config();
        harness = new Harness(dir, mod, new FakeHost(), new HookRuns());
    }

    @AfterEach
    void putTheConfigBack() {
        mod.apply(configBefore);
    }

    private void tickWith(String... commands) throws IOException {
        Files.write(new File(dir, "commands.txt").toPath(), Arrays.asList(commands), StandardCharsets.UTF_8);
        harness.tick();
    }

    private void tick(int count) {
        for (int i = 0; i < count; i++) harness.tick();
    }

    private List<String> results() throws IOException {
        List<String> results = Files.readAllLines(new File(dir, "log.txt").toPath(), StandardCharsets.UTF_8);
        results.removeIf(line -> line.startsWith("> "));
        return results;
    }

    private static boolean loaderGetsTo(BooleanSupplier state) throws InterruptedException {
        long deadline = System.nanoTime() + LOADER_WAIT_NANOS;
        while (!state.getAsBoolean() && System.nanoTime() - deadline < 0) Thread.sleep(10);
        return state.getAsBoolean();
    }

    private String aFamilyOfThisMachine() throws InterruptedException {
        assumeTrue(loaderGetsTo(() -> !mod.fonts().scanning()), "the scan of the system fonts takes too long");
        String family = HarnessFontCommands.autoFamily(mod.fonts().catalog());
        assumeTrue(family != null, "this machine has no font");
        return family;
    }

    private boolean firstLayerIs(LayerStatus.State state) {
        List<LayerStatus> status = mod.fonts().status();
        return status.size() == 1 && status.get(0).state == state;
    }

    @Test
    void theFontCommandsChangeTheConfigOfTheMod() throws IOException {
        tickWith("font No Such Font Of This Test", "layer Second", "tune weight 60", "mod off");
        Config changed = mod.config();
        assertEquals(Arrays.asList("No Such Font Of This Test", "Second"), Arrays.asList(changed.layers.get(0).font, changed.layers.get(1).font));
        assertEquals(Arrays.asList(0, 60), Arrays.asList(changed.layers.get(0).tuning.weight, changed.layers.get(1).tuning.weight));
        assertFalse(changed.enabled);
        tickWith("font none", "mod on", "mod maybe", "tune weight 60");
        assertTrue(mod.config().layers.isEmpty());
        assertTrue(mod.config().enabled);
        assertEquals(Arrays.asList("! on|off, not: maybe", "! tune: the stack has no layer"), results());
    }

    @Test
    void waitfontsHoldsTheNextCommandsUntilTheGameDrawsWhatTheConfigGives() throws IOException {
        tickWith("font none", "waitfonts", "expect noglyphs A", "glyphs A");
        assertEquals(Collections.emptyList(), results());
        tick(HarnessFontCommands.SETTLED_TICKS - 1);
        assertEquals(Arrays.asList("PASS 0 of 1 code points have a glyph", "glyph U+0041: none",
                "glyphs: 0 of 1 code points have a glyph; the game's own fonts draw everything"), results());
    }

    @Test
    void waitfontsFailsAfterItsTicksWhileTheGameDoesNotDrawTheLoadedFont() throws IOException, InterruptedException {
        String family = aFamilyOfThisMachine();
        tickWith("font " + family);
        assumeTrue(loaderGetsTo(() -> firstLayerIs(LayerStatus.State.OK)), "the font of this machine does not load");
        tickWith("waitfonts 3", "expect glyphs A");
        tick(2);
        assertEquals(Collections.emptyList(), results());
        tick(1);
        List<String> results = results();
        assertEquals("! waitfonts: the fonts did not load in 3 ticks", results.get(0));
        assertTrue(results.get(1).endsWith("; 1 layers, mod on"), results.get(1));
        assertTrue(results.get(2).startsWith("fonts: layer 1 \"" + family + "\": OK "), results.get(2));
        assertEquals(Arrays.asList("fonts: the game draws with its own fonts", "! 0 of 1 code points have a glyph, expected all"),
                results.subList(3, results.size()));
    }

    @Test
    void fontAutoTakesAFamilyOfTheCatalogOnceTheScanEnded() throws IOException, InterruptedException {
        String family = aFamilyOfThisMachine();
        tickWith("font auto", "fonts");
        assertEquals(Collections.singletonList(family), Collections.singletonList(mod.config().layers.get(0).font));
        assertEquals("font auto: " + family, results().get(0));
    }
}
