package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.RecordingPlatform;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.LayerStatus;
import dev.letterpress.core.font.TestFonts;
import dev.letterpress.settingsui.testing.TestMenu;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FontPagesTest {
    private static final String WORD = "letterpress.", MORE = "letterpress.ui.more";
    private static final long PATIENCE_MILLIS = 30_000;

    @TempDir Path folder;
    private RecordingPlatform platform;
    private Letterpress mod;
    private TestMenu menu;

    @AfterEach
    void stopLoader() {
        if (mod == null) return;
        await(this::loaderRests);
        mod.fonts().close();
    }

    private void start(TestFonts fonts, int width, int height, int scale, Config config) {
        platform = new RecordingPlatform(folder.toFile());
        mod = new Letterpress(platform, files -> fonts.backend());
        await(this::loaderRests);
        mod.apply(config);
        menu = new TestMenu(folder, width, height, scale, new FontMenu(mod));
        menu.open(Letterpress.MOD_ID);
        rest();
    }

    private void start(String... fonts) {
        List<Layer> layers = new ArrayList<Layer>();
        for (String font : fonts) layers.add(new Layer(font));
        start(TestFonts.boxes(), 480, 270, 1, Config.defaults().withLayers(layers));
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
                Thread.sleep(2);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** Until the fonts are loaded and the menu shows them. */
    private void rest() {
        await(this::loaderRests);
        mod.clientTick(true);
        menu.tick();
    }

    private String path() { return String.join("/", menu.menu().path()); }

    private String pathOf(int index) { return "font/" + layer(index).id; }

    private Layer layer(int index) { return mod.config().layers.get(index); }

    private List<String> fonts() {
        List<String> fonts = new ArrayList<String>();
        for (Layer layer : mod.config().layers) fonts.add(layer.font);
        return fonts;
    }

    private boolean has(String id) { return menu.menu().parts().containsKey(id); }

    private String saved() throws IOException {
        return new String(Files.readAllBytes(folder.resolve("letterpress/config.json")), StandardCharsets.UTF_8);
    }

    // ---- fonts

    @Test
    void withoutFontsTheMenuOpensTheListAndAClickMakesTheFirstFont() {
        start();
        assertEquals("add", path());
        menu.click("filter/0").type("int").click(WORD + "fonts/0");
        assertEquals(Collections.singletonList("Inter"), fonts());
        assertEquals(pathOf(0), path());
    }

    @Test
    void addingMakesNothingBeforeAFontIsChosenAndTheNewOneGoesFirst() {
        start("Inter");
        menu.click("place/1");
        assertEquals("add", path());
        assertEquals(Collections.singletonList("Inter"), fonts());
        menu.click(WORD + "fonts/0");
        assertEquals(Arrays.asList("Pixel Operator", "Inter"), fonts(), "a file of the player is the first of the list");
        menu.click("undo");
        assertEquals(Collections.singletonList("Inter"), fonts());
    }

    @Test
    void enterInTheFilterTakesTheFirstFont() {
        start("Inter");
        menu.open(Letterpress.MOD_ID, "add").click("filter/0").type("dej").keys("enter");
        assertEquals(Arrays.asList("DejaVu Sans", "Inter"), fonts());
    }

    @Test
    void aFullListHasNoPlaceToAdd() {
        start("Inter", "Inter", "Inter", "Inter", "Inter", "Inter", "Inter", "Inter");
        menu.open(Letterpress.MOD_ID, "add");
        assertEquals(pathOf(0), path());
        assertFalse(menu.menu().parts().containsValue("+ Add a font"));
    }

    @Test
    void movingKeepsThePageOfTheFont() {
        start("Inter", "Cantarell");
        String path = path();
        menu.click("tool/down");
        assertEquals(Arrays.asList("Cantarell", "Inter"), fonts());
        assertEquals(path, path());
        menu.click("tool/up");
        assertEquals(Arrays.asList("Inter", "Cantarell"), fonts());
    }

    @Test
    void removingGoesOnWithTheFontAboveAndUndoBringsTheFontAndItsPageBack() {
        start("Inter", "Cantarell");
        String first = path();
        menu.click("place/1");
        String second = path();
        menu.click("tool/remove");
        assertEquals(Collections.singletonList("Inter"), fonts());
        assertEquals(first, path());
        menu.click("undo");
        assertEquals(second, path());
        menu.click("place/0").click("tool/remove").click("tool/remove");
        assertEquals("add", path());
    }

    @Test
    void anotherFamilyKeepsTheStyleAndTheSettings() {
        start("Inter Bold");
        menu.click("tab/1").click("filter/0").type("dejavu").click(WORD + "fonts/0");
        assertEquals(Collections.singletonList("DejaVu Sans Bold"), fonts());
        menu.keys("ctrl z");
        assertEquals(Collections.singletonList("Inter Bold"), fonts());
    }

    // ---- style

    @Test
    void aDragOfASliderShowsAtOnceAndIsSavedAtItsEnd() throws IOException {
        start("Inter");
        float[] track = menu.menu().middleOf(WORD + "weight#track");
        menu.press(WORD + "weight#track").drag(9999, track[1]);
        assertEquals(Tuning.MAX_WEIGHT, layer(0).tuning.weight);
        assertFalse(saved().contains("\"weight\": 100"), saved());
        menu.release();
        assertTrue(saved().contains("\"weight\": 100"), saved());
        menu.click("undo");
        assertEquals(0, layer(0).tuning.weight);
        assertTrue(saved().contains("\"weight\": 0"), saved());
    }

    @Test
    void theStylesOfAFamilyAreAChoiceAndTheOneOfTheFamilyIsTheUsualOne() {
        start("Inter");
        assertNull(menu.menu().middleOf(WORD + "face#word"));
        menu.click(WORD + "face/3");
        assertEquals(Collections.singletonList("Inter Italic"), fonts());
        menu.click(WORD + "face#word");
        assertEquals(Collections.singletonList("Inter"), fonts());
    }

    @Test
    void theStylesStandWithTheUprightOnesFirst() {
        start(TestFonts.boxes().family("Four", "", "Bold Italic", "Italic", "Bold"), 960, 540, 1,
            Config.defaults().withLayers(Collections.singletonList(new Layer("Four"))));
        List<String> faces = new ArrayList<>();
        for (int i = 1; i < 4; i++) {
            menu.click(WORD + "face/" + i);
            faces.addAll(fonts());
        }
        assertEquals(Arrays.asList("Four Bold", "Four Italic", "Four Bold Italic"), faces);
    }

    @Test
    void manyStylesHaveAPageOfTheirOwn() {
        start("Noto Sans");
        menu.click(WORD + "face").click(WORD + "face/3");
        assertEquals(pathOf(0) + "/styles", path());
        String chosen = layer(0).font;
        assertTrue(chosen.startsWith("Noto Sans "), chosen);
        menu.click("back");
        assertEquals(pathOf(0), path());
        menu.move(WORD + "face").click(WORD + "face#word");
        assertEquals("Noto Sans", layer(0).font);
    }

    @Test
    void changesListsEveryFontAndResetsAll() {
        start(TestFonts.boxes(), 960, 540, 1, Config.defaults().withKeepPackGlyphs(false).withLayers(Arrays.asList(
            new Layer("Inter Bold", Tuning.DEFAULT.withWarmth(20), null), new Layer("Noto Sans Bold"), new Layer("Cantarell"))));
        menu.open(Letterpress.MOD_ID, "changes");
        assertTrue(has(pathOf(0) + "/" + WORD + "warmth#word"));
        assertTrue(has(pathOf(1) + "/" + WORD + "face#word"));
        menu.click("reset_all/0");
        assertEquals(Config.defaults().withLayers(Arrays.asList(new Layer("Inter"), new Layer("Noto Sans"), new Layer("Cantarell"))), mod.config());
    }

    // ---- problems

    @Test
    void aFontThatStoppedTheGameSaysSoAndLoadsAgain() {
        start(TestFonts.boxes(), 480, 270, 1,
            Config.defaults().withLayers(Collections.singletonList(new Layer("Inter"))).withBlocked(Collections.singletonList("Inter")));
        assertTrue(has("problem/0"));
        menu.click("problem/0");
        assertEquals(Collections.emptyList(), mod.config().blocked);
        rest();
        assertFalse(has("problem/0"));
    }

    @Test
    void aBrokenFontKeepsItsWarningWhileTheFontsLoadAgain() {
        start("Broken", "Inter");
        assertTrue(has("problem/0"));
        platform.holdLoaderAtItsNextLog();
        menu.click("problem/0").tick();
        assertTrue(has("problem/0"));
        platform.releaseLoader();
        rest();
        assertTrue(has("problem/0"));
    }

    @Test
    void aFileThatIsNoFontSaysWhy() throws IOException {
        start("Inter");
        menu.click("tab/1").click("filter/0").type("web.w");
        assertEquals(1, mod.fonts().catalog().rejectedWith("WEB").size());
        assertEquals(0, mod.fonts().catalog().rejectedWith("inter").size());
        assertEquals("[][]", "" + menu.menu().overlaps() + menu.menu().cuts());
        menu.save("no-font-file");
    }

    // ---- the rest

    @Test
    void theKeyIsSavedByItsNameAndTurnsTheModOffAndOn() throws IOException {
        start("Inter");
        menu.open(Letterpress.MOD_ID, "keys").click(WORD + "toggle").keys("f7");
        assertEquals("F7", mod.config().toggleKey);
        assertTrue(saved().contains("\"toggle\": \"F7\""), saved());
        assertEquals(Collections.singletonMap(FontMenu.USE_OF_THE_KEY, "key.keyboard.f7"), new FontMenu(mod).keys());
        platform.press("F7");
        mod.clientTick(false);
        assertFalse(new FontMenu(mod).isOn());
        assertTrue(saved().contains("\"enabled\": false"), saved());
    }

    @ParameterizedTest
    @CsvSource({"320,240,3", "427,240,3", "480,270,3", "640,360,2", "960,540,2"})
    void allFits(int width, int height, int scale) throws IOException {
        Config config = Config.defaults().withLayers(Arrays.asList(
            new Layer("Inter", Tuning.DEFAULT.withWeight(20), null), new Layer("Noto Sans CJK JP", Tuning.DEFAULT, Collections.singletonList(
                new Range(0x3040, 0x30FF))), new Layer("Noto Sans Bold"), new Layer("Pixel Operator"), new Layer("Cantarell"),
            new Layer("Old Standard"), new Layer("web.woff"))).withBlocked(Collections.singletonList("Cantarell"));
        start(TestFonts.real(), width, height, scale, config);
        Set<String> problems = new TreeSet<String>();
        for (int i = 0; i < config.layers.size(); i++) {
            menu.open(Letterpress.MOD_ID, "font", String.valueOf(layer(i).id));
            check("font" + i, width, problems);
            if (menu.menu().middleOf(WORD + "shadow#track") == null) menu.wheel(99).click(MORE);
            check("font" + i + "-more", width, problems);
        }
        menu.open(Letterpress.MOD_ID, "font", String.valueOf(layer(0).id), "font");
        check("list", width, problems);
        menu.open(Letterpress.MOD_ID, "font", String.valueOf(layer(2).id), "styles");
        check("styles", width, problems);
        for (String page : Arrays.asList("add", "changes", "keys")) {
            menu.open(Letterpress.MOD_ID, page);
            check(page, width, problems);
        }
        assertEquals(Collections.emptySet(), problems);
        assertEquals(Collections.emptyList(), menu.log);
    }

    private void check(String name, int width, Set<String> problems) throws IOException {
        rest();
        // The sample is drawn on a thread of its own.
        try {
            Thread.sleep(60);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        menu.tick().move(-1, -1).save(name + "-" + width);
        for (int i = 0; i < 12; i++) {
            for (String overlap : menu.menu().overlaps()) problems.add(name + ": " + overlap);
            for (String cut : menu.menu().cuts()) problems.add(name + ": cut: " + cut);
            menu.wheel(3);
        }
        menu.wheel(-9999);
    }
}
