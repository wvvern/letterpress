package dev.letterpress.core;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.ConfigCodec;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.core.font.LayerStatus;
import dev.letterpress.core.text.Sample;
import dev.letterpress.settingsui.internal.page.History;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class LetterpressTest {
    private static final int TICKS_TO_THE_FILE_CHECK = 20;
    private static final long PATIENCE_MILLIS = 30_000;
    private static final int FONTS_TO_TRY = 10;

    @TempDir
    Path gameConfigDir;
    private Path json, invalidCopy;
    private RecordingPlatform platform;
    private Letterpress mod;

    @BeforeEach
    void locateFiles() {
        json = gameConfigDir.resolve("letterpress").resolve("config.json");
        invalidCopy = gameConfigDir.resolve("letterpress").resolve("config.invalid.json");
        platform = new RecordingPlatform(gameConfigDir.toFile());
    }

    // The loader thread writes its guard file into the folder, which JUnit can delete only once that thread rests.
    @AfterEach
    void stopLoader() {
        platform.releaseLoader();
        if (mod == null) return;
        await(this::loaderRests);
        mod.fonts().close();
    }

    private Letterpress start() {
        mod = new Letterpress(platform);
        return mod;
    }

    private boolean loaderRests() {
        if (mod.fonts().scanning()) return false;
        for (LayerStatus status : mod.fonts().status()) if (status.state == LayerStatus.State.LOADING) return false;
        return true;
    }

    private static void await(BooleanSupplier condition) {
        long end = System.currentTimeMillis() + PATIENCE_MILLIS;
        while (!condition.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < end, "waited too long");
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private void tick(int count) {
        for (int i = 0; i < count; i++) mod.clientTick(false);
    }

    private Config onDisk() throws IOException {
        return ConfigCodec.decode(new String(Files.readAllBytes(json), StandardCharsets.UTF_8), ignored -> {});
    }

    private void writeAsAnotherProgram(String text) throws IOException {
        FileTime before = Files.getLastModifiedTime(json);
        Files.write(json, text.getBytes(StandardCharsets.UTF_8));
        Files.setLastModifiedTime(json, FileTime.fromMillis(before.toMillis() + 5000));
    }

    private Config showAnyFontOfThisMachine() {
        await(() -> !mod.fonts().scanning());
        List<String> families = mod.fonts().catalog().families();
        for (String family : families.subList(0, Math.min(FONTS_TO_TRY, families.size()))) {
            mod.apply(Config.defaults().withLayers(Collections.singletonList(new Layer(family))));
            await(this::loaderRests);
            tick(1);
            if (mod.shownGlyphs() != null) return mod.config();
        }
        assumeTrue(false, "this machine has no font that loads");
        return null;
    }

    private void holdTheNextFonts() throws InterruptedException {
        platform.holdLoaderAtItsNextLog();
        mod.fonts().rescan();
        assertTrue(platform.loaderIsHeldWithin(PATIENCE_MILLIS), "the loader logged nothing after its scan");
    }

    private GlyphSet firstGlyphsShown() {
        await(() -> {
            tick(1);
            return mod.shownGlyphs() != null;
        });
        return mod.shownGlyphs();
    }

    private GlyphSet glyphsOfTheLoadedFonts() {
        await(this::loaderRests);
        tick(1);
        return mod.shownGlyphs();
    }

    private static Config withSize(Config config, float size) {
        return config.withLayer(0, config.layers.get(0).withTuning(Tuning.DEFAULT.withSize(size)));
    }

    @Test
    void theFirstStartWritesTheDefaults() throws IOException {
        start();
        assertEquals(Config.defaults(), mod.config());
        assertEquals(Config.defaults(), onDisk());
        assertNull(mod.shownGlyphs());
    }

    @Test
    void aFontThatWasLoadingWhenTheGameDiedIsBlockedAtTheNextStart() throws IOException {
        Files.createDirectories(json.getParent());
        Files.write(json, ConfigCodec.encode(Config.defaults().withBlocked(Collections.singletonList("Older"))).getBytes(StandardCharsets.UTF_8));
        Files.write(json.resolveSibling("loading.guard"), "Broken Font\n".getBytes(StandardCharsets.UTF_8));
        start();
        assertEquals(Arrays.asList("Older", "Broken Font"), mod.config().blocked);
        assertEquals(mod.config(), onDisk());
        assertTrue(platform.warnings.toString().contains("Broken Font"), platform.warnings.toString());
    }

    @Test
    void anAppliedConfigIsSavedAtOnce() throws IOException {
        start();
        Config next = Config.defaults().withLayers(Collections.singletonList(new Layer("No Such Font Of This Test")));
        mod.apply(next);
        assertEquals(next, mod.config());
        assertEquals(next, onDisk());
    }

    @Test
    void aChangeReachesTheGameInTheNextClientTickAndNotInsideAFrame() {
        start();
        showAnyFontOfThisMachine();
        int refreshes = platform.fontRefreshes;
        GlyphSet shown = mod.shownGlyphs();

        mod.apply(mod.config().withEnabled(false));
        assertSame(shown, mod.shownGlyphs());
        assertEquals(refreshes, platform.fontRefreshes, "a refresh inside a frame closes textures that the frame still draws");
        tick(1);
        assertNull(mod.shownGlyphs());
        assertEquals(refreshes + 1, platform.fontRefreshes);

        mod.apply(mod.config().withEnabled(true));
        assertNull(mod.shownGlyphs());
        tick(1);
        assertSame(shown, mod.shownGlyphs());
        assertEquals(refreshes + 2, platform.fontRefreshes);
        tick(3);
        assertEquals(refreshes + 2, platform.fontRefreshes, "a tick without a change refreshes nothing");
    }

    @Test
    void anotherGuiScaleGivesOtherGlyphs() {
        start();
        showAnyFontOfThisMachine();
        GlyphSet shown = mod.shownGlyphs();
        int refreshes = platform.fontRefreshes;
        platform.guiScale = 3f;
        tick(1);
        assertNotNull(mod.shownGlyphs());
        assertNotSame(shown, mod.shownGlyphs());
        assertEquals(refreshes + 1, platform.fontRefreshes);
    }

    @Test
    void turningTheModOffWithOtherFontsDoesNotWaitForThoseFonts() throws InterruptedException {
        start();
        Config shown = showAnyFontOfThisMachine();
        holdTheNextFonts();
        mod.apply(withSize(shown, 12f).withEnabled(false));
        tick(1);
        assertNull(mod.shownGlyphs());
    }

    @Test
    void turningTheModOnWithOtherFontsNeverShowsTheFontsOfBefore() throws InterruptedException {
        start();
        Config shown = showAnyFontOfThisMachine();
        GlyphSet before = mod.shownGlyphs();
        mod.apply(shown.withEnabled(false));
        tick(1);
        holdTheNextFonts();
        mod.apply(withSize(shown, 12f));
        tick(1);
        assertNull(mod.shownGlyphs());
        platform.releaseLoader();
        assertNotSame(before, firstGlyphsShown());
    }

    @Test
    void turningTheModOnWithOtherFontsNeverShowsFontsThatAnOlderRequestLeftBehind() throws InterruptedException {
        start();
        Config off = showAnyFontOfThisMachine().withEnabled(false);
        mod.apply(off);
        tick(1);
        mod.apply(withSize(off, 12f));
        await(this::loaderRests);
        holdTheNextFonts();
        mod.apply(withSize(off, 14f).withEnabled(true));
        tick(1);
        assertNull(mod.shownGlyphs(), "the fonts of size 12 are loaded, and nobody asked to see them");
        platform.releaseLoader();
        GlyphSet first = firstGlyphsShown();
        assertSame(first, glyphsOfTheLoadedFonts(), "the first glyphs shown are those of the newest fonts");
    }

    @Test
    void turningTheModOnWithoutLayersShowsNoFontsThatAnOlderRequestLeftBehind() throws InterruptedException {
        start();
        Config off = showAnyFontOfThisMachine().withEnabled(false);
        mod.apply(off);
        tick(1);
        mod.apply(withSize(off, 12f));
        await(this::loaderRests);
        holdTheNextFonts();
        mod.apply(Config.defaults());
        tick(1);
        assertNull(mod.shownGlyphs());
        platform.releaseLoader();
        assertNull(glyphsOfTheLoadedFonts());
    }

    @Test
    void otherFontsReplaceTheShownOnesWithoutAGap() {
        start();
        Config shown = showAnyFontOfThisMachine();
        GlyphSet before = mod.shownGlyphs();
        mod.apply(withSize(shown, 12f));
        await(() -> {
            tick(1);
            assertNotNull(mod.shownGlyphs());
            return mod.shownGlyphs() != before;
        });
    }

    @Test
    void blockingTheShownFontTakesItOffTheScreen() {
        start();
        Config shown = showAnyFontOfThisMachine();
        mod.apply(shown.withBlocked(Collections.singletonList(shown.layers.get(0).font)));
        assertNull(glyphsOfTheLoadedFonts());
    }

    @Test
    void givingThePackGlyphsToTheFontsLoadsTheFontsAgain() {
        start();
        Config shown = showAnyFontOfThisMachine();
        GlyphSet before = mod.shownGlyphs();
        mod.apply(shown.withKeepPackGlyphs(false));
        GlyphSet after = glyphsOfTheLoadedFonts();
        assertNotNull(after);
        assertNotSame(before, after);
    }

    @Test
    void anEditOfTheFileIsLoadedAtTheNextCheck() throws IOException {
        start();
        Config edited = Config.defaults().withEnabled(false).withBlocked(Collections.singletonList("Edited"));
        writeAsAnotherProgram(ConfigCodec.encode(edited));
        tick(TICKS_TO_THE_FILE_CHECK - 1);
        assertEquals(Config.defaults(), mod.config());
        tick(1);
        assertEquals(edited, mod.config());
        assertEquals(Collections.singletonList("Letterpress: config file loaded"), platform.messages);
    }

    @Test
    void anAppliedConfigNeverWritesOverAnEditOfTheFileThatIsNotLoadedYet() throws IOException {
        start();
        Config edited = Config.defaults().withBlocked(Collections.singletonList("Edited"));
        writeAsAnotherProgram(ConfigCodec.encode(edited));
        mod.apply(Config.defaults().withEnabled(false));
        assertEquals(edited, mod.config(), "the file wins, and the screen reads it in its next frame");
        assertEquals(edited, onDisk());
        assertEquals(Collections.singletonList("Letterpress: config file loaded"), platform.messages);
    }

    @Test
    void aFileThatAnotherProgramSavedWithoutAChangeDropsNoAppliedConfig() throws IOException {
        start();
        writeAsAnotherProgram(ConfigCodec.encode(Config.defaults()));
        mod.apply(Config.defaults().withEnabled(false));
        assertEquals(Config.defaults().withEnabled(false), mod.config());
        assertEquals(Config.defaults().withEnabled(false), onDisk());
        assertEquals(Collections.emptyList(), platform.messages);
    }

    @Test
    void anAppliedConfigReplacesAnEditThatDoesNotLoadAndKeepsACopyOfIt() throws IOException {
        start();
        writeAsAnotherProgram("{ \"enabled\": fals }");
        mod.apply(Config.defaults().withEnabled(false));
        assertEquals(Config.defaults().withEnabled(false), mod.config());
        assertEquals(Config.defaults().withEnabled(false), onDisk());
        assertEquals("{ \"enabled\": fals }", new String(Files.readAllBytes(invalidCopy), StandardCharsets.UTF_8));
        assertEquals(Collections.singletonList("Letterpress: the config file is not valid, see the log"), platform.messages);
    }

    @Test
    void theSampleShowsTheFontOfALayerAlsoWhileTheModIsOff() {
        start();
        Config shown = showAnyFontOfThisMachine();
        Layer small = shown.layers.get(0), large = new Layer(small.font, Tuning.DEFAULT.withSize(16f).withColor(0xFF0000), null);
        mod.apply(shown.withEnabled(false).withLayers(Arrays.asList(small, large)));
        glyphsOfTheLoadedFonts();
        await(() -> mostGreenInTheSampleOf(0) == 255);
        await(() -> mostGreenInTheSampleOf(1) < 128);
        assertNull(mod.shownGlyphs());
    }

    @Test
    void theSampleOfAFontThatIsNotThereIsTextForTheGame() {
        start();
        mod.apply(Config.defaults().withLayers(Collections.singletonList(new Layer("No Such Font Of This Test"))));
        glyphsOfTheLoadedFonts();
        await(() -> sampleOf(0) != null);
        assertFalse(sampleOf(0).gameTexts.isEmpty());
    }

    @Test
    void theSampleLeavesTheGlyphsOfTheGameAlone() {
        start();
        Config shown = showAnyFontOfThisMachine();
        mod.apply(shown.withLayers(Arrays.asList(new Layer("No Such Font Of This Test"), shown.layers.get(0))));
        glyphsOfTheLoadedFonts();
        int before = platform.fontRefreshes;
        for (int i = 0; i < 10; i++) {
            mod.sample(mod.config().layers.get(i % 2).id, 400, 300, text -> 6f);
            tick(1);
        }
        assertEquals(before, platform.fontRefreshes);
    }

    private Sample sampleOf(int index) {
        return mod.sample(mod.config().layers.get(index).id, 400, 100, text -> 6f);
    }

    private int mostGreenInTheSampleOf(int index) {
        Sample sample = sampleOf(index);
        int most = -1;
        if (sample != null) for (int pixel : sample.argb) if (pixel >>> 24 == 255) most = Math.max(most, pixel >> 8 & 0xFF);
        return most;
    }

    @Test
    void aFileThatIsPutIntoTheFontsFolderIsFoundByItself() throws IOException {
        start();
        await(this::loaderRests);
        Path folder = json.resolveSibling("fonts");
        Files.write(folder.resolve("broken.ttf"), new byte[4096]);
        await(() -> {
            tick(TICKS_TO_THE_FILE_CHECK);
            return mod.fonts().catalog().rejected().containsKey("broken.ttf");
        });
    }

    @Test
    void anEditOfTheFileKeepsTheIdsOfTheLayers() throws IOException {
        start();
        mod.apply(Config.defaults().withLayers(Arrays.asList(new Layer("A"), new Layer("B"))));
        int id = mod.config().layers.get(1).id;
        writeAsAnotherProgram("{ \"layers\": [{ \"font\": \"B\", \"size\": 12 }] }");
        tick(TICKS_TO_THE_FILE_CHECK);
        assertEquals(0, mod.config().indexOf(id));
        assertEquals(12f, mod.config().layers.get(0).tuning.size);
    }

    @Test
    void anEditOfWhatIsNotUnderstoodIsLoadedAndKept() throws IOException {
        start();
        writeAsAnotherProgram("{ \"theme\": 5 }");
        tick(TICKS_TO_THE_FILE_CHECK);
        assertEquals(Collections.singletonList("Letterpress: config file loaded, but not all of it is understood, see the log"), platform.messages);
        mod.apply(mod.config().withEnabled(false));
        tick(3 * TICKS_TO_THE_FILE_CHECK);
        assertTrue(new String(Files.readAllBytes(json), StandardCharsets.UTF_8).contains("\"theme\": 5"));
        assertFalse(onDisk().enabled);
        assertEquals(1, platform.warnings.size(), platform.warnings.toString());
    }

    @Test
    void theToggleKeySaysThatNothingWasSaved() throws IOException {
        start();
        mod.apply(new Config(true, null, true, null, "F7"));
        tick(1);
        Files.delete(json);
        Files.createDirectory(json);
        platform.press("F7");
        tick(1);
        platform.release("F7");
        tick(2 * TICKS_TO_THE_FILE_CHECK);
        assertTrue(mod.unsaved());
        assertEquals(Collections.singletonList("Letterpress off, not saved, see the log"), platform.messages);
        assertEquals(1, platform.warnings.size(), platform.warnings.toString());
        Files.delete(json);
        platform.press("F7");
        tick(1);
        assertFalse(mod.unsaved());
        assertEquals("Letterpress on", platform.messages.get(1));
        assertTrue(onDisk().enabled);
    }

    @Test
    void theToggleKeyBetweenTwoFileChecksTogglesTheEditedFile() throws IOException {
        start();
        Config withToggleKey = new Config(true, null, true, null, "F7");
        mod.apply(withToggleKey);
        tick(3);
        Config edited = withToggleKey.withBlocked(Collections.singletonList("Edited"));
        writeAsAnotherProgram(ConfigCodec.encode(edited));
        platform.press("F7");
        tick(1);
        assertEquals(edited.withEnabled(false), mod.config());
        assertEquals(edited.withEnabled(false), onDisk());
        assertEquals(Arrays.asList("Letterpress: config file loaded", "Letterpress off"), platform.messages);
    }

    @Test
    void theToggleKeyOnTheTickOfTheFileCheckTogglesTheLoadedConfig() throws IOException {
        start();
        Config withToggleKey = new Config(true, null, true, null, "F7");
        mod.apply(withToggleKey);
        Config edited = withToggleKey.withBlocked(Collections.singletonList("Edited"));
        tick(TICKS_TO_THE_FILE_CHECK - 1);
        writeAsAnotherProgram(ConfigCodec.encode(edited));
        platform.press("F7");
        tick(1);
        assertEquals(edited.withEnabled(false), mod.config());
        assertEquals(edited.withEnabled(false), onDisk());
        assertEquals(Arrays.asList("Letterpress: config file loaded", "Letterpress off"), platform.messages);
    }

    @Test
    void anEditThatDoesNotLoadKeepsTheSettingsAndIsCopiedBeforeTheNextSave() throws IOException {
        start();
        writeAsAnotherProgram("{ \"enabled\": fals }");
        tick(TICKS_TO_THE_FILE_CHECK);
        assertEquals(Config.defaults(), mod.config());
        assertEquals(Collections.singletonList("Letterpress: the config file is not valid, see the log"), platform.messages);
        tick(TICKS_TO_THE_FILE_CHECK);
        assertEquals(1, platform.messages.size(), "the same file is reported once");

        mod.apply(Config.defaults().withEnabled(false));
        assertEquals(Config.defaults().withEnabled(false), onDisk());
        assertEquals("{ \"enabled\": fals }", new String(Files.readAllBytes(invalidCopy), StandardCharsets.UTF_8));
    }

    private void startWithAToggleKey() {
        start();
        mod.apply(new Config(true, null, true, null, "F7"));
    }

    @Test
    void theToggleKeyTogglesTheMod() {
        startWithAToggleKey();
        platform.press("F7");
        tick(2);
        assertFalse(mod.config().enabled);
        platform.release("F7");
        tick(1);
        platform.press("F7");
        tick(1);
        assertTrue(mod.config().enabled);
        assertEquals(Arrays.asList("Letterpress off", "Letterpress on"), platform.messages);
    }

    @Test
    void theToggleKeyDoesNothingWhileAScreenIsOpen() {
        startWithAToggleKey();
        platform.press("F7");
        mod.clientTick(true);
        tick(2);
        assertTrue(mod.config().enabled, "still down when the screen closes");
        platform.release("F7");
        tick(1);
        platform.press("F7");
        tick(1);
        assertFalse(mod.config().enabled);
    }

    @Test
    void theOldKeyOfTheMenuGoesToTheGameOnce() throws IOException {
        start();
        writeAsAnotherProgram("{ \"keys\": { \"settings\": \"F6\", \"next\": \"F5\" } }");
        tick(TICKS_TO_THE_FILE_CHECK);
        List<String> moved = new ArrayList<>();
        mod.moveOldMenuKey(moved::add);
        mod.moveOldMenuKey(moved::add);
        assertEquals(Collections.singletonList("key.keyboard.f6"), moved);
        String file = new String(Files.readAllBytes(json), StandardCharsets.UTF_8);
        assertFalse(file.contains("settings"), file);
        assertTrue(file.contains("\"next\": \"F5\""), file);
    }

    @Test
    void aChangeInTheMenuIsSavedWhenItEndsAndUndoTakesItBack() throws IOException {
        start();
        mod.store().set(Config.defaults().withKeepPackGlyphs(false));
        assertEquals(mod.config(), onDisk());
        assertFalse(onDisk().keepPackGlyphs);
        assertTrue(((History<Config>) mod.store()).undo());
        assertEquals(Config.defaults(), onDisk());
    }

    @Test
    void aChangeInTheMenuNeverWritesOverAnEditOfTheFileThatIsNotLoadedYet() throws IOException {
        start();
        Config edited = Config.defaults().withBlocked(Collections.singletonList("Edited"));
        writeAsAnotherProgram(ConfigCodec.encode(edited));
        mod.store().set(Config.defaults().withKeepPackGlyphs(false));
        assertEquals(edited, mod.config());
        assertEquals(edited, onDisk());
    }

    @Test
    void theKeyOfTheModIsAStepForUndo() {
        start();
        mod.apply(Config.defaults().withToggleKey("F7"));
        platform.press("F7");
        tick(1);
        assertFalse(mod.config().enabled);
        assertTrue(((History<Config>) mod.store()).undo());
        assertTrue(mod.config().enabled);
    }
}
