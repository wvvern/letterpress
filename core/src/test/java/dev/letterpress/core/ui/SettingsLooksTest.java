package dev.letterpress.core.ui;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsLooksTest {
    private static final int[][] SIZES = {{320, 240}, {427, 240}, {480, 270}, {640, 360}, {960, 540}};
    private static final int POINTER_W = 12, POINTER_H = 18;
    private static final String[] BUTTONS = {
        "enabled", "done", "add", "keep", "font", "reset", "layer.up", "layer.remove", "color.swatch", "color.hex",
    };
    private static final String FORMAT_CODE = "\u00a7";

    private static String at(int[] size) {
        return " at " + size[0] + "x" + size[1];
    }

    private static Rect tooltip(EditorDriver d) {
        for (RecordingCanvas.Fill f : d.canvas.fills) {
            if (f.argb == Ui.TOOLTIP) return new Rect(f.x0 - 1, f.y0 - 1, f.x1 - f.x0 + 2, f.y1 - f.y0 + 2);
        }
        return null;
    }

    private static Rect tooltipAt(EditorDriver d, int x, int y, String what) {
        d.editor.ui.tipDelay(0);
        d.renderAt(x, y);
        Rect tip = tooltip(d);
        assertNotNull(tip, "a tooltip shows for " + what);
        assertTrue(LayoutCheck.inside(tip, d.editor.regions().get("panel")), "the tooltip of " + what + " stays in the panel");
        assertFalse(LayoutCheck.overlap(tip, new Rect(x, y, POINTER_W, POINTER_H)), "the tooltip of " + what + " is clear of the pointer");
        return tip;
    }

    private static List<Integer> colorsOver(EditorDriver d, Rect widget) {
        List<Integer> colors = new ArrayList<Integer>();
        for (RecordingCanvas.Fill f : d.canvas.fills) {
            if (f.x0 < widget.right() && widget.x < f.x1 && f.y0 < widget.bottom() && widget.y < f.y1) colors.add(f.argb);
        }
        return colors;
    }

    private static int smallFillsInside(EditorDriver d, Rect widget) {
        int count = 0;
        for (RecordingCanvas.Fill f : d.canvas.fills) {
            if (f.inside(widget) && f.x1 - f.x0 < widget.w - 2 && f.y1 - f.y0 < widget.h - 2) count++;
        }
        return count;
    }

    private static boolean accentOnTrack(EditorDriver d, String id, float fraction) {
        Rect track = d.widget(id);
        for (int y = track.y; y < track.bottom(); y++) if (d.canvas.filled(d.along(id, fraction), y, Ui.ACCENT)) return true;
        return false;
    }

    @Test
    void theTooltipOfASliderCoversNoSliderAndNotItsLabel() {
        for (int[] size : SIZES) {
            for (Knob knob : Knob.values()) {
                EditorDriver d = EditorDriver.open(FakeHost.with("Inter", "DejaVu Sans"), size[0], size[1]);
                int[] label = d.canvas.centers.get(knob.label);
                assertNotNull(label, knob.label + " shows" + at(size));
                Rect tip = tooltipAt(d, label[0], label[1], knob.label + at(size));
                assertNotNull(d.find(knob.tip.substring(0, 8)), "it explains the slider: " + d.labels());
                for (Knob other : Knob.values()) {
                    assertFalse(LayoutCheck.overlap(tip, d.widget(other.id())), "the tooltip of " + knob.label + " covers " + other.label + at(size));
                }
                for (RecordingCanvas.Text text : d.canvas.texts) {
                    if (text.text.equals(knob.label)) assertFalse(LayoutCheck.overlap(tip, text.rect()), "the tooltip covers its label" + at(size));
                }
            }
        }
    }

    @Test
    void theTooltipOfASliderCoversNoTextOfTheScreen() {
        for (int[] size : SIZES) {
            for (Knob knob : Knob.values()) {
                EditorDriver d = EditorDriver.open(FakeHost.with("Inter", "DejaVu Sans", "Pixel Operator", "Unifont"), size[0], size[1]);
                List<Rect> texts = new ArrayList<Rect>();
                for (RecordingCanvas.Text text : d.canvas.texts) texts.add(text.rect());
                int[] label = d.canvas.centers.get(knob.label);
                Rect tip = tooltipAt(d, label[0], label[1], knob.label + at(size));
                for (Rect text : texts) assertFalse(LayoutCheck.overlap(tip, text), "the tooltip of " + knob.label + " covers a text" + at(size));
            }
        }
    }

    @Test
    void theTooltipOfAButtonIsClearOfTheButton() {
        for (int[] size : SIZES) {
            for (String id : BUTTONS) {
                EditorDriver d = EditorDriver.open(FakeHost.with("Inter", "DejaVu Sans"), size[0], size[1]);
                Rect widget = d.widget(id);
                Rect tip = tooltipAt(d, widget.x + widget.w / 2, widget.y + widget.h / 2, id + at(size));
                assertFalse(LayoutCheck.overlap(tip, widget), "the tooltip of " + id + " covers it" + at(size));
            }
        }
    }

    private static final int MAX_TIP_DRIFT = 60;

    private static List<Rect> sliderLabels(EditorDriver d) {
        List<Rect> labels = new ArrayList<Rect>();
        for (RecordingCanvas.Text text : d.canvas.texts) {
            for (Knob knob : Knob.values()) if (knob.label.equals(text.text)) labels.add(text.rect());
        }
        return labels;
    }

    private static Rect tooltipOfControl(EditorDriver d, String id) {
        Rect widget = d.widget(id);
        d.editor.ui.tipDelay(0);
        d.renderAt(widget.x + widget.w / 2, widget.y + widget.h / 2);
        return tooltip(d);
    }

    @Test
    void theTooltipOfEveryControlStaysNearItAndCoversNoSliderLabel() {
        for (int[] size : SIZES) {
            for (int layers : new int[]{1, 3}) {
                String[] fonts = new String[layers];
                Arrays.fill(fonts, "Inter");
                EditorDriver d = EditorDriver.open(FakeHost.with(fonts), size[0], size[1]);
                List<String> ids = new ArrayList<String>(d.editor.ui.widgets().keySet());
                for (String id : ids) {
                    if (id.startsWith("layer.") && size[0] < 640 || id.equals("font") && size[0] < 480) continue;
                    Rect widget = d.widget(id);
                    Rect tip = tooltipOfControl(d, id);
                    if (tip == null) continue;
                    String what = id + at(size) + " with " + layers + " layers";
                    int drift = Math.abs(tip.y + tip.h / 2 - widget.y - widget.h / 2);
                    assertTrue(drift <= MAX_TIP_DRIFT, "the tooltip of " + what + " is next to it");
                    for (Rect label : sliderLabels(d)) {
                        boolean covered = LayoutCheck.overlap(tip, label) && !LayoutCheck.overlap(widget, label);
                        assertFalse(covered, "the tooltip of " + what + " covers a label");
                    }
                }
            }
        }
    }

    @Test
    void theTooltipsOfAddFontAndKeepPackIconsCoverNoWidget() {
        for (int[] size : SIZES) {
            for (String id : new String[]{"add", "keep"}) {
                EditorDriver d = EditorDriver.open(FakeHost.with("Inter"), size[0], size[1]);
                Rect tip = tooltipOfControl(d, id);
                assertNotNull(tip, id + " has a tooltip");
                for (Map.Entry<String, Rect> other : d.editor.ui.widgets().entrySet()) {
                    if (other.getKey().equals(id)) continue;
                    assertFalse(LayoutCheck.overlap(tip, other.getValue()), "the tooltip of " + id + " covers " + other.getKey() + at(size));
                }
            }
        }
    }

    @Test
    void theTrackOfASliderHasNoTooltip() {
        EditorDriver d = EditorDriver.open(FakeHost.with("Inter"), 480, 270);
        d.editor.ui.tipDelay(0);
        Rect track = d.widget(Knob.SLANT.id());
        d.renderAt(track.x + track.w / 4, track.y + track.h / 2);
        assertNull(tooltip(d), "nothing covers the sliders while the pointer goes along one");
    }

    @Test
    void theButtonsOfARowAndTheBackButtonAreDrawnWithFills() {
        EditorDriver d = EditorDriver.open(FakeHost.with("Inter", "DejaVu Sans"), 480, 270);
        for (String ascii : new String[]{"^", "v", "x", "<", "+ Add font"}) {
            assertNull(d.canvas.centers.get(ascii), "no button is a letter: " + ascii);
        }
        for (String id : new String[]{"layer.up", "layer.down", "layer.remove"}) {
            assertTrue(smallFillsInside(d, d.widget(id)) >= 3, id + " has an icon");
        }
        Rect add = d.widget("add");
        assertTrue(smallFillsInside(d, add) >= 2, "Add font has a plus");
        d.clickWidget("font");
        assertTrue(smallFillsInside(d, d.widget("back")) >= 3, "the back button has an icon");
        assertTrue(smallFillsInside(d, d.widget("search")) >= 3, "the search field has an icon");
    }

    @Test
    void aWidgetAnswersThePointer() {
        EditorDriver d = EditorDriver.open(FakeHost.with("Inter", "DejaVu Sans"), 480, 270);
        for (String id : new String[]{"add", "font", "layer.1", "layer.down", "keep", "enabled", "done", "color.swatch"}) {
            d.render();
            Rect widget = d.widget(id);
            List<Integer> resting = colorsOver(d, widget);
            d.renderAt(widget.x + widget.w / 2, widget.y + widget.h / 2);
            assertNotEquals(resting, colorsOver(d, widget), id + " shows that the pointer is on it");
        }
    }

    @Test
    void aButtonThatDoesNothingDoesNotAnswerThePointer() {
        String[] fonts = new String[Config.MAX_LAYERS];
        Arrays.fill(fonts, "Inter");
        EditorDriver d = EditorDriver.open(FakeHost.with(fonts), 480, 270);
        for (String id : new String[]{"add", "reset", "layer.up"}) {
            d.render();
            Rect widget = d.widget(id);
            List<Integer> resting = colorsOver(d, widget);
            d.renderAt(widget.x + widget.w / 2, widget.y + widget.h / 2);
            assertEquals(resting, colorsOver(d, widget), id + " is off and stays as it is");
        }
    }

    @Test
    void aSliderIsFilledFromItsOrigin() {
        EditorDriver d = EditorDriver.open(FakeHost.with("Inter"), 960, 540);
        String weight = Knob.WEIGHT.id();
        assertFalse(accentOnTrack(d, weight, 0.25f) || accentOnTrack(d, weight, 0.75f), "a slider at its origin has no fill");
        d.slide(weight, 0.8f);
        assertTrue(accentOnTrack(d, weight, 0.65f), "the fill goes from the middle to the handle on the right");
        assertFalse(accentOnTrack(d, weight, 0.25f), "and not from the left end");
        d.slide(weight, 0.2f);
        assertTrue(accentOnTrack(d, weight, 0.35f), "and from the middle to the handle on the left");
        assertFalse(accentOnTrack(d, weight, 0.75f));
        d.slide(Knob.SIZE.id(), 0.6f);
        assertTrue(accentOnTrack(d, Knob.SIZE.id(), 0.3f), "a slider without a middle is filled from its left end");
        assertFalse(accentOnTrack(d, Knob.SIZE.id(), 0.8f));
    }

    @Test
    void theValuesOfTheSlidersEndAtOneEdge() {
        for (int[] size : SIZES) {
            Tuning tuning = Tuning.DEFAULT.withWeight(40).withSlant(-8).withSpacing(4).withBaseline(-0.25f).withWarmth(-100);
            FakeHost host = FakeHost.with("Inter");
            host.config = host.config.withLayer(0, new Layer("Inter").withTuning(tuning));
            EditorDriver d = EditorDriver.open(host, size[0], size[1]);
            Set<Integer> rightEdges = new HashSet<Integer>();
            for (Knob knob : Knob.values()) {
                Rect track = d.widget(knob.id());
                String value = knob.text(knob.steps(tuning));
                boolean found = false;
                for (RecordingCanvas.Text text : d.canvas.texts) {
                    Rect r = text.rect();
                    if (!text.text.equals(value) || r.x < track.right() || r.bottom() <= track.y || r.y >= track.bottom()) continue;
                    rightEdges.add(r.right());
                    found = true;
                }
                assertTrue(found, "the value " + value + " of " + knob.label + " shows" + at(size) + ": " + d.labels());
            }
            assertEquals(1, rightEdges.size(), "the values are set flush right" + at(size) + ": " + rightEdges);
        }
    }

    @Test
    void theLabelsAndTheTracksOfTheSlidersStartAtOneEdge() {
        for (int[] size : SIZES) {
            EditorDriver d = EditorDriver.open(FakeHost.with("Inter"), size[0], size[1]);
            Set<Integer> labels = new HashSet<Integer>(), tracks = new HashSet<Integer>(), ends = new HashSet<Integer>();
            for (Knob knob : Knob.values()) {
                Rect track = d.widget(knob.id());
                tracks.add(track.x);
                ends.add(track.right());
                for (RecordingCanvas.Text text : d.canvas.texts) if (text.text.equals(knob.label)) labels.add(text.x);
            }
            assertEquals(1, labels.size(), "the labels" + at(size));
            assertEquals(1, tracks.size(), "the tracks" + at(size));
            assertEquals(1, ends.size(), "the ends of the tracks" + at(size));
        }
    }

    @Test
    void thePanelHasOnePaddingOnItsFourSides() {
        for (int[] size : SIZES) {
            for (int layers = 0; layers <= 1; layers++) {
                EditorDriver d = EditorDriver.open(layers == 0 ? new FakeHost() : FakeHost.with("Inter"), size[0], size[1]);
                Map<String, Rect> regions = d.editor.regions();
                Rect panel = regions.get("panel");
                int left = Integer.MAX_VALUE, top = Integer.MAX_VALUE, right = 0, bottom = 0;
                for (Map.Entry<String, Rect> e : regions.entrySet()) {
                    if (e.getKey().equals("panel")) continue;
                    left = Math.min(left, e.getValue().x);
                    top = Math.min(top, e.getValue().y);
                    right = Math.max(right, e.getValue().right());
                    bottom = Math.max(bottom, e.getValue().bottom());
                }
                int pad = left - panel.x;
                assertTrue(pad >= 4, "the content keeps off the edge" + at(size));
                assertEquals(pad, panel.right() - right, "right" + at(size));
                assertEquals(pad, top - panel.y, "top" + at(size));
                assertEquals(pad, panel.bottom() - bottom, "bottom" + at(size));
            }
        }
    }

    @Test
    void theSampleLinesHaveSingleSpacesAndTheShadowOfTheGame() {
        for (int[] size : SIZES) {
            EditorDriver d = EditorDriver.open(FakeHost.with("Inter"), size[0], size[1]);
            assertFalse(d.canvas.shadowed.isEmpty(), "the sample text is drawn with its shadow" + at(size));
            assertTrue(d.canvas.shadowed.get(0).startsWith("Sphinx"), d.canvas.shadowed.toString());
            for (String line : d.canvas.shadowed) {
                String shown = line.replaceAll(FORMAT_CODE + ".", "");
                assertFalse(shown.contains("  "), "two spaces in a row in: " + shown);
                assertEquals(shown.trim(), shown, "a space at an end of: " + shown);
            }
            for (RecordingCanvas.Text text : d.canvas.texts) {
                if (d.canvas.shadowed.contains(text.text)) continue;
                assertFalse(text.text.contains(FORMAT_CODE), "only the sample text has format codes: " + text.text);
            }
        }
    }

    @Test
    void theScreenGrowsWithTheSizeOfItsText() {
        for (int[] size : SIZES) {
            for (float em : new float[]{Tuning.MIN_SIZE, 12f, Tuning.MAX_SIZE}) {
                FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
                host.config = host.config.withLayer(0, new Layer("Inter").withTuning(Tuning.DEFAULT.withSize(em)));
                host.catalog = FakeHost.catalog(60);
                RecordingCanvas canvas = new RecordingCanvas(size[0], size[1], Math.round(em * 2 / 3), em);
                EditorDriver d = EditorDriver.open(host, canvas);
                String what = "text of size " + em;
                LayoutCheck.check(d, what);
                assertEquals(d.widget("layer.0").h, d.widget("font").h, "a row of the stack is as high as the Font button, " + what + at(size));
                assertTrue(d.widget("done").h >= Math.round(em), "a button is as high as its text, " + what + at(size));
                boolean roomy = size[0] >= 640 || em <= Ui.GAME_EM;
                for (String label : new String[]{"Letterpress", "Enabled", "Done", "Add font", "Keep pack icons", "Font", "Size"}) {
                    String shown = roomy ? label : label.substring(0, 4);
                    assertNotNull(roomy ? d.canvas.centers.get(shown) : d.find(shown), label + " shows with " + what + at(size) + ": " + d.labels());
                }
                d.clickWidget("font");
                LayoutCheck.check(d, "picker, " + what);
                assertNotNull(d.find("Choose a font"), d.labels().toString());
                assertTrue(d.hasWidget("search"), "the search shows, " + what + at(size));
                assertNotNull(d.find("Extra"), "and a family, " + what + at(size) + ": " + d.labels());
            }
        }
    }

    @Test
    void theScreenKeepsItsSizeWhileThePointerIsHeld() {
        FakeHost host = FakeHost.with("Inter");
        EditorDriver d = EditorDriver.open(host, 480, 270);
        Rect track = d.widget(Knob.SIZE.id());
        d.press(d.along(Knob.SIZE.id(), 1f), track.y + track.h / 2);
        assertEquals(Tuning.MAX_SIZE, host.config.layers.get(0).tuning.size);
        assertEquals(track.y, d.widget(Knob.SIZE.id()).y, "the slider stays under the pointer during the drag");
        assertEquals(track.w, d.widget(Knob.SIZE.id()).w);
        d.release();
        assertTrue(d.widget(Knob.SIZE.id()).y > track.y, "and the rows grow when the pointer lets go");
    }

    @Test
    void aLongFontNameEndsWithDotsInsideItsRow() {
        String longName = "A Font With A Very Long Name Regular Condensed";
        for (int[] size : SIZES) {
            EditorDriver d = EditorDriver.open(FakeHost.with(longName, "Inter"), size[0], size[1]);
            int cut = 0;
            for (RecordingCanvas.Text text : d.canvas.texts) {
                if (!text.text.startsWith("A Font") || text.text.equals(longName)) continue;
                assertTrue(text.text.endsWith("..."), "a cut name says so: " + text.text);
                assertFalse(text.text.endsWith(" ..."), "and has no space before the dots: " + text.text);
                cut++;
            }
            assertTrue(size[0] > 480 || cut >= 1, "the name is cut" + at(size) + ": " + d.labels());
            LayoutCheck.check(d, "a long name");
        }
    }

    @Test
    void theColorsOfThePaletteFillTheirRows() {
        for (int[] size : SIZES) {
            EditorDriver d = EditorDriver.open(FakeHost.with("Inter"), size[0], size[1]);
            d.clickWidget("color.swatch");
            Set<Integer> columns = new HashSet<Integer>();
            int colors = 0;
            for (Map.Entry<String, Rect> e : d.editor.ui.widgets().entrySet()) {
                if (!e.getKey().startsWith("color.pal.")) continue;
                columns.add(e.getValue().x);
                colors++;
            }
            assertTrue(colors >= 8, "the palette shows" + at(size));
            assertEquals(0, colors % columns.size(), colors + " colors in " + columns.size() + " columns" + at(size));
            LayoutCheck.check(d, "color picker");
        }
    }

    @Test
    void aLayerThatDoesNotDrawSaysWhatAndWhyInTwoLines() {
        FakeHost host = FakeHost.with("Missing");
        host.status = FakeHost.statuses(LayerStatus.State.NOT_FOUND);
        for (int[] size : SIZES) {
            EditorDriver d = EditorDriver.open(host, size[0], size[1]);
            int[] title = d.canvas.centers.get("Not found");
            assertNotNull(title, "the notice has a title" + at(size) + ": " + d.labels());
            int[] reason = d.find("No font named");
            assertNotNull(reason, "and a reason" + at(size) + ": " + d.labels());
            assertTrue(reason[1] > title[1], "under the title");
            assertTrue(d.widget(Knob.SIZE.id()).y > reason[1], "and the sliders are under the notice");
            LayoutCheck.check(d, "notice");
        }
    }

    @Test
    void aBlockedLayerOffersUnblockInLargeTextToo() {
        for (int[] size : SIZES) {
            for (float em : new float[]{12f, Tuning.MAX_SIZE}) {
                FakeHost host = FakeHost.with("Inter", "DejaVu Sans");
                host.config = host.config.withLayer(0, new Layer("Inter").withTuning(Tuning.DEFAULT.withSize(em)));
                host.status = FakeHost.statuses(LayerStatus.State.OK, LayerStatus.State.BLOCKED);
                EditorDriver d = EditorDriver.open(host, new RecordingCanvas(size[0], size[1], Math.round(em * 2 / 3), em));
                d.clickWidget("layer.1");
                String what = "blocked, text of size " + em;
                assertTrue(d.hasWidget("unblock"), what + at(size) + ": " + d.labels());
                LayoutCheck.check(d, what);
                if (d.find("No font named") != null) continue;
                Rect button = d.widget("unblock");
                tooltipAt(d, button.right() + 1, button.y - 3, "a notice without its text, " + what + at(size));
                assertNotNull(d.find("No font named"), "the tooltip has the reason, " + what + at(size) + ": " + d.labels());
            }
        }
    }

    @Test
    void theStylesBelongToAFamilyOfTheList() {
        EditorDriver d = EditorDriver.open(FakeHost.with("Inter"), 480, 270);
        d.clickWidget("font");
        assertNotNull(d.canvas.centers.get("Medium"), "the styles of the font in use show: " + d.labels());
        d.type("deja");
        assertNull(d.canvas.centers.get("Medium"), "a family that the search hides shows no styles: " + d.labels());
        assertNotNull(d.find("Click a family"), d.labels().toString());
        d.click("DejaVu Sans");
        assertNotNull(d.canvas.centers.get("Bold"), d.labels().toString());
        d.clickWidget("search");
        for (int i = 0; i < 4; i++) d.key(UiKey.BACKSPACE);
        assertNotNull(d.find("4 families"), d.labels().toString());
        assertNotNull(d.canvas.centers.get("Bold"), "the clicked family keeps its styles when the list is whole again");
    }

    @Test
    void aFailedSaveSaysSoInTheHeader() {
        for (int[] size : SIZES) {
            FakeHost host = FakeHost.with("Inter");
            host.config = host.config.withEnabled(false);
            host.unsaved = true;
            EditorDriver d = EditorDriver.open(host, size[0], size[1]);
            assertNotNull(d.find("Not saved"), at(size) + ": " + d.labels());
            LayoutCheck.check(d, "not saved");
            host.unsaved = false;
            d.render();
            assertNull(d.find("Not saved"), "until a save works" + at(size));
        }
    }

    @Test
    void theSwitchedOffModSaysSoInTheHeader() {
        for (int[] size : SIZES) {
            FakeHost host = FakeHost.with("Inter");
            host.config = host.config.withEnabled(false);
            EditorDriver d = EditorDriver.open(host, size[0], size[1]);
            assertNotNull(d.find("Off"), "the header says that the mod is off" + at(size) + ": " + d.labels());
            LayoutCheck.check(d, "off");
        }
        assertNull(EditorDriver.open(FakeHost.with("Inter"), 480, 270).find("Off"), "and nothing when it is on");
        assertEquals(Collections.<Config>emptyList(), new FakeHost().applied);
    }
}
