package dev.letterpress.core.ui;

import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.LayerStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class LayerPanel {
    static final String FONT = "font";
    private static final String FONT_TIP = "Choose another font for this entry.";
    private static final String UNBLOCK = "Unblock", UNBLOCK_TIP = "Lets this font load again.";
    static final String EMPTY_TITLE = "No fonts yet";
    private static final String EMPTY = "The game draws all text with its own font. Add a font of your system to draw the text with it,"
            + " and more fonts below it for the characters that it does not have.";
    private static final String NO_FONT = "This layer has no font yet, so it draws nothing.";
    private static final String NOT_CHOSEN = "Choose a font";
    private static final String COLOR = "Color", RANGES = "Characters";
    private static final String COLOR_TIP = "The color of white text. The game mixes the colors of other text with it.";
    private static final String RANGES_TIP = "This font draws only these characters. The ranges are edited in the config file.";
    private static final String KEYS_HINT = "Click a slider, then press Left or Right for single steps.";
    private static final String ROWS = "tuning";
    private static final int GROUP_GAP = 4, WIDE_GROUP_GAP = 7;
    private static final int NOTICE_GAP = 4;
    private static final int MIN_TRACK = 30;
    private static final int SWATCH = 12;

    private static final class Notice {
        final LayerStatus.State state;
        final String title, text, tip;
        final int color;

        Notice(LayerStatus.State state, String title, String text, String tip, int color) {
            this.state = state;
            this.title = title;
            this.text = text;
            this.tip = tip;
            this.color = color;
        }

        boolean offersUnblock() { return state == LayerStatus.State.BLOCKED; }
    }

    private static final class Spacing {
        final int pitch, groupGap;

        Spacing(int pitch, int groupGap) {
            this.pitch = pitch;
            this.groupGap = groupGap;
        }

        int height(int rows) {
            return rows * pitch + (Knob.Group.values().length - 1) * groupGap;
        }
    }

    private final Session session;
    private final Ui ui;
    private final Runnable openPicker;
    private final ColorField hex;
    private final ColorPicker colors;
    private int shownSelection = -1;
    private boolean colorOpen;
    private Rect panelArea;
    private LayerStatus loaderAnswer;
    private String answeredFont;

    LayerPanel(Session session, Ui ui, Runnable openPicker) {
        this.session = session;
        this.ui = ui;
        this.openPicker = openPicker;
        this.hex = new ColorField(ui);
        this.colors = new ColorPicker(ui);
    }

    private int topRowH() { return ui.buttonH() + 3; }

    private int pitch() { return ui.rowH() + 3; }

    private int tightPitch() { return ui.rowH() + 1; }

    private int hintH() { return ui.line() + 3; }

    private int colorPickerH() { return ColorPicker.HEIGHT + Ui.GAP; }

    int minHeight() {
        return topRowH() + (Knob.values().length + 1) * tightPitch();
    }

    boolean closeColorPicker() {
        boolean wasOpen = colorOpen;
        colorOpen = false;
        return wasOpen;
    }

    void draw(Rect area) {
        if (session.selectionId() != shownSelection) {
            shownSelection = session.selectionId();
            colorOpen = false;
            loaderAnswer = null;
            ui.resetScroll(ROWS);
        }
        Layer layer = session.selectedLayer();
        if (layer == null) {
            ui.text(EMPTY_TITLE, area.x, area.y + 3, Ui.TEXT);
            ui.paragraph(EMPTY, area.x, area.y + 3 + ui.linePitch() + 3, area.w, Ui.MUTED);
            return;
        }
        topRow(area, layer);
        // A change of the top row can meet an edit of the config file that has fewer layers. The next draw follows it.
        layer = session.selectedLayer();
        if (layer == null) return;
        Rect body = new Rect(area.x, area.y + topRowH(), area.w, area.h - topRowH());
        panelArea = area;
        Column.draw(ui, ROWS, body, rows(layer, body));
    }

    private void topRow(Rect area, Layer layer) {
        int resetW = ui.buttonWidth("Reset"), fontW = area.w - resetW - Ui.INSET;
        boolean chosen = !layer.font.isEmpty();
        if (ui.choice(FONT, area.x, area.y, fontW, ui.buttonH(), "Font", chosen ? layer.font : NOT_CHOSEN, chosen, FONT_TIP)) {
            openPicker.run();
        }
        boolean tuned = !layer.tuning.equals(Tuning.DEFAULT);
        String resetTip = tuned ? "Sets the sliders and the color of this font back to their defaults."
                : "The sliders and the color are at their defaults.";
        if (ui.button("reset", area.right() - resetW, area.y, resetW, ui.buttonH(), "Reset", Ui.Style.NORMAL, tuned, resetTip)) {
            session.editSelected(l -> l.withTuning(Tuning.DEFAULT));
        }
    }

    private List<Column.Item> rows(Layer layer, Rect body) {
        Tuning tuning = layer.tuning;
        boolean ranged = !layer.ranges.isEmpty();
        int valueW = widestValueText() + Ui.GAP;
        int labelW = Math.max(20, Math.min(widestLabel(ranged) + Ui.GAP, body.w - Ui.SCROLLBAR - valueW - MIN_TRACK));
        Notice notice = notice(layer, body);
        int evenRows = Knob.values().length + 1 + (ranged ? 1 : 0);
        int otherH = (notice == null ? 0 : noticeHeight(notice, body.w)) + (colorOpen ? colorPickerH() : 0);
        Spacing spacing = spacing(evenRows, body.h - otherH);
        int pitch = spacing.pitch;

        List<Column.Item> rows = new ArrayList<Column.Item>();
        if (notice != null) rows.add(new Column.Item(w -> noticeHeight(notice, w), (x, y, w) -> noticeBox(notice, x, y, w)));
        if (ranged) rows.add(new Column.Item(pitch, (x, y, w) -> rangesRow(layer.ranges, x, y, w, labelW)));
        for (Knob.Group group : Knob.Group.values()) {
            if (group.ordinal() > 0 && spacing.groupGap > 0) rows.add(new Column.Item(spacing.groupGap, (x, y, w) -> { }));
            if (group == Knob.Group.COLOR) {
                rows.add(new Column.Item(pitch, (x, y, w) -> colorRow(tuning.color, x, y, w, labelW)));
                if (colorOpen) rows.add(new Column.Item(colorPickerH(), (x, y, w) -> colorPicker(tuning.color, x + labelW, y, w - labelW)));
            }
            for (Knob knob : Knob.values()) {
                if (knob.group == group) rows.add(new Column.Item(pitch, (x, y, w) -> knobRow(knob, tuning, x, y, w, labelW, valueW)));
            }
        }
        if (otherH + spacing.height(evenRows) + hintH() <= body.h) {
            rows.add(new Column.Item(hintH(), (x, y, w) -> ui.textFit(KEYS_HINT, x, y + 3, w, Ui.FAINT)));
        }
        return rows;
    }

    private Spacing spacing(int rows, int room) {
        Spacing widest = new Spacing(pitch(), WIDE_GROUP_GAP);
        if (widest.height(rows) <= room) return widest;
        for (int pitch = pitch(); pitch >= tightPitch(); pitch--) {
            Spacing narrower = new Spacing(pitch, GROUP_GAP);
            if (narrower.height(rows) <= room) return narrower;
        }
        Spacing tightest = new Spacing(tightPitch(), 0);
        return tightest.height(rows) <= room ? tightest : new Spacing(tightPitch() + 1, GROUP_GAP);
    }

    private int widestLabel(boolean ranged) {
        int widest = Math.max(ui.width(COLOR), ranged ? ui.width(RANGES) : 0);
        for (Knob knob : Knob.values()) widest = Math.max(widest, ui.width(knob.label));
        return widest;
    }

    private int widestValueText() {
        int widest = 0;
        for (Knob knob : Knob.values()) {
            for (int steps : new int[]{knob.minSteps, knob.minSteps + 1, knob.maxSteps}) widest = Math.max(widest, ui.width(knob.text(steps)));
        }
        return widest;
    }

    private void label(int x, int y, int labelW, String text, String tip, int color) {
        ui.text(ui.ellipsize(text, labelW - 2), x, y + 2, color);
        ui.tipOutside(panelArea, x, y, labelW, ui.rowH(), tip);
    }

    private void knobRow(Knob knob, Tuning tuning, int x, int y, int w, int labelW, int valueW) {
        label(x, y, labelW, knob.label, knob.tip, ui.isFocused(knob.id()) ? Ui.TEXT : Ui.MUTED);
        int steps = knob.steps(tuning);
        int moved = ui.slider(knob.id(), x + labelW, y, w - labelW, steps, knob.minSteps, knob.maxSteps, knob.originSteps, knob.text(steps), valueW);
        if (moved != steps) session.editSelected(l -> l.withTuning(knob.with(l.tuning, moved)));
    }

    private void colorRow(int color, int x, int y, int w, int labelW) {
        label(x, y, labelW, COLOR, COLOR_TIP, Ui.MUTED);
        int swatchX = x + labelW, h = ui.rowH();
        if (ui.area("color.swatch", swatchX, y, SWATCH, h, colorOpen ? "Close the color picker." : "Open the color picker.")) {
            colorOpen = !colorOpen;
            if (colorOpen) ui.scrollToEnd(ROWS);
            session.relayout();
        }
        ui.swatch(swatchX, y + (h - SWATCH) / 2, SWATCH, SWATCH, 0xFF000000 | color);
        if (colorOpen) ui.outline(swatchX - 1, y + (h - SWATCH) / 2 - 1, SWATCH + 2, SWATCH + 2, Ui.ACCENT);
        int fieldX = swatchX + SWATCH + Ui.INSET, fieldW = Math.min(ColorField.fullWidth(ui), x + w - fieldX);
        if (fieldW >= 20) setColor(color, hex.draw("color.hex", fieldX, y, fieldW, h, color));
    }

    private void colorPicker(int color, int x, int y, int w) {
        setColor(color, colors.draw("color", x, y, w, color));
    }

    private void setColor(int shown, int rgb) {
        if (rgb != shown) session.editSelected(l -> l.withTuning(l.tuning.withColor(rgb)));
    }

    private void rangesRow(List<Range> ranges, int x, int y, int w, int labelW) {
        label(x, y, labelW, RANGES, RANGES_TIP, Ui.MUTED);
        String all = ranges(ranges), shown = ui.ellipsize(all, w - labelW);
        ui.text(shown, x + labelW, y + 2, Ui.MUTED);
        ui.tip(x + labelW, y, w - labelW, ui.rowH(), shown.equals(all) ? RANGES_TIP : all + ". " + RANGES_TIP);
    }

    static String ranges(List<Range> ranges) {
        StringBuilder out = new StringBuilder();
        for (Range r : ranges) {
            if (out.length() > 0) out.append(", ");
            out.append("U+").append(hex(r.first));
            if (r.last != r.first) out.append('-').append(hex(r.last));
        }
        return out.toString();
    }

    private static String hex(int codePoint) {
        return String.format(Locale.ROOT, "%04X", codePoint);
    }

    // A notice that is higher than the panel would never show, so its text moves to its tooltip.
    private Notice notice(Layer layer, Rect body) {
        Notice notice = notice(layer);
        boolean fits = notice == null || notice.title == null || noticeHeight(notice, body.w - Ui.SCROLLBAR) <= body.h;
        return fits ? notice : new Notice(notice.state, notice.title, "", notice.text, notice.color);
    }

    private Notice notice(Layer layer) {
        if (layer.font.isEmpty()) return new Notice(null, null, NO_FONT, null, Ui.FAINT);
        LayerStatus answer = loaderAnswer(layer);
        String title = answer == null ? null : StatusMark.title(answer.state);
        return title == null ? null : new Notice(answer.state, title, StatusMark.reason(answer), null, StatusMark.color(answer.state));
    }

    // Every change loads the fonts again. The last answer stays until the next one, so that the rows under the notice do not jump.
    private LayerStatus loaderAnswer(Layer layer) {
        LayerStatus now = session.status(session.selected());
        if (now.state != LayerStatus.State.LOADING) {
            loaderAnswer = now;
            answeredFont = layer.font;
        } else if (!layer.font.equals(answeredFont)) {
            loaderAnswer = null;
        }
        return loaderAnswer;
    }

    private int noticeTextX() { return 2 + Ui.INSET; }

    private int noticeHeight(Notice notice, int w) {
        int titleH = notice.title == null ? 0 : ui.linePitch() + 1;
        int textH = ui.paragraphHeight(notice.text, w - noticeTextX() - Ui.INSET);
        return Ui.INSET + titleH + textH + (notice.offersUnblock() ? Ui.INSET + ui.buttonH() : 0) + Ui.INSET + NOTICE_GAP;
    }

    private void noticeBox(Notice notice, int x, int y, int w) {
        int h = noticeHeight(notice, w) - NOTICE_GAP, textX = x + noticeTextX(), textY = y + Ui.INSET;
        ui.round(x, y, w, h, Ui.PANEL);
        ui.tip(x, y, w, h, notice.tip);
        ui.fill(x, y + 1, 2, h - 2, notice.color);
        if (notice.title != null) {
            StatusMark.draw(ui, textX, textY + (ui.line() - StatusMark.SIZE) / 2, notice.state);
            ui.text(notice.title, textX + StatusMark.SIZE + Ui.INSET, textY, notice.color);
            textY += ui.linePitch() + 1;
        }
        int textBottom = textY + ui.paragraph(notice.text, textX, textY, w - noticeTextX() - Ui.INSET, Ui.MUTED);
        if (!notice.offersUnblock()) return;
        int buttonW = Math.min(ui.buttonWidth(UNBLOCK), w - noticeTextX() - Ui.INSET);
        if (ui.button("unblock", textX, textBottom + Ui.INSET, buttonW, ui.buttonH(), UNBLOCK, Ui.Style.NORMAL, true, UNBLOCK_TIP)) {
            session.unblockSelected();
            loaderAnswer = null;
        }
    }
}
