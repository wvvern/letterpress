package dev.letterpress.core.ui;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyboardTest {
    private static EditorDriver open(FakeHost host) {
        return EditorDriver.open(host, 480, 270);
    }

    private static String focused(EditorDriver d) {
        for (String id : d.editor.ui.widgets().keySet()) if (d.editor.ui.isFocused(id)) return id;
        return null;
    }

    private static void keys(EditorDriver d, UiKey key, int times) {
        for (int i = 0; i < times; i++) d.key(key);
    }

    private static boolean ringAround(EditorDriver d, String id) {
        Rect r = d.widget(id);
        return d.canvas.filled(r.x + r.w / 2, r.y - 1, Ui.TEXT) && d.canvas.filled(r.x - 1, r.y + r.h / 2, Ui.TEXT)
                && d.canvas.filled(r.x + r.w / 2, r.bottom(), Ui.TEXT) && d.canvas.filled(r.right(), r.y + r.h / 2, Ui.TEXT);
    }

    @Test
    void tabGoesFromGroupToGroupInTheOrderOfReading() {
        EditorDriver d = open(FakeHost.with("Inter", "DejaVu Sans"));
        assertNull(focused(d), "nothing has the focus when the screen opens");
        String[] stops = {"enabled", "done", "layer.0", "add", "keep", "font", Knob.SIZE.id(), "color.swatch", Knob.WARMTH.id(), "enabled"};
        for (String stop : stops) {
            d.key(UiKey.TAB);
            assertEquals(stop, focused(d), "Tab stops");
            assertTrue(ringAround(d, stop), "and the widget with the focus has a ring: " + stop);
        }
    }

    @Test
    void theArrowsGoThroughEveryWidget() {
        EditorDriver d = open(FakeHost.with("Inter", "DejaVu Sans"));
        keys(d, UiKey.TAB, 7);
        assertEquals(Knob.SIZE.id(), focused(d));
        d.key(UiKey.DOWN);
        assertEquals(Knob.WEIGHT.id(), focused(d), "Down goes to the next slider");
        d.key(UiKey.UP);
        d.key(UiKey.UP);
        assertEquals("font", focused(d), "and Up goes back, out of the group too");
        keys(d, UiKey.TAB, 2);
        assertEquals("color.swatch", focused(d));
        d.key(UiKey.DOWN);
        assertEquals("color.hex", focused(d));
        assertNotNull(d.editor.textCursor(), "a text field with the focus takes the typing");
    }

    @Test
    void aPressOfTheMouseTakesTheRingAway() {
        EditorDriver d = open(FakeHost.with("Inter"));
        keys(d, UiKey.TAB, 2);
        assertTrue(ringAround(d, "done"));
        d.slide(Knob.WEIGHT.id(), 0.75f);
        assertEquals(Knob.WEIGHT.id(), focused(d), "a clicked slider has the focus");
        assertFalse(ringAround(d, Knob.WEIGHT.id()), "and no ring");
        assertFalse(ringAround(d, "done"));
    }

    @Test
    void enterAndSpacePressTheWidgetWithTheRing() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        keys(d, UiKey.TAB, 5);
        assertEquals("keep", focused(d));
        d.key(UiKey.ENTER);
        assertFalse(host.config.keepPackGlyphs, "Enter flips the switch");
        d.type(" ");
        assertTrue(host.config.keepPackGlyphs, "and so does Space");
        keys(d, UiKey.UP, 1);
        assertEquals("add", focused(d));
        d.key(UiKey.ENTER);
        assertTrue(d.editor.picking(), "Enter on Add font opens the list of fonts");
        assertEquals(2, host.config.layers.size());
    }

    @Test
    void theArrowsStepTheSliderWithTheFocus() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        keys(d, UiKey.TAB, 6);
        keys(d, UiKey.DOWN, 2);
        assertEquals(Knob.WEIGHT.id(), focused(d));
        keys(d, UiKey.RIGHT, 3);
        assertEquals(3, host.config.layers.get(0).tuning.weight);
        d.key(UiKey.LEFT);
        assertEquals(2, host.config.layers.get(0).tuning.weight);
        assertEquals(Tuning.DEFAULT.withWeight(2), host.config.layers.get(0).tuning, "no other slider moves");
    }

    @Test
    void theKeysOfOneFrameActOneAfterAnother() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        for (int i = 0; i < 3; i++) d.editor.keyPressed(UiKey.TAB);
        d.render();
        assertEquals("layer.0", focused(d), "three presses of Tab between two frames go three stops");
        for (int i = 0; i < 4; i++) d.editor.keyPressed(UiKey.TAB);
        d.editor.keyPressed(UiKey.DOWN);
        for (int i = 0; i < 3; i++) d.editor.keyPressed(UiKey.RIGHT);
        d.render();
        d.render();
        d.render();
        assertEquals(Knob.WEIGHT.id(), focused(d));
        assertEquals(3, host.config.layers.get(0).tuning.weight, "and each key acts on what the key before it left");
    }

    @Test
    void theListOfFamiliesFollowsTheFocus() {
        FakeHost host = FakeHost.with("Inter");
        host.catalog = FakeHost.catalog(60);
        EditorDriver d = EditorDriver.open(host, 320, 240);
        d.clickWidget("font");
        assertNotNull(d.editor.textCursor(), "the search has the focus when the list opens");
        d.key(UiKey.ENTER);
        assertEquals("family.0", focused(d), "Enter in the search goes to the first family");
        assertNotNull(d.find("Regular"), "and shows its styles: " + d.labels());
        for (int i = 1; i <= 40; i++) {
            d.key(UiKey.DOWN);
            assertEquals("family." + i, focused(d), "Down goes one family down, past the end of the part in view");
        }
        d.key(UiKey.ENTER);
        assertNotNull(d.canvas.centers.get("Extra 36"), "the list has moved with the focus: " + d.labels());
        keys(d, UiKey.UP, 40);
        assertEquals("family.0", focused(d), "and back up");
        assertTrue(host.applied.isEmpty(), "walking through the families changes no setting");
    }

    @Test
    void theStackFollowsTheFocusInAShortWindow() {
        String[] fonts = new String[Config.MAX_LAYERS - 1];
        Arrays.fill(fonts, "Inter");
        FakeHost host = FakeHost.with(fonts);
        host.status = Collections.nCopies(fonts.length, FakeHost.statuses(LayerStatus.State.NOT_FOUND).get(0));
        EditorDriver d = EditorDriver.open(host, 320, 240);
        keys(d, UiKey.TAB, 3);
        assertEquals("layer.0", focused(d));
        for (int i = 0; i < 12 && !"add".equals(focused(d)); i++) {
            d.key(UiKey.DOWN);
            assertNotNull(focused(d), "the focus stays on a widget in view");
        }
        assertEquals("add", focused(d), "Down reaches the button under the list");
    }

    @Test
    void escapeEmptiesTheSearchBeforeItLeaves() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = open(host);
        d.clickWidget("font");
        d.type("deja");
        assertNotNull(d.find("2 families"), d.labels().toString());
        d.key(UiKey.ESCAPE);
        assertTrue(d.editor.picking());
        assertNotNull(d.find("4 families"), "the first Esc shows all families again: " + d.labels());
        d.key(UiKey.ESCAPE);
        assertFalse(d.editor.picking(), "the second leaves the list");
        assertEquals("font", focused(d), "and the focus is back on the button that opened it");
        assertFalse(d.editor.isClosed());
        d.key(UiKey.ESCAPE);
        assertTrue(d.editor.isClosed(), "the third closes the screen");
    }

    @Test
    void enterOnAnotherWidgetDisarmsTheRemoveButton() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
        EditorDriver d = open(host);
        keys(d, UiKey.TAB, 3);
        keys(d, UiKey.DOWN, 2);
        assertEquals("layer.remove", focused(d));
        d.key(UiKey.ENTER);
        d.key(UiKey.DOWN);
        assertEquals("layer.1", focused(d));
        d.key(UiKey.ENTER);
        assertEquals(1, d.editor.selected());
        keys(d, UiKey.DOWN, 2);
        assertEquals("layer.remove", focused(d));
        d.key(UiKey.ENTER);
        assertEquals(2, host.config.layers.size(), "the first Enter on the button of this row only arms it");
        d.key(UiKey.ENTER);
        assertEquals(1, host.config.layers.size());
    }

    @Test
    void theFocusStaysOnAButtonThatItsPressSwitchesOff() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
        EditorDriver d = open(host);
        d.click("DejaVu Sans");
        for (int i = 0; i < 12 && !"layer.up".equals(focused(d)); i++) d.key(UiKey.DOWN);
        d.key(UiKey.ENTER);
        assertEquals(0, d.editor.selected(), "the layer is at the top");
        assertEquals("layer.up", focused(d));
        assertTrue(ringAround(d, "layer.up"));
        int applied = host.applied.size();
        d.key(UiKey.ENTER);
        assertEquals(applied, host.applied.size(), "and the button does nothing");
        d.key(UiKey.DOWN);
        assertEquals("layer.down", focused(d), "and the next key goes on from there");
    }

    @Test
    void aListWithOneRowInViewKeepsItsFocus() {
        FakeHost host = FakeHost.with("Inter", "DejaVu Sans", "DejaVu Serif");
        host.config = host.config.withLayer(0, host.config.layers.get(0).withTuning(Tuning.DEFAULT.withSize(Tuning.MAX_SIZE)));
        EditorDriver d = EditorDriver.open(host, new RecordingCanvas(320, 180, 11, Tuning.MAX_SIZE));
        assertFalse(d.hasWidget("layer.1"), "one row is in view: " + d.editor.ui.widgets());
        keys(d, UiKey.TAB, 3);
        assertEquals("layer.0", focused(d));
        assertTrue(ringAround(d, "layer.0"));
    }
}
