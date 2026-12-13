package dev.letterpress.core.ui;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsLayoutTest {
    private static final int[][] SIZES = {{320, 240}, {427, 240}, {480, 270}, {640, 360}, {960, 540}};
    private static final int[] LAYERS = {0, 1, Config.MAX_LAYERS};
    private static final String[] FONTS = {
        "Inter", "DejaVu Sans Bold", "Pixel Operator", "Noto Sans CJK JP Medium", "A Font With A Very Long Name Regular Condensed",
        "DejaVu Serif", "Inter Medium", "Unifont",
    };

    private static FakeHost host(int layers) {
        return FakeHost.with(Arrays.copyOf(FONTS, layers));
    }

    @Test
    void theStackPageFitsAtEverySize() {
        for (int[] size : SIZES) {
            for (int layers : LAYERS) {
                EditorDriver d = EditorDriver.open(host(layers), size[0], size[1]);
                String what = layers + " layers";
                LayoutCheck.check(d, what);
                for (String label : new String[]{"Letterpress", "Enabled", "Done", "Add font", "Keep pack icons", "Minecraft"}) {
                    assertNotNull(d.find(label), label + " shows with " + what + " at " + size[0] + "x" + size[1] + ": " + d.labels());
                }
                assertFalse(d.hasWidget("preview.bar"), "the sample text does not scroll at " + size[0] + "x" + size[1]);
                if (layers == 0) {
                    assertNotNull(d.find("No fonts yet"), "the empty stack explains itself: " + d.labels());
                    continue;
                }
                assertFalse(d.hasWidget("layers.bar"), "the stack does not scroll with " + what + " at " + size[1]);
                assertFalse(d.hasWidget("tuning.bar"), "the sliders do not scroll with " + what + " at " + size[1]);
                for (Knob k : Knob.values()) assertNotNull(d.canvas.centers.get(k.label), k.label + " shows at " + size[0] + "x" + size[1]);
                assertNotNull(d.canvas.centers.get("Color"), "the color row shows at " + size[0] + "x" + size[1]);
            }
        }
    }

    @Test
    void eachSelectedLayerFits() {
        for (int[] size : SIZES) {
            EditorDriver d = EditorDriver.open(host(Config.MAX_LAYERS), size[0], size[1]);
            for (int i = 1; i < Config.MAX_LAYERS; i++) {
                d.clickWidget("layer." + i);
                assertEquals(i, d.editor.selected());
                LayoutCheck.check(d, "layer " + i + " selected");
            }
        }
    }

    @Test
    void theFontPickerFitsAtEverySize() {
        for (int[] size : SIZES) {
            for (int layers : new int[]{1, Config.MAX_LAYERS}) {
                FakeHost host = host(layers);
                host.catalog = FakeHost.catalog(60);
                EditorDriver d = EditorDriver.open(host, size[0], size[1]);
                d.clickWidget("font");
                assertTrue(d.editor.picking());
                LayoutCheck.check(d, "picker, " + layers + " layers");
                assertNotNull(d.find(FontPicker.FOLDER), "the folder shows at " + size[0] + "x" + size[1] + ": " + d.labels());
                d.type("deja");
                d.click("DejaVu Sans");
                LayoutCheck.check(d, "picker with a family");
                d.clickWidget("search");
                d.type("no such font");
                assertNotNull(d.find("No font name"), "says that nothing matches: " + d.labels());
                LayoutCheck.check(d, "picker with no match");
                host.scanning = true;
                host.catalog = FakeHost.catalog(0);
                d.render();
                LayoutCheck.check(d, "picker while scanning");
            }
        }
    }

    @Test
    void aLayerWithEverythingFits() {
        for (int[] size : SIZES) {
            FakeHost host = host(Config.MAX_LAYERS);
            List<Range> ranges = Arrays.asList(new Range(0, 0x24F), new Range(0x400, 0x4FF), new Range(0x1F600, 0x1F64F), new Range(0x2000, 0x206F));
            host.config = host.config.withLayer(0, new Layer(FONTS[4], Tuning.DEFAULT.withSize(16f).withBaseline(-3.75f), ranges))
                    .withBlocked(Arrays.asList(FONTS[4])).withEnabled(false);
            List<LayerStatus> status = new ArrayList<LayerStatus>();
            LayerStatus.State[] states = LayerStatus.State.values();
            for (int i = 0; i < Config.MAX_LAYERS; i++) {
                LayerStatus.State state = i == 0 ? LayerStatus.State.BLOCKED : states[i % states.length];
                status.add(new LayerStatus(state, null, i % 2 == 0 ? FakeHost.reason(state) : "The file is not a font."));
            }
            host.status = status;
            EditorDriver d = EditorDriver.open(host, size[0], size[1]);
            LayoutCheck.check(d, "blocked layer with ranges");
            assertNotNull(d.find("Unblock"), "the blocked layer offers Unblock at " + size[0] + "x" + size[1] + ": " + d.labels());
            Rect column = d.editor.regions().get("layer");
            for (int i = 0; i < 20 && !d.hasWidget("color.swatch"); i++) {
                d.scrollDownAt(column.x + column.w / 2, column.y + column.h / 2);
                LayoutCheck.check(d, "blocked layer with ranges, scrolled");
            }
            d.clickWidget("color.swatch");
            assertTrue(d.hasWidget("color.sv") || d.hasWidget("tuning.bar"), "the color picker opened");
            LayoutCheck.check(d, "blocked layer with ranges and the color picker");
            for (int i = 1; i < Config.MAX_LAYERS; i++) {
                d.clickWidget("layer." + i);
                LayoutCheck.check(d, "layer " + i + " in the state " + states[i % states.length]);
            }
        }
    }

    @Test
    void aWideFontKeepsThePartsApart() {
        for (int[] size : SIZES) {
            for (int layers : LAYERS) {
                FakeHost host = host(layers);
                host.catalog = FakeHost.catalog(60);
                EditorDriver d = EditorDriver.open(host, new RecordingCanvas(size[0], size[1], 9));
                LayoutCheck.check(d, "wide font, " + layers + " layers");
                if (layers == 0) continue;
                d.clickWidget("font");
                LayoutCheck.check(d, "wide font, picker");
            }
        }
    }

    @Test
    void theTooltipsStayOnTheScreen() {
        for (int[] size : SIZES) {
            EditorDriver d = EditorDriver.open(host(Config.MAX_LAYERS), size[0], size[1]);
            d.editor.ui.tipDelay(0);
            // The canvas fails the test for a tooltip that leaves the screen.
            for (Rect widget : d.editor.ui.widgets().values()) d.renderAt(widget.x + widget.w / 2, widget.y + widget.h / 2);
        }
    }
}
