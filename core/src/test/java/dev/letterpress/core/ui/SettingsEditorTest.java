package dev.letterpress.core.ui;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsEditorTest {
    private static EditorDriver open(FakeHost host) {
        return EditorDriver.open(host, 480, 270);
    }

    private static List<String> fonts(Config config) {
        List<String> out = new ArrayList<String>();
        for (Layer layer : config.layers) out.add(layer.font);
        return out;
    }

    @Test
    void addingPickingTuningMovingAndRemovingGiveTheExpectedConfigs() {
        FakeHost host = new FakeHost();
        EditorDriver d = open(host);
        assertNotNull(d.find("No fonts yet"), "the empty stack explains itself: " + d.labels());

        d.click("Add font");
        assertEquals(Collections.singletonList(""), fonts(host.config), "Add font appends a layer at once");
        assertTrue(d.editor.picking(), "and opens the font picker");
        d.click("Inter");
        assertEquals(Collections.singletonList(""), fonts(host.config), "a family alone changes nothing");
        d.click("Medium");
        assertEquals(Collections.singletonList("Inter Medium"), fonts(host.config), "a face sets the face name");
        assertTrue(d.editor.picking(), "the picker stays open for the next try");
        d.click("Bold");
        assertEquals(Collections.singletonList("Inter Bold"), fonts(host.config));
        d.clickWidget("back");
        assertFalse(d.editor.picking());
        assertNotNull(d.find("Inter Bold"), "the layer shows its font: " + d.labels());

        d.slide(Knob.WEIGHT.id(), 1f);
        assertEquals(Tuning.MAX_WEIGHT, host.config.layers.get(0).tuning.weight);
        d.slide(Knob.WIDTH.id(), 0f);
        assertEquals(Tuning.MIN_WIDTH, host.config.layers.get(0).tuning.width);
        assertEquals(Tuning.DEFAULT.withWeight(Tuning.MAX_WEIGHT).withWidth(Tuning.MIN_WIDTH), host.config.layers.get(0).tuning);
        d.click("Reset");
        assertEquals(Tuning.DEFAULT, host.config.layers.get(0).tuning);
        assertEquals("Inter Bold", host.config.layers.get(0).font, "Reset keeps the font");

        d.click("Add font");
        d.click("DejaVu Serif");
        d.click("Regular");
        d.key(UiKey.ESCAPE);
        assertEquals(Arrays.asList("Inter Bold", "DejaVu Serif"), fonts(host.config), "a new font goes under the others");
        assertEquals(1, d.editor.selected(), "and is the selected one");

        d.clickWidget("layer.up");
        assertEquals(Arrays.asList("DejaVu Serif", "Inter Bold"), fonts(host.config));
        assertEquals(0, d.editor.selected(), "the selection moves with the layer");
        d.clickWidget("layer.down");
        assertEquals(Arrays.asList("Inter Bold", "DejaVu Serif"), fonts(host.config));

        d.clickWidget("layer.remove");
        assertEquals(2, host.config.layers.size(), "the first click arms the button");
        d.clickWidget("layer.remove");
        assertEquals(Collections.singletonList("Inter Bold"), fonts(host.config));
        assertEquals(0, d.editor.selected());
        assertSame(host.config, host.applied.get(host.applied.size() - 1));
        assertEquals(Config.defaults().withLayers(Collections.singletonList(new Layer("Inter Bold"))), host.config, "nothing else changed");
    }

    @Test
    void aSliderDragAppliesEachChangeAtOnce() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        Rect track = d.widget(Knob.SMOOTHING.id());
        int y = track.y + track.h / 2;
        d.press(d.along(Knob.SMOOTHING.id(), 0.5f), y);
        assertEquals(1, host.applied.size(), "the press applies");
        d.renderAt(d.along(Knob.SMOOTHING.id(), 0.5f), y);
        assertEquals(1, host.applied.size(), "a frame with no change applies nothing");
        d.renderAt(d.along(Knob.SMOOTHING.id(), 0.25f), y);
        d.renderAt(track.x - 50, y + 40);
        d.release();
        assertEquals(3, host.applied.size(), "each change of the drag applies");
        assertEquals(50, host.applied.get(0).layers.get(0).tuning.smoothing);
        assertEquals(25, host.applied.get(1).layers.get(0).tuning.smoothing);
        assertEquals(0, host.config.layers.get(0).tuning.smoothing, "the drag goes on outside of the track");
        assertNotNull(d.canvas.centers.get("0%"), "the slider shows the value: " + d.labels());
    }

    @Test
    void aClickThatEndsBeforeItsFrameLeavesNoDragBehind() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        Rect track = d.widget(Knob.SIZE.id());
        d.editor.mousePressed();
        d.editor.mouseReleased();
        d.renderAt(track.x, track.y + track.h / 2);
        assertEquals(Tuning.MIN_SIZE, host.config.layers.get(0).tuning.size, "the click moves the slider");

        Rect samples = d.editor.regions().get("preview");
        d.press(samples.right() - 2, samples.y + 2);
        assertEquals(Tuning.MIN_SIZE, host.config.layers.get(0).tuning.size, "a later press beside all widgets does not");
        assertEquals(1, host.applied.size());
    }

    @Test
    void theSizeMovesInHalvesAndTheBaselineInQuarters() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = EditorDriver.open(host, 960, 540);
        int halves = Knob.SIZE.maxSteps - Knob.SIZE.minSteps;
        d.slide(Knob.SIZE.id(), 9f / halves);
        assertEquals(Tuning.MIN_SIZE + 4.5f, host.config.layers.get(0).tuning.size);
        assertNotNull(d.canvas.centers.get("9.5"), "the value shows the half: " + d.labels());
        d.slide(Knob.SIZE.id(), 1f);
        assertEquals(Tuning.MAX_SIZE, host.config.layers.get(0).tuning.size);

        int quarters = Knob.BASELINE.maxSteps - Knob.BASELINE.minSteps;
        d.slide(Knob.BASELINE.id(), 17f / quarters);
        assertEquals(0.25f, host.config.layers.get(0).tuning.baseline);
        assertNotNull(d.canvas.centers.get("+0.25"), "the value shows the quarter: " + d.labels());
        d.slide(Knob.BASELINE.id(), 0f);
        assertEquals(-Tuning.MAX_BASELINE, host.config.layers.get(0).tuning.baseline);
    }

    @Test
    void theArrowKeysMoveTheLastSliderByOneStep() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.key(UiKey.RIGHT);
        assertTrue(host.applied.isEmpty(), "no slider was used yet");
        d.slide(Knob.SIZE.id(), 0f);
        d.key(UiKey.RIGHT);
        assertEquals(Tuning.MIN_SIZE + 0.5f, host.config.layers.get(0).tuning.size);
        d.key(UiKey.LEFT);
        d.key(UiKey.LEFT);
        assertEquals(Tuning.MIN_SIZE, host.config.layers.get(0).tuning.size, "the value stays in its range");

        d.clickWidget("color.hex");
        d.key(UiKey.RIGHT);
        assertEquals(Tuning.MIN_SIZE, host.config.layers.get(0).tuning.size, "a text field with the focus keeps the arrow keys for its cursor");
    }

    @Test
    void theSwitchesChangeTheirSettings() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.click("Enabled");
        assertFalse(host.config.enabled);
        assertNotNull(d.find("Off: "), "the header says that the mod is off: " + d.labels());
        d.click("Enabled");
        assertTrue(host.config.enabled);
        assertTrue(host.config.keepPackGlyphs);
        d.click("Keep pack icons");
        assertFalse(host.config.keepPackGlyphs);
        Rect toggle = d.widget("keep");
        d.editor.ui.tipDelay(0);
        d.renderAt(toggle.x + 2, toggle.y + 2);
        assertNotNull(d.find("icons of servers"), "the tooltip says what the switch protects: " + d.labels());
        assertEquals(3, host.applied.size());
    }

    @Test
    void theSearchFiltersTheFamiliesWithoutCase() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        assertNotNull(d.editor.textCursor(), "the search field has the focus when the picker opens");
        for (String family : host.catalog.families()) assertNotNull(d.canvas.centers.get(family), family + " shows: " + d.labels());
        assertNotNull(d.find("4 families"), d.labels().toString());

        d.type("dEJa");
        assertNotNull(d.canvas.centers.get("DejaVu Sans"), d.labels().toString());
        assertNotNull(d.canvas.centers.get("DejaVu Serif"), d.labels().toString());
        assertNull(d.canvas.centers.get("Pixel Operator"), "the search hides the other families");
        assertNotNull(d.find("2 families"), d.labels().toString());
        d.type("vu se");
        assertNull(d.canvas.centers.get("DejaVu Sans"));
        assertNotNull(d.find("1 family"), d.labels().toString());
        d.type("x");
        assertNotNull(d.find(FontPicker.NO_MATCH), d.labels().toString());
        for (int i = 0; i < 6; i++) d.key(UiKey.BACKSPACE);
        assertNotNull(d.find("2 families"), "a shorter text shows more again: " + d.labels());
        assertTrue(host.applied.isEmpty(), "the search changes no setting");
    }

    @Test
    void thePickerMarksFontFilesAndShowsTheFolder() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        assertNotNull(d.find(FontPicker.FOLDER), "the folder for font files shows: " + d.labels());
        assertEquals("config/letterpress/fonts", FontPicker.FOLDER);
        int[] tag = d.canvas.centers.get("file");
        assertNotNull(tag, "a family with a font file has the tag: " + d.labels());
        assertEquals(d.find("Pixel Operator")[1], tag[1], "in the row of that family");
        d.click("Pixel Operator");
        assertEquals(2, countOf(d, "file"), "the face of the file has the tag too");
        d.click("Regular");
        assertEquals("Pixel Operator", host.config.layers.get(0).font);
    }

    private static int countOf(EditorDriver d, String text) {
        int n = 0;
        for (RecordingCanvas.Text t : d.canvas.texts) if (t.text.equals(text)) n++;
        return n;
    }

    @Test
    void rescanAsksTheFontsAndScanningShows() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        assertNull(d.find(FontPicker.SCANNING));
        d.click("Rescan");
        assertEquals(1, host.rescans);
        host.scanning = true;
        d.render();
        assertNotNull(d.find(FontPicker.SCANNING), "says that the fonts are still being found: " + d.labels());
        d.click("Rescan");
        assertEquals(1, host.rescans, "no second scan while one runs");

        host.catalog = Catalog.EMPTY;
        d.render();
        assertNotNull(d.find("Looking for the fonts"), "an empty list says why: " + d.labels());
        host.scanning = false;
        d.render();
        assertNotNull(d.find("No fonts found"), d.labels().toString());
    }

    @Test
    void theFamilyListScrolls() {
        FakeHost host = FakeHost.with("Inter");
        host.catalog = FakeHost.catalog(60);
        EditorDriver d = open(host);
        d.clickWidget("font");
        assertNotNull(d.canvas.centers.get("Inter"), "the list opens at the family of the layer: " + d.labels());
        Rect bar = d.widget("families.bar");
        d.clickAt(bar.x + 2, bar.y);
        assertNotNull(d.canvas.centers.get("DejaVu Sans"), "the top of the list: " + d.labels());
        assertNull(d.canvas.centers.get("Inter"));
        int[] first = d.find("DejaVu Sans");
        d.scrollDownAt(first[0], first[1]);
        assertNull(d.canvas.centers.get("DejaVu Sans"), "the wheel moves the list: " + d.labels());
    }

    @Test
    void escapeLeavesTheFieldThenThePickerThenTheScreen() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        d.type("int");
        assertNotNull(d.find("1 family"), d.labels().toString());
        d.key(UiKey.ESCAPE);
        assertTrue(d.editor.picking());
        assertNotNull(d.find("4 families"), "the first Esc empties the search field: " + d.labels());
        assertNotNull(d.editor.textCursor(), "which keeps the focus");
        d.key(UiKey.ESCAPE);
        assertFalse(d.editor.picking(), "the second Esc leaves the picker");
        assertFalse(d.editor.isClosed());
        d.key(UiKey.ESCAPE);
        assertTrue(d.editor.isClosed(), "the third Esc closes the screen");
        assertTrue(host.applied.isEmpty());
    }

    @Test
    void escapeClosesTheColorPickerAndDisarmsRemoveFirst() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("color.swatch");
        d.widget("color.sv");
        d.key(UiKey.ESCAPE);
        assertFalse(d.hasWidget("color.sv"), "Esc closes the color picker");
        assertFalse(d.editor.isClosed());

        d.clickWidget("layer.remove");
        d.key(UiKey.ESCAPE);
        assertFalse(d.editor.isClosed(), "Esc takes the armed button back");
        d.clickWidget("layer.remove");
        assertEquals(1, host.config.layers.size(), "which then needs two clicks again");

        d.clickWidget("color.hex");
        assertNotNull(d.editor.textCursor());
        d.key(UiKey.ESCAPE);
        assertNull(d.editor.textCursor(), "Esc leaves the color field");
        assertFalse(d.editor.isClosed());
        d.key(UiKey.ESCAPE);
        assertTrue(d.editor.isClosed());
    }

    @Test
    void doneClosesTheScreen() {
        EditorDriver d = open(new FakeHost());
        assertFalse(d.editor.isClosed());
        d.click("Done");
        assertTrue(d.editor.isClosed());
    }

    @Test
    void eachStatusHasItsMarkAndItsTooltip() {
        FakeHost host = FakeHost.with("Loading Font", "Fine Font", "Missing Font", "Blocked Font", "Broken Font");
        host.status = FakeHost.statuses(LayerStatus.State.LOADING, LayerStatus.State.OK, LayerStatus.State.NOT_FOUND, LayerStatus.State.BLOCKED,
                LayerStatus.State.FAILED);
        String[] tips = {"Loading.", null, "Not found. Select it", "Blocked. Select it", "Did not load. Select it"};
        EditorDriver d = open(host);
        d.editor.ui.tipDelay(0);
        Rect first = d.widget("layer.1");
        for (int i = 0; i < 5; i++) {
            LayerStatus.State state = host.status.get(i).state;
            int rowY = first.y + (i - 1) * (d.widget("layer.2").y - first.y);
            d.renderAt(first.x + first.w / 2, rowY + first.h / 2);
            Rect mark = new Rect(first.x + Ui.INSET, rowY, StatusMark.SIZE, first.h);
            assertTrue(hasFillInside(d, mark, StatusMark.color(state)), "the mark of " + state);
            if (tips[i] == null) assertFalse(hasFill(d, Ui.TOOLTIP), "a font that draws needs no tooltip: " + d.labels());
            else assertNotNull(d.find(tips[i]), "the tooltip of " + state + ": " + d.labels());
        }
    }

    private static boolean hasFill(EditorDriver d, int argb) {
        for (RecordingCanvas.Fill fill : d.canvas.fills) if (fill.argb == argb) return true;
        return false;
    }

    private static boolean hasFillInside(EditorDriver d, Rect area, int argb) {
        for (RecordingCanvas.Fill fill : d.canvas.fills) if (fill.argb == argb && fill.inside(area)) return true;
        return false;
    }

    @Test
    void theMarksOfTheStatesDiffer() {
        List<String> seen = new ArrayList<String>();
        for (LayerStatus.State state : LayerStatus.State.values()) {
            RecordingCanvas canvas = new RecordingCanvas(20, 20);
            Ui ui = new Ui(() -> "", ScreenInput.NONE);
            ui.begin(canvas, -1, -1);
            StatusMark.draw(ui, 5, 5, state);
            ui.end();
            String shape = canvas.fills.toString();
            assertFalse(seen.contains(shape), state + " looks like another state");
            seen.add(shape);
            Rect square = new Rect(5, 5, StatusMark.SIZE, StatusMark.SIZE);
            for (RecordingCanvas.Fill fill : canvas.fills) assertTrue(fill.inside(square), state + " stays in its square");
        }
    }

    @Test
    void unblockTakesTheFontOffTheBlockedList() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
        host.config = host.config.withBlocked(Arrays.asList("Other Font", "dejavu sans"));
        host.status = Arrays.asList(new LayerStatus(LayerStatus.State.OK, null, null),
                new LayerStatus(LayerStatus.State.BLOCKED, null, "The game stopped while \"DejaVu Sans\" loaded."));
        EditorDriver d = open(host);
        assertNull(d.find("Unblock"), "the selected layer draws: " + d.labels());
        d.click("DejaVu Sans");
        assertEquals(1, d.editor.selected());
        assertNotNull(d.canvas.centers.get("Blocked"), "the layer says that it does not draw: " + d.labels());
        assertNotNull(d.find("The game stopped"), "and why: " + d.labels());
        d.click("Unblock");
        assertEquals(Collections.singletonList("Other Font"), host.config.blocked);
        assertEquals(Arrays.asList("Inter", "DejaVu Sans"), fonts(host.config));
    }

    @Test
    void aFailedLayerShowsTheReasonOfTheLoader() {
        FakeHost host = FakeHost.with("Broken");
        host.status = Collections.singletonList(new LayerStatus(LayerStatus.State.FAILED, null, "The file is not a font."));
        EditorDriver d = open(host);
        assertNotNull(d.find("The file is not a font."), d.labels().toString());
        assertNull(d.find("Unblock"));
        host.status = Collections.<LayerStatus>emptyList();
        d.render();
        assertNotNull(d.find("The file is not a font."), "the reason stays while the fonts load again: " + d.labels());
        FakeHost fresh = FakeHost.with("Broken");
        fresh.status = Collections.<LayerStatus>emptyList();
        assertNull(open(fresh).find("Did not load"), "before the first answer there is no notice");
    }

    @Test
    void twoFontsOfOneFaceNameAreChosenApart() {
        FontEntry older = new FontEntry("Inter Regular", "Inter", "Inter-3.19.ttf", false, false);
        FontEntry newer = new FontEntry("Inter Regular", "Inter", "Inter-4.0.ttf", false, false);
        FontEntry shadowed = new FontEntry("Inter Regular", "Inter", null, false, false);
        FakeHost host = FakeHost.with("Inter Bold");
        host.catalog = new Catalog(Arrays.asList(new FontEntry("Inter Bold", "Inter", null, true, false), older, newer, shadowed));
        EditorDriver d = open(host);
        d.clickWidget("font");
        assertEquals(2, countOf(d, "Regular"), "a font that no name reaches has no row: " + d.labels());

        Rect newerRow = d.widget("face.2");
        d.clickWidget("face.2");
        assertSame(newer, host.catalog.find(host.config.layers.get(0).font), "the second file of the face name is chosen by its file name");
        assertTrue(d.canvas.filled(newerRow.x, newerRow.y + 2, Ui.ACCENT), "and its row has the mark");
        d.clickWidget("face.1");
        assertEquals("Inter Regular", host.config.layers.get(0).font, "the font that the face name finds keeps the face name");
        assertSame(older, host.catalog.find(host.config.layers.get(0).font));
    }

    @Test
    void theSearchTakesNoFormatCodeAndNoHalfCharacter() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        d.type("in\u00a7t\ud83d\ude00er");
        assertNotNull(d.find("1 family"), "the field holds \"inter\": " + d.labels());
    }

    @Test
    void theNoticeStaysWhileTheFontsLoadAgain() {
        FakeHost host = FakeHost.with("Missing");
        host.status = FakeHost.statuses(LayerStatus.State.NOT_FOUND);
        host.statusAfterApply = FakeHost.statuses(LayerStatus.State.LOADING);
        EditorDriver d = open(host);
        Rect before = d.widget(Knob.SIZE.id());
        int[] notice = d.find("Not found");
        d.slide(Knob.SIZE.id(), 1f);
        assertEquals(Tuning.MAX_SIZE, host.config.layers.get(0).tuning.size, "the press keeps its value in the frame that loads the fonts again");
        assertEquals(1, host.applied.size());
        Rect after = d.widget(Knob.SIZE.id());
        assertArrayEquals(new int[]{before.x, before.y, before.w}, new int[]{after.x, after.y, after.w}, "the rows stay where they are");
        assertArrayEquals(notice, d.find("Not found"), "under the notice of the last answer: " + d.labels());
    }

    @Test
    void unblockTakesTheNoticeAwayAtOnce() {
        FakeHost host = FakeHost.with("Inter");
        host.config = host.config.withBlocked(Collections.singletonList("Inter"));
        host.status = FakeHost.statuses(LayerStatus.State.BLOCKED);
        host.statusAfterApply = FakeHost.statuses(LayerStatus.State.LOADING);
        EditorDriver d = open(host);
        d.click("Unblock");
        assertTrue(host.config.blocked.isEmpty());
        assertNull(d.find("Blocked"), "the unblocked font loads: " + d.labels());
    }

    @Test
    void unblockLeavesAnotherFaceOfTheFamilyBlocked() {
        FakeHost host = FakeHost.with("DejaVu Sans", "DejaVu Sans Bold");
        host.config = host.config.withBlocked(Arrays.asList("DejaVu Sans", "DejaVu Sans Bold"));
        host.status = Arrays.asList(
                new LayerStatus(LayerStatus.State.BLOCKED, host.catalog.find("DejaVu Sans"), FakeHost.reason(LayerStatus.State.BLOCKED)),
                new LayerStatus(LayerStatus.State.BLOCKED, host.catalog.find("DejaVu Sans Bold"), FakeHost.reason(LayerStatus.State.BLOCKED)));
        EditorDriver d = open(host);
        d.click("DejaVu Sans Bold");
        d.click("Unblock");
        assertEquals(Collections.singletonList("DejaVu Sans"), host.config.blocked);
    }

    @Test
    void aRemovedLayerLeavesNothingToTheLayerThatTakesItsPlace() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
        EditorDriver d = open(host);
        d.slide(Knob.SIZE.id(), 0f);
        d.clickWidget("color.swatch");
        d.widget("color.sv");
        d.clickWidget("layer.remove");
        d.clickWidget("layer.remove");
        assertEquals(Collections.singletonList("DejaVu Sans"), fonts(host.config));
        assertFalse(d.hasWidget("color.sv"), "the color picker of the removed layer is closed");
        int applied = host.applied.size();
        d.key(UiKey.RIGHT);
        assertEquals(applied, host.applied.size(), "and its last slider is forgotten");
    }

    @Test
    void layersFromOutsideEndWhatThePlayerHadStarted() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
        EditorDriver d = EditorDriver.open(host, 960, 540);
        d.slide(Knob.SIZE.id(), 0f);
        d.clickWidget("color.swatch");
        Rect track = d.widget(Knob.WEIGHT.id());
        d.press(track.x, track.y + track.h / 2);
        Config outside = Config.defaults().withLayers(Arrays.asList(new Layer("DejaVu Serif"), new Layer("Pixel Operator")));
        host.config = outside;
        host.applied.clear();
        d.renderAt(track.x + track.w - 1, track.y + track.h / 2);
        d.release();
        assertFalse(d.hasWidget("color.sv"), "the color picker is closed");
        d.key(UiKey.RIGHT);
        assertTrue(host.applied.isEmpty(), "the drag and the last slider are forgotten");

        d.clickWidget("layer.remove");
        Config other = Config.defaults().withLayers(Arrays.asList(new Layer("Pixel Operator"), new Layer("DejaVu Serif")));
        host.config = other;
        d.render();
        d.clickWidget("layer.remove");
        assertEquals(other, host.config, "the armed button too");
    }

    @Test
    void aDragKeepsItsPlaceWhenTheRowsMoveUnderThePointer() {
        FakeHost host = FakeHost.with("Broken");
        EditorDriver d = EditorDriver.open(host, 960, 540);
        d.clickWidget("color.swatch");
        Rect square = d.widget("color.sv");
        int x = square.x + square.w / 2, y = square.y + square.h - 4;
        d.press(x, y);
        int pressed = host.config.layers.get(0).tuning.color;
        assertEquals(1, host.applied.size());

        host.status = Collections.singletonList(new LayerStatus(LayerStatus.State.FAILED, null, "The file is not a font."));
        d.renderAt(x, y);
        assertTrue(d.widget("color.sv").y > square.y, "the notice moved the rows down");
        assertEquals(pressed, host.config.layers.get(0).tuning.color, "a pointer that rests keeps the color");
        assertEquals(1, host.applied.size());
        d.renderAt(x, y - 4);
        d.release();
        assertEquals(2, host.applied.size(), "and the drag goes on from the place of the press");
        assertTrue(host.config.layers.get(0).tuning.color > pressed, "four pixels up is a little brighter");
    }

    @Test
    void theRangesShowAsASummaryThatIsNotEdited() {
        assertEquals("U+0000-024F, U+0041, U+1F600-1F64F",
                LayerPanel.ranges(Arrays.asList(new Range(0, 0x24F), new Range(0x41, 0x41), new Range(0x1F600, 0x1F64F))));
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
        host.config = host.config.withLayer(0, new Layer("Inter", Tuning.DEFAULT, Arrays.asList(new Range(0, 0x24F), new Range(0x400, 0x4FF))));
        EditorDriver d = open(host);
        int[] at = d.find("U+0000-024F, U+0400-04FF");
        assertNotNull(at, "the ranges show: " + d.labels());
        assertNotNull(d.canvas.centers.get("Characters"), "under a plain name: " + d.labels());
        d.editor.ui.tipDelay(0);
        d.renderAt(at[0], at[1]);
        assertNotNull(d.find("config file"), "the tooltip says where ranges are edited: " + d.labels());
        d.clickAt(at[0], at[1]);
        assertTrue(host.applied.isEmpty());
        d.click("DejaVu Sans");
        assertNull(d.find("Characters"), "a layer for all characters has no such row: " + d.labels());
    }

    @Test
    void theColorComesFromTheFieldAndThePicker() {
        FakeHost host = FakeHost.with("Inter");
        host.clipboard = "#FFD080";
        EditorDriver d = open(host);
        assertNotNull(d.find("#FFFFFF"), d.labels().toString());
        d.clickWidget("color.hex");
        d.key(UiKey.SELECT_ALL);
        d.type("#12");
        assertTrue(host.applied.isEmpty(), "a text that is no color changes nothing");
        d.type("3");
        assertEquals(0x112233, host.config.layers.get(0).tuning.color, "the short form");
        d.type("456");
        assertEquals(0x123456, host.config.layers.get(0).tuning.color);
        d.key(UiKey.SELECT_ALL);
        d.key(UiKey.PASTE);
        assertEquals(0xFFD080, host.config.layers.get(0).tuning.color, "the paste comes from the clipboard of the host");

        d.clickWidget("color.swatch");
        Rect square = d.widget("color.sv");
        d.clickAt(square.x, square.y + square.h - 1);
        assertEquals(0x000000, host.config.layers.get(0).tuning.color, "the bottom of the square is black");
        d.clickWidget("color.pal.0");
        assertEquals(0xFFFFFF, host.config.layers.get(0).tuning.color);
        assertEquals(Tuning.DEFAULT, host.config.layers.get(0).tuning);
    }

    @Test
    void anEditOfTheFileWinsOverTheChangeThatMeetsIt() {
        for (String widget : new String[]{"enabled", "keep", "reset", "layer.up", Knob.SMOOTHING.id()}) {
            for (int layersLeft = 0; layersLeft < 3; layersLeft++) {
                FakeHost host = FakeHost.with("Inter", "DejaVu Sans", "Pixel Operator");
                EditorDriver d = open(host);
                d.click("Pixel Operator");
                d.slide(Knob.SIZE.id(), 0f);
                Config edited = Config.defaults().withLayers(host.config.layers.subList(0, layersLeft));
                host.editedFile = edited;
                host.applied.clear();
                d.clickWidget(widget);
                String what = widget + " with " + layersLeft + " layers in the file";
                assertEquals(edited, host.config, what);
                assertTrue(host.applied.isEmpty(), what);
                assertEquals(layersLeft - 1, d.editor.selected(), "the selection is a layer of the file, " + what);
                assertEquals(layersLeft == 0, d.find("No fonts yet") != null, what + ": " + d.labels());
            }
        }
    }

    @Test
    void addFontOpensNoPickerWhenTheFileTookItsPlace() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        Config edited = FakeHost.with("Inter", "DejaVu Serif").config;
        host.editedFile = edited;
        d.click("Add font");
        assertFalse(d.editor.picking(), "no layer was added, so there is none to choose a font for");
        assertEquals(0, d.editor.selected());
        assertEquals(edited, host.config);
    }

    @Test
    void thePickerClosesWhenAChangeMeetsAFileWithoutItsLayer() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        host.editedFile = Config.defaults();
        d.clickWidget("enabled");
        assertFalse(d.editor.picking());
        assertNotNull(d.find("No fonts yet"), d.labels().toString());
    }

    @Test
    void thePickerClosesWhenTheFileGetsOtherLayers() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans", "Pixel Operator");
        EditorDriver d = open(host);
        d.click("Pixel Operator");
        d.clickWidget("font");
        host.config = FakeHost.with("Inter", "DejaVu Serif").config;
        d.render();
        assertFalse(d.editor.picking(), "the next choice would replace the font of another layer");
    }

    @Test
    void typingIntoTheColorFieldReplacesTheColor() {
        FakeHost host = FakeHost.with("Inter");
        host.clipboard = "#FF8000";
        EditorDriver d = open(host);
        d.clickWidget("color.hex");
        d.type("80FF00");
        assertEquals(0x80FF00, host.config.layers.get(0).tuning.color, "after a click");
        d.key(UiKey.ENTER);
        d.clickWidget("color.swatch");
        d.key(UiKey.TAB);
        d.clickWidget("color.hex");
        d.key(UiKey.PASTE);
        assertEquals(0xFF8000, host.config.layers.get(0).tuning.color, "also by a paste");
        d.clickWidget("color.hex");
        d.key(UiKey.BACKSPACE);
        assertNotNull(d.find("#FF800"), "a click in the field that has the focus sets the cursor: " + d.labels());
    }

    @Test
    void aShortWindowScrollsTheStackToANewLayer() {
        String[] names = new String[Config.MAX_LAYERS - 1];
        Arrays.fill(names, "Inter");
        FakeHost host = FakeHost.with(names);
        EditorDriver d = EditorDriver.open(host, 320, 200);
        LayoutCheck.check(d, "short window");
        d.widget("layers.bar");
        d.click("Add font");
        d.click("DejaVu Serif");
        d.click("Regular");
        d.clickWidget("back");
        assertEquals(Config.MAX_LAYERS - 1, d.editor.selected());
        assertNotNull(d.find("DejaVu Serif"), "the list shows the new layer, which is the selected one: " + d.labels());
        d.widget("layer.up");
        LayoutCheck.check(d, "short window, scrolled");
        Rect bar = d.widget("layers.bar");
        d.clickAt(bar.x + 2, bar.y);
        assertFalse(d.hasWidget("layer.up"), "the player can scroll away from the selected layer");
        d.render();
        assertFalse(d.hasWidget("layer.up"), "and the list stays there");
    }

    @Test
    void aFullStackTakesNoMoreFonts() {
        String[] names = new String[Config.MAX_LAYERS];
        Arrays.fill(names, "Inter");
        FakeHost host = FakeHost.with(names);
        EditorDriver d = open(host);
        d.click("Add font");
        assertTrue(host.applied.isEmpty());
        assertFalse(d.editor.picking());
    }

    @Test
    void aChangeFromOutsideShowsInTheNextFrameAndIsNotWrittenOver() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans", "Pixel Operator");
        EditorDriver d = open(host);
        d.click("Pixel Operator");
        assertEquals(2, d.editor.selected());

        Config outside = Config.defaults().withEnabled(false).withKeepPackGlyphs(false)
                .withLayers(Arrays.asList(new Layer("DejaVu Serif"), new Layer("Inter", Tuning.DEFAULT.withSlant(7), null)));
        host.config = outside;
        d.render();
        assertEquals(1, d.editor.selected(), "the selection stays in the layer list");
        assertNotNull(d.find("Inter"), "the screen shows the new config: " + d.labels());
        assertNotNull(d.find("Off: "), d.labels().toString());
        d.slide(Knob.WEIGHT.id(), 0f);
        Config expected = outside.withLayer(1, new Layer("Inter", Tuning.DEFAULT.withSlant(7).withWeight(-Tuning.MAX_WEIGHT), null));
        assertEquals(expected, host.config, "a change of the screen starts from the config of the mod");

        host.config = Config.defaults();
        d.render();
        assertEquals(-1, d.editor.selected());
        assertNotNull(d.find("No fonts yet"), d.labels().toString());
        assertEquals(1, host.applied.size(), "drawing applies nothing");
    }

    @Test
    void thePickerClosesWhenItsLayerGoesAway() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        assertTrue(d.editor.picking());
        host.config = Config.defaults();
        d.render();
        assertFalse(d.editor.picking());
        assertNotNull(d.find("No fonts yet"), d.labels().toString());
    }

    @Test
    void theSampleTextShowsTheStylesAndOtherScripts() {
        EditorDriver d = open(new FakeHost());
        for (String code : new String[]{"\u00a7l", "\u00a7o", "\u00a7n", "\u00a7m", "\u00a7c", "\u00a7a", "\u00a79"}) {
            assertNotNull(d.find(code), "the format code " + code.charAt(1) + " shows: " + d.labels());
        }
        assertNotNull(d.find("0123456789"), d.labels().toString());
        boolean otherScript = false;
        for (String text : d.labels()) for (char c : text.toCharArray()) otherScript |= c >= 0x400;
        assertTrue(otherScript, "a sample is in another script: " + d.labels());
    }

    @Test
    void theHarnessSeesTheTextFields() {
        final List<String> fields = new ArrayList<String>();
        ScreenInput input = new ScreenInput() {
            @Override public boolean active() { return false; }
            @Override public Canvas beginFrame(Canvas canvas, Ui ui) { return canvas; }
            @Override public int x(int mouseX) { return mouseX; }
            @Override public int y(int mouseY) { return mouseY; }
            @Override public void endFrame(Ui ui) {}
            @Override public void drawBegin() { fields.clear(); }
            @Override public void fieldText(String id, String text) { fields.add(id + "=" + text); }
        };
        EditorDriver d = EditorDriver.open(new SettingsEditor(FakeHost.with("Inter"), input), new RecordingCanvas(480, 270));
        assertEquals(Collections.singletonList("color.hex=#FFFFFF"), fields);
        d.clickWidget("font");
        d.type("pix");
        assertEquals(Collections.singletonList("search=pix"), fields);
        int[] cursorSize = Arrays.copyOfRange(d.editor.textCursor(), 2, 4);
        assertArrayEquals(new int[]{1, Ui.GAME_LINE + 1}, cursorSize, "the cursor is given as x, y, width, height");
    }
}
