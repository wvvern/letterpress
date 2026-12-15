package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.RecordingPlatform;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.font.LayerStatus;
import dev.letterpress.core.font.TestFonts;
import dev.letterpress.settingsui.api.Block;
import dev.letterpress.settingsui.api.Button;
import dev.letterpress.settingsui.api.Control;
import dev.letterpress.settingsui.api.Menu;
import dev.letterpress.settingsui.api.Pages;
import dev.letterpress.settingsui.api.Text;
import dev.letterpress.settingsui.internal.page.BlockData;
import dev.letterpress.settingsui.internal.page.ControlData;
import dev.letterpress.settingsui.internal.page.PageData;
import dev.letterpress.settingsui.internal.page.RowData;
import dev.letterpress.settingsui.internal.text.Words;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the pages say and do. How the menu shows them is the matter of the library and of allFits. */
class FontPagesTest {
    private static final long PATIENCE_MILLIS = 30_000;

    @TempDir Path folder;
    private RecordingPlatform platform;
    private Letterpress mod;
    private Pages pages;
    private final List<String> path = new ArrayList<String>(Collections.singletonList("fonts")), said = new ArrayList<String>();

    private final Menu menu = new Menu() {
        @Override
        public void go(String... to) {
            path.clear();
            path.addAll(Arrays.asList(to));
        }

        @Override public void edit(String id) { throw new AssertionError(id); }

        @Override public void say(Text text) { said.add(text.get()); }

        @Override public void sayWithUndo(Text text) { said.add(text.get()); }
    };

    @AfterEach
    void stopLoader() {
        if (mod == null) return;
        await(this::loaderRests);
        mod.fonts().close();
    }

    private void start(TestFonts fonts, Config config) {
        platform = new RecordingPlatform(folder.toFile());
        mod = new Letterpress(platform, files -> fonts.backend());
        await(this::loaderRests);
        mod.apply(config);
        Words.install(Letterpress.MOD_ID, key -> null, problem -> { throw new AssertionError(problem); });
        pages = new FontMenu(mod).pages(menu);
        await(this::loaderRests);
    }

    private void start(String... fonts) {
        List<Layer> layers = new ArrayList<Layer>();
        for (String font : fonts) layers.add(new Layer(font));
        start(TestFonts.boxes(), Config.defaults().withLayers(layers));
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

    private PageData page() { return (PageData) pages.page(path); }

    /** The list of the fonts, the button below it, and the settings. */
    private BlockData split() { return page().blocks.get(0); }

    private List<RowData> list() { return split().left.get(0).rows; }

    private static ControlData control(List<BlockData> blocks, String name) {
        for (BlockData block : blocks) {
            for (RowData row : block.rows) if (row.name != null && row.name.equals(FontMenu.word(name))) return (ControlData) row.controls.get(0);
        }
        return null;
    }

    private ControlData setting(String name) { return control(split().right, name); }

    private static String problem(BlockData settings) {
        BlockData first = settings.right.get(0);
        return first.kind == BlockData.Kind.BAR ? ((ControlData) first.rows.get(0).controls.get(0)).name.key() : null;
    }

    private static void press(Control button) { ((Button) button).action().run(); }

    /** 0 is Copy and 1 is Delete. */
    private void more(int font, int entry) { ((Button) list().get(font).controls.get(0)).popup().get().entries().get(entry).action().run(); }

    private RowData found(int index) { return (RowData) page().blocks.get(0).row.apply(index); }

    private ControlData search(int control) { return (ControlData) page().top.get(0).rows.get(0).controls.get(control); }

    private List<String> fonts() {
        List<String> fonts = new ArrayList<String>();
        for (Layer layer : mod.config().layers) fonts.add(layer.font);
        return fonts;
    }

    private String saved() throws IOException {
        return new String(Files.readAllBytes(folder.resolve("letterpress/config.json")), StandardCharsets.UTF_8);
    }

    // ---- fonts

    @Test
    void withoutFontsThereIsOnlyTheButtonThatAddsOne() {
        start();
        BlockData empty = page().blocks.get(0);
        assertEquals(BlockData.Kind.EMPTY, empty.kind);
        press(empty.rows.get(0).controls.get(0));
        assertEquals(Arrays.asList("fonts", "add"), path);
        search(1).<String>value().set("int");
        press(found(0).controls.get(0));
        assertEquals(Collections.singletonList("Inter"), fonts());
        assertEquals(Collections.singletonList("fonts"), path);
        assertEquals(Collections.singletonList("Inter added"), said);
    }

    @Test
    void theNewFontGoesFirstAndIsChosen() {
        start("Inter");
        path.add("add");
        assertEquals("Pixel Operator", found(0).name.get(), "a file of the player is the first of the list");
        press(found(0).controls.get(0));
        assertEquals(Arrays.asList("Pixel Operator", "Inter"), fonts());
        assertTrue(list().get(0).chosen);
        path.add("add");
        assertEquals(FontMenu.word("added"), ((ControlData) found(0).controls.get(0)).name);
    }

    @Test
    void aFullListTakesNoOther() {
        start("Inter", "Inter", "Inter", "Inter", "Inter", "Inter", "Inter", "Inter");
        assertTrue(((Button) split().left.get(1).rows.get(0).controls.get(0)).isOff());
        assertNull(pages.page(Arrays.asList("fonts", "add")));
    }

    @Test
    void anotherPlaceKeepsTheFontChosen() {
        start("Inter", "Cantarell");
        list().get(0).open.run();
        split().left.get(0).move.move(0, 1);
        assertEquals(Arrays.asList("Cantarell", "Inter"), fonts());
        assertTrue(list().get(1).chosen);
    }

    @Test
    void aCopyStandsBelowItsFontWithTheSameSettings() {
        start("Inter", "Cantarell");
        setting("weight").<Double>value().set(40.0);
        more(0, 0);
        assertEquals(Arrays.asList("Inter", "Inter", "Cantarell"), fonts());
        assertEquals(40, mod.config().layers.get(1).tuning.weight);
        assertTrue(list().get(1).chosen);
        setting("weight").<Double>value().set(10.0);
        assertEquals(40, mod.config().layers.get(0).tuning.weight);
    }

    @Test
    void afterADeletedFontTheNextOneIsChosen() {
        start("Inter", "Cantarell", "Noto Sans");
        list().get(1).open.run();
        more(1, 1);
        assertEquals(Arrays.asList("Inter", "Noto Sans"), fonts());
        assertTrue(list().get(1).chosen);
        more(1, 1);
        assertTrue(list().get(0).chosen);
        assertEquals(Arrays.asList("Cantarell deleted", "Noto Sans deleted"), said);
    }

    @Test
    void aFontThatUndoBringsBackIsTheChosenOneAgain() {
        start("Inter", "Cantarell", "Noto Sans");
        list().get(0).open.run();
        Config before = mod.config();
        more(0, 1);
        assertTrue(list().get(0).chosen);
        mod.store().set(before);
        assertTrue(list().get(0).chosen);
        assertEquals(Arrays.asList("Inter", "Cantarell", "Noto Sans"), fonts());
        list().get(2).open.run();
        more(2, 1);
        assertTrue(list().get(1).chosen);
        mod.store().set(before);
        assertTrue(list().get(2).chosen);
    }

    @Test
    void theFontAfterADeletedOneStaysChosenWhereverItGoes() {
        start("Inter", "Cantarell", "Noto Sans", "Liberation Sans");
        list().get(1).open.run();
        more(1, 1);
        assertTrue(list().get(1).chosen);
        split().left.get(0).move.move(1, 2);
        assertEquals(Arrays.asList("Inter", "Liberation Sans", "Noto Sans"), fonts());
        assertTrue(list().get(2).chosen);
        more(0, 1);
        assertTrue(list().get(1).chosen);
    }

    @Test
    void whatIsDoneToAFontThatTheFileNoLongerHasDoesNothing() {
        start("Inter", "Cantarell");
        Runnable delete = ((Button) list().get(1).controls.get(0)).popup().get().entries().get(1).action();
        Block.Move move = split().left.get(0).move;
        mod.apply(Config.defaults().withLayers(Collections.singletonList(new Layer("Noto Sans"))));
        delete.run();
        move.move(1, 0);
        assertEquals(Collections.singletonList("Noto Sans"), fonts());
    }

    // ---- settings

    @Test
    void theStylesOfAFamilyStandByTheirWeightAndTheItalicOnesLast() {
        start(TestFonts.boxes().family("Five", "", "Bold Italic", "Italic", "Bold", "Thin"),
            Config.defaults().withLayers(Collections.singletonList(new Layer("Five"))));
        List<String> faces = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            setting("face").choose(i);
            faces.addAll(fonts());
        }
        assertEquals(Arrays.asList("Five Thin", "Five", "Five Bold", "Five Italic", "Five Bold Italic"), faces);
        setting("face").value().reset();
        assertEquals(Collections.singletonList("Five"), fonts());
    }

    @Test
    void theBaselineCountsUp() {
        start("Inter");
        assertFalse(setting("baseline").value().isChanged());
        setting("baseline").<Double>value().set(1.25);
        assertEquals(-1.25f, mod.config().layers.get(0).tuning.baseline);
        assertEquals("+1.25", setting("baseline").words());
    }

    // ---- problems

    @Test
    void aFontThatStoppedTheGameSaysSoAndLoadsAgain() {
        start(TestFonts.boxes(),
            Config.defaults().withLayers(Collections.singletonList(new Layer("Inter"))).withBlocked(Collections.singletonList("Inter")));
        assertEquals("letterpress.reason.game_stopped", problem(split()));
        assertTrue(list().get(0).wrong);
        press(split().right.get(0).rows.get(0).controls.get(1));
        assertEquals(Collections.emptyList(), mod.config().blocked);
        await(this::loaderRests);
        assertNull(problem(split()));
    }

    @Test
    void aBrokenFontKeepsItsWarningWhileTheFontsLoadAgain() {
        start("Broken", "Inter");
        assertNotNull(problem(split()));
        platform.holdLoaderAtItsNextLog();
        press(split().right.get(0).rows.get(0).controls.get(1));
        assertNotNull(problem(split()));
        platform.releaseLoader();
        await(this::loaderRests);
        assertNotNull(problem(split()));
    }

    @Test
    void aFileThatIsNoFontSaysWhyAtTheEndOfTheList() {
        start("Inter");
        path.add("add");
        List<BlockData> blocks = page().blocks;
        RowData file = blocks.get(blocks.size() - 1).rows.get(0);
        assertEquals("web.woff", file.name.get());
        assertEquals("letterpress.reason.web_font", ((ControlData) file.controls.get(0)).name.key());
        search(1).<String>value().set("inter");
        assertEquals(1, page().blocks.size());
    }

    // ---- the rest

    @Test
    void theKeyIsSavedByItsNameAndTurnsTheModOffAndOn() throws IOException {
        start("Inter");
        menu.go("keys");
        control(page().blocks, "toggle").<String>value().set("key.keyboard.f7");
        assertEquals("F7", mod.config().toggleKey);
        assertTrue(saved().contains("\"toggle\": \"F7\""), saved());
        assertEquals(Collections.singletonMap(FontMenu.USE_OF_THE_KEY, "key.keyboard.f7"), new FontMenu(mod).keys());
        platform.press("F7");
        mod.clientTick(false);
        assertFalse(new FontMenu(mod).isOn());
        assertTrue(saved().contains("\"enabled\": false"), saved());
    }

    @Test
    void aMouseButtonIsSavedByItsIdAndTurnsTheModOffAndOn() throws IOException {
        start("Inter");
        menu.go("keys");
        control(page().blocks, "toggle").<String>value().set("key.mouse.4");
        assertTrue(saved().contains("\"toggle\": \"key.mouse.4\""), saved());
        assertEquals(Collections.singletonMap(FontMenu.USE_OF_THE_KEY, "key.mouse.4"), new FontMenu(mod).keys());
        platform.pressMouseButton("key.mouse.4");
        mod.clientTick(false);
        assertFalse(new FontMenu(mod).isOn());
    }

    @Test
    void theIconsOfServersStayUnlessThePlayerReplacesThem() {
        start();
        menu.go("icons");
        control(page().blocks, "server_icons").choose(1);
        assertFalse(mod.config().keepPackGlyphs);
    }
}
