package dev.letterpress.core.font;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FontsTest {
    private static final long WAIT_MILLIS = 10_000;

    @TempDir File dir;
    private final FakeBackend backend = new FakeBackend()
            .font("Alpha", new FakeFace(0x20, 0x7E))
            .font("Beta", new FakeFace(0x20, 0x7E, 0x4E00, 0x4E7F))
            .font("Gamma", new FakeFace(0x20, 0x7E))
            .font("Broken", FakeBackend.BROKEN)
            .reject("bad.ttf", "damaged: the table directory");
    private TestPlatform platform;
    private Fonts fonts;

    private Fonts start() {
        platform = new TestPlatform(dir);
        fonts = new Fonts(platform, dir, backend);
        return fonts;
    }

    @AfterEach
    void stop() {
        if (fonts != null) fonts.close();
    }

    private static Config config(String... names) {
        List<Layer> layers = new ArrayList<Layer>();
        for (String name : names) layers.add(new Layer(name));
        return Config.defaults().withLayers(layers);
    }

    static Stack awaitStack(Fonts fonts) throws InterruptedException {
        long end = System.currentTimeMillis() + WAIT_MILLIS;
        while (System.currentTimeMillis() < end) {
            Stack ready = fonts.takeReady();
            if (ready != null) return ready;
            Thread.sleep(2);
        }
        throw new AssertionError("no stack within " + WAIT_MILLIS + " ms");
    }

    static List<LayerStatus> awaitStatus(Fonts fonts) throws InterruptedException {
        long end = System.currentTimeMillis() + WAIT_MILLIS;
        while (System.currentTimeMillis() < end) {
            List<LayerStatus> status = fonts.status();
            boolean loading = fonts.scanning();
            for (LayerStatus s : status) loading |= s.state == LayerStatus.State.LOADING;
            if (!loading) return status;
            Thread.sleep(2);
        }
        throw new AssertionError("still loading after " + WAIT_MILLIS + " ms");
    }

    private LinePicture awaitName(String family) throws InterruptedException {
        LinePicture picture = null;
        for (long end = System.currentTimeMillis() + WAIT_MILLIS; picture == null && System.currentTimeMillis() < end; Thread.sleep(2)) {
            picture = fonts.name(family, 20, 200);
        }
        return picture;
    }

    @Test
    void drawsTheNamesOfFontsOnItsThreadAndForgetsThemAfterTheListClosed() throws InterruptedException {
        start().request(config());
        awaitStatus(fonts);
        assertNotNull(awaitName("Alpha"));
        assertSame(awaitName("Alpha"), awaitName("Alpha"));
        assertNotNull(awaitName("Beta"));
        LinePicture sample = null;
        while (sample == null) sample = fonts.sample("Alpha", Language.ENGLISH, 20, 400);
        assertTrue(sample.width > awaitName("Alpha").width);
        assertFalse(new File(dir, CrashGuard.FILE).exists());
        assertNull(fonts.name("Broken", 20, 200));
        assertNull(fonts.name("No such family", 20, 200));
        for (int i = 0; i <= LinePictures.TICKS_KEPT; i++) fonts.tick();
        assertNull(fonts.name("Alpha", 20, 200));
    }

    @Test
    void theStatusTellsOfAFontWithoutTheLetters() throws InterruptedException {
        FakeFace logo = new FakeFace(' ', '~');
        for (int letter = ' '; letter <= '~'; letter++) logo.blank.add(letter);
        backend.font("Logo", logo).font("Kana", new FakeFace(0x3041, 0x3096));
        start().request(config("Alpha", "Logo", "Kana"));
        List<Boolean> without = new ArrayList<Boolean>();
        for (LayerStatus status : awaitStatus(fonts)) without.add(status.withoutLetters);
        assertEquals(Arrays.asList(false, true, true), without);
    }

    @Test
    void aFontWithOnlyTheLettersOfItsLogoDoesNotDrawItsName() throws InterruptedException {
        backend.font("logo", new FakeFace('g', 'o'));
        start().request(config());
        awaitStatus(fonts);
        fonts.name("logo", 20, 200);
        assertNotNull(awaitName("Beta"));
        assertNull(fonts.name("logo", 20, 200));
        assertTrue(backend.opened.contains("logo"));
    }

    @Test
    void aFontThatStoppedTheGameDoesNotDrawItsName() throws InterruptedException {
        start().request(config().withBlocked(Collections.singletonList("Alpha")));
        awaitStatus(fonts);
        fonts.name("Alpha", 20, 200);
        assertNotNull(awaitName("Beta"));
        assertNull(fonts.name("Alpha", 20, 200));
        assertFalse(backend.opened.contains("Alpha"));
    }

    private List<LayerStatus.State> statesOf(Config config) throws InterruptedException {
        fonts.request(config);
        awaitStack(fonts);
        return states(awaitStatus(fonts));
    }

    private static List<LayerStatus.State> states(List<LayerStatus> status) {
        List<LayerStatus.State> out = new ArrayList<LayerStatus.State>();
        for (LayerStatus s : status) out.add(s.state);
        return out;
    }

    @Test
    void aRequestGivesItsStackOnce() throws InterruptedException {
        start();
        assertTrue(fonts.status().isEmpty(), "no request yet");
        fonts.request(config("Alpha", "Beta"));
        Stack stack = awaitStack(fonts);
        assertNotSame(Stack.EMPTY, stack);
        assertNull(fonts.takeReady(), "the same stack is not handed out twice");
        List<LayerStatus> status = awaitStatus(fonts);
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.OK), states(status));
        assertEquals("Alpha", status.get(0).entry.face);
        assertNull(status.get(0).message);
        assertEquals(4, fonts.catalog().entries().size());
        assertFalse(fonts.scanning());
        GlyphSet set = stack.at(2f);
        assertNotNull(set.glyph('A', GlyphSet.REGULAR));
        assertNotNull(set.glyph(0x4E00, GlyphSet.REGULAR), "the second layer");
        assertSame(set, stack.at(2f));
        assertTrue(platform.warnings.isEmpty(), platform.warnings.toString());
    }

    @Test
    void aConfigWithNoLayersGivesTheEmptyStack() throws InterruptedException {
        start().request(config());
        Stack stack = awaitStack(fonts);
        assertSame(Stack.EMPTY, stack);
        assertNull(stack.at(2f));
        assertTrue(fonts.status().isEmpty());
    }

    @Test
    void aLayerThatFailsIsReportedAndTheOthersLoad() throws InterruptedException {
        start().request(config("Alpha", "No Such Font", "bad.ttf", "Broken", "", "beta").withBlocked(Collections.singletonList("ALPHA")));
        Stack stack = awaitStack(fonts);
        List<LayerStatus> status = awaitStatus(fonts);
        assertEquals(Arrays.asList(LayerStatus.State.BLOCKED, LayerStatus.State.NOT_FOUND, LayerStatus.State.FAILED, LayerStatus.State.FAILED,
                LayerStatus.State.NOT_FOUND, LayerStatus.State.OK), states(status));
        assertTrue(status.get(0).message.contains("unblocked"), status.get(0).message);
        assertEquals("Alpha", status.get(0).entry.face, "a blocked layer still tells which font it names");
        assertTrue(status.get(1).message.contains("No Such Font"), status.get(1).message);
        assertTrue(status.get(2).message.contains("damaged: the table directory"), status.get(2).message);
        assertTrue(status.get(3).message.contains("broken font"), status.get(3).message);
        assertEquals("Broken", status.get(3).entry.face);
        assertEquals("Beta", status.get(5).entry.face, "the case of a name does not matter");
        assertNotSame(Stack.EMPTY, stack);
        assertNotNull(stack.at(1f).glyph(0x4E00, GlyphSet.REGULAR));
        assertFalse(backend.opened.contains("Alpha"), "a blocked font is never opened");
        assertEquals(1, platform.warnings.size(), platform.warnings.toString());
    }

    @Test
    void whenNoLayerLoadsTheStackIsEmpty() throws InterruptedException {
        start().request(config("No Such Font", "Broken"));
        assertSame(Stack.EMPTY, awaitStack(fonts));
        assertEquals(Arrays.asList(LayerStatus.State.NOT_FOUND, LayerStatus.State.FAILED), states(awaitStatus(fonts)));
    }

    @Test
    void theLayersAreLoadingUntilTheirBuildEndsAndNoCallWaitsForIt() throws InterruptedException {
        backend.gate = new CountDownLatch(1);
        backend.entered = new CountDownLatch(1);
        start().request(config("Alpha", "Beta"));
        assertTrue(backend.entered.await(WAIT_MILLIS, TimeUnit.MILLISECONDS), "the loader opens the first font");
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals(Arrays.asList(LayerStatus.State.LOADING, LayerStatus.State.LOADING), states(fonts.status()));
            assertNull(fonts.takeReady());
            assertEquals(4, fonts.catalog().entries().size());
            assertFalse(fonts.scanning());
            assertNull(fonts.takeCrashed());
            fonts.request(config("Alpha", "Beta", "Gamma"));
            assertEquals(3, fonts.status().size());
            fonts.rescan();
            assertTrue(fonts.scanning());
        });
        backend.gate.countDown();
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.OK, LayerStatus.State.OK), states(awaitStatus(fonts)));
    }

    @Test
    void ofSeveralRequestsOnlyTheNewestBuilds() throws InterruptedException {
        backend.gate = new CountDownLatch(1);
        backend.entered = new CountDownLatch(1);
        start().request(config("Alpha"));
        assertTrue(backend.entered.await(WAIT_MILLIS, TimeUnit.MILLISECONDS));
        fonts.request(config("Beta"));
        fonts.request(config("Gamma"));
        assertEquals(Collections.singletonList(LayerStatus.State.LOADING), states(fonts.status()));
        backend.gate.countDown();
        List<LayerStatus> status = awaitStatus(fonts);
        assertEquals("Gamma", status.get(0).entry.face);
        assertEquals(Arrays.asList("Alpha", "Gamma"), backend.opened, "the request in the middle never loads");
        Stack last = null;
        for (Stack s = fonts.takeReady(); s != null; s = fonts.takeReady()) last = s;
        assertNotNull(last, "the stack of the newest request is ready");
    }

    @Test
    void anOpenFontIsNotOpenedAgainForTheNextRequest() throws InterruptedException {
        start().request(config("Alpha", "Beta"));
        Stack first = awaitStack(fonts);
        assertEquals(2, backend.opens.get());
        fonts.request(config("Beta", "Alpha", "Alpha"));
        Stack second = awaitStack(fonts);
        assertNotSame(first, second);
        assertEquals(2, backend.opens.get());
        fonts.request(config("Beta"));
        awaitStack(fonts);
        fonts.request(config("Alpha"));
        awaitStack(fonts);
        assertEquals(3, backend.opens.get(), "a font that no layer used in the last build is closed and opens again");
    }

    @Test
    void aNewScanLoadsTheLastRequestAgain() throws InterruptedException {
        start();
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.NOT_FOUND), statesOf(config("Alpha", "Delta")));
        assertEquals(1, backend.scans.get());
        backend.font("Delta", new FakeFace(0x20, 0x7E));
        fonts.rescan();
        awaitStack(fonts);
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.OK), states(awaitStatus(fonts)));
        assertEquals(2, backend.scans.get());
        assertEquals(5, fonts.catalog().entries().size());
        assertEquals(Arrays.asList("Alpha", "Alpha", "Delta"), backend.opened, "the files can be new files, so every font opens again");
    }

    @Test
    void aLookScansOnlyWhenTheFilesChanged() throws InterruptedException {
        start();
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.NOT_FOUND), statesOf(config("Alpha", "Delta")));
        fonts.lookForNewFiles();
        awaitLooks(1);
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.NOT_FOUND), states(fonts.status()), "nothing loads again");
        assertNull(fonts.takeReady());
        assertEquals(1, backend.scans.get());
        backend.font("Delta", new FakeFace(0x20, 0x7E));
        backend.filesChanged = true;
        fonts.lookForNewFiles();
        awaitStack(fonts);
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.OK), states(awaitStatus(fonts)));
        assertEquals(2, backend.scans.get());
    }

    private void awaitLooks(int count) throws InterruptedException {
        long end = System.currentTimeMillis() + WAIT_MILLIS;
        while (backend.looks.get() < count && System.currentTimeMillis() < end) Thread.sleep(2);
        assertEquals(count, backend.looks.get());
    }

    @Test
    void aScanWithNoRequestOnlyFillsTheCatalog() throws InterruptedException {
        start();
        awaitStatus(fonts);
        assertEquals(4, fonts.catalog().entries().size());
        fonts.rescan();
        awaitStatus(fonts);
        assertEquals(2, backend.scans.get());
        assertNull(fonts.takeReady());
        assertEquals("damaged: the table directory", fonts.catalog().rejected().get("bad.ttf"));
    }

    @Test
    void theGuardFileNamesOnlyTheFontThatOpensNow() throws InterruptedException {
        backend.guardFile = new File(dir, CrashGuard.FILE);
        start();
        statesOf(config("Alpha", "No Such Font", "Beta"));
        assertEquals(Arrays.asList("Alpha\n", "Beta\n"), backend.guardFileAtEachOpen, "a font that is open is not blamed for the next one");
        assertFalse(backend.guardFile.exists(), "every font is open");
        backend.guardFileAtEachOpen.clear();
        statesOf(config("Beta", "Gamma"));
        assertEquals(Collections.singletonList("Gamma\n"), backend.guardFileAtEachOpen, "Beta is open already");
        assertFalse(backend.guardFile.exists());
        backend.guardFileAtEachOpen.clear();
        statesOf(config("Broken", "Alpha"));
        assertEquals(Arrays.asList("Broken\n", "Alpha\n"), backend.guardFileAtEachOpen);
        assertFalse(backend.guardFile.exists(), "a font that throws did not stop the game");
    }

    @Test
    void theFontOfAGuardFileLeftBehindIsHandedOutOnce() throws IOException, InterruptedException {
        Files.write(new File(dir, CrashGuard.FILE).toPath(), "Alpha\n".getBytes(StandardCharsets.UTF_8));
        start();
        assertEquals("Alpha", fonts.takeCrashed());
        assertNull(fonts.takeCrashed());
        assertFalse(new File(dir, CrashGuard.FILE).exists());
        assertEquals(Arrays.asList(LayerStatus.State.BLOCKED, LayerStatus.State.OK),
                statesOf(config("Alpha", "Beta").withBlocked(Collections.singletonList("Alpha"))));
    }

    @Test
    void aFontThatStoppedTheGameIsBlockedUnderEveryNameALayerCanGiveIt() throws IOException, InterruptedException {
        backend.font("Inter Regular", "Inter", "Inter.ttf", new FakeFace(0x20, 0x7E)).font("Sys Regular", "Sys", null, new FakeFace(0x20, 0x7E));
        backend.guardFile = new File(dir, CrashGuard.FILE);
        start();
        assertEquals(Arrays.asList(LayerStatus.State.OK, LayerStatus.State.OK), statesOf(config("Inter", "Sys")));
        fonts.close();
        assertEquals(Arrays.asList("Inter.ttf\n", "Sys Regular\n"), backend.guardFileAtEachOpen, "a file by its name, a system font by its face");
        for (String name : new String[] {"Inter", "Inter Regular", "inter.TTF"}) assertBlockedAfterTheGameStoppedWith("Inter.ttf", name);
        for (String name : new String[] {"Sys", "sys regular"}) assertBlockedAfterTheGameStoppedWith("Sys Regular", name);
    }

    private void assertBlockedAfterTheGameStoppedWith(String nameInTheGuardFile, String nameInTheLayer) throws IOException, InterruptedException {
        Files.write(backend.guardFile.toPath(), (nameInTheGuardFile + "\n").getBytes(StandardCharsets.UTF_8));
        start();
        List<LayerStatus> status = awaitStatusOf(config(nameInTheLayer, "Alpha").withBlocked(Collections.singletonList(fonts.takeCrashed())));
        assertEquals(Arrays.asList(LayerStatus.State.BLOCKED, LayerStatus.State.OK), states(status), "a layer that names " + nameInTheLayer);
        fonts.close();
    }

    @Test
    void aLayerIsBlockedByTheNamesThatUnblockTakesOffTheList() throws InterruptedException {
        backend.font("Inter Bold", "Inter", "Inter-Bold.ttf", new FakeFace(0x20, 0x7E));
        start();
        for (String blocked : new String[] {"inter bold", "INTER-BOLD.TTF"}) {
            List<LayerStatus> status = awaitStatusOf(config("Inter Bold").withBlocked(Collections.singletonList(blocked)));
            assertEquals(LayerStatus.State.BLOCKED, status.get(0).state, blocked);
            assertEquals("Inter Bold", status.get(0).entry.face, "the entry tells Unblock the face name");
            assertEquals("Inter-Bold.ttf", status.get(0).entry.fileName, "and the file name");
        }
        assertEquals(LayerStatus.State.BLOCKED, awaitStatusOf(config("Inter").withBlocked(Collections.singletonList("inter"))).get(0).state,
                "the name in the layer");
        assertEquals(LayerStatus.State.OK, awaitStatusOf(config("Inter Bold").withBlocked(Collections.singletonList("Inter"))).get(0).state,
                "the family name blocks only a layer that names the family");
        List<LayerStatus> gone = awaitStatusOf(config("Gone.ttf").withBlocked(Collections.singletonList("gone.ttf")));
        assertEquals(LayerStatus.State.BLOCKED, gone.get(0).state);
        assertNull(gone.get(0).entry, "a blocked font that is not in the catalog has only the name in the layer");
    }

    private List<LayerStatus> awaitStatusOf(Config config) throws InterruptedException {
        fonts.request(config);
        awaitStack(fonts);
        return awaitStatus(fonts);
    }

    @Test
    void theLoaderIsADaemonThreadThatSurvivesAFailingBackendAndStopsOnClose() throws InterruptedException {
        FontBackend failsItsFirstScan = new FontBackend() {
            private int scans;

            @Override
            public boolean filesChanged() {
                return false;
            }

            @Override
            public Catalog scan() {
                if (scans++ == 0) throw new OutOfMemoryError("a font that is too much");
                return backend.scan();
            }

            @Override
            public Face open(FontEntry entry) throws IOException {
                return backend.open(entry);
            }
        };
        platform = new TestPlatform(dir);
        fonts = new Fonts(platform, dir, failsItsFirstScan);
        assertEquals(Collections.singletonList(LayerStatus.State.NOT_FOUND), statesOf(config("Alpha")), "the scan failed, so the catalog is empty");
        assertEquals(1, platform.warnings.size(), platform.warnings.toString());
        fonts.rescan();
        awaitStack(fonts);
        assertEquals(Collections.singletonList(LayerStatus.State.OK), states(awaitStatus(fonts)));
        Thread loader = fonts.thread();
        assertTrue(loader.isDaemon());
        assertEquals("Letterpress fonts", loader.getName());
        fonts.close();
        loader.join(WAIT_MILLIS);
        assertFalse(loader.isAlive());
    }
}
