package dev.letterpress.core.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

final class Ui {
    static final int SCRIM = 0x99000000;
    static final int BG = 0xF2121519;
    static final int PANEL = 0xFF181C22;
    static final int CARD = 0xFF20252D;
    static final int CARD_HOVER = 0xFF2A303A;
    static final int BORDER = 0xFF323944;
    static final int TEXT = 0xFFE9ECF1;
    static final int MUTED = 0xFF9AA3B3;
    static final int FAINT = 0xFF6A7282;
    static final int ACCENT = 0xFF4D8EFF;
    static final int ACCENT_HOVER = 0xFF6FA3FF;
    static final int ACCENT_PRESSED = 0xFF3A76E0;
    static final int DANGER = 0xFFE5636B;
    static final int DANGER_HOVER = 0xFFF07C83;
    static final int WARN = 0xFFE8B04B;
    static final int TOOLTIP = 0xFA0B0D10;
    static final int WHITE = 0xFFFFFFFF;
    static final int GAP = 6;
    static final int INSET = 4;
    static final int SCROLLBAR = 6;
    static final int SWITCH_W = 18;
    static final float GAME_EM = 9f;
    static final int GAME_LINE = 9;
    private static final int SWITCH_H = 10;
    private static final int HANDLE_W = 4, HANDLE_H = 10;
    private static final int SELECTION = 0xFF2F5FB3;
    private static final int CONFIRM_MS = 3000;
    private static final int BLINK_MS = 500;
    private static final String ELLIPSIS = "...";

    enum Style { NORMAL, PRIMARY, DANGER, GHOST }

    private static final class Input {
        final UiKey key;
        final char typed;

        Input(UiKey key) {
            this.key = key;
            this.typed = 0;
        }

        Input(char typed) {
            this.key = null;
            this.typed = typed;
        }

        boolean isTyped() { return key == null; }
    }

    private static final class Pointer {
        int x = -1, y = -1;
        boolean held;
        boolean click;
        String pressedId;
        Rect pressedArea;
    }

    private static final class Armed {
        final String id;
        final long at;

        Armed(String id, long at) {
            this.id = id;
            this.at = at;
        }
    }

    private static final class Focus {
        String id;
        boolean ring;
        private String atBegin;
        private boolean drawn;

        boolean is(String widget) { return widget.equals(id); }

        boolean ringOn(String widget) { return ring && is(widget); }

        void begin() {
            atBegin = id;
            drawn = false;
        }

        void drawn(String widget) {
            if (is(widget)) drawn = true;
        }

        void dropIfItsWidgetWentAway() {
            if (id != null && id.equals(atBegin) && !drawn) id = null;
        }
    }

    private static final class Drawn {
        final String text;
        final int x, y;

        Drawn(String text, int x, int y) {
            this.text = text;
            this.x = x;
            this.y = y;
        }
    }

    private Canvas canvas;
    private final Pointer pointer = new Pointer();
    private final Tooltip tooltip = new Tooltip();
    private Armed armed;
    private final Focus focus = new Focus();
    private int wheel;
    private final List<Input> arrived = new ArrayList<Input>();
    private final List<Input> inputs = new ArrayList<Input>();
    private Rect textCursor;
    private String textCursorField;
    private int rise, drop;
    private boolean redraw;
    private final Map<String, Integer> scrolls = new HashMap<String, Integer>();
    private final Map<String, Rect> widgets = new LinkedHashMap<String, Rect>();
    private final List<String> focusOrder = new ArrayList<String>();
    private final Set<String> textFields = new HashSet<String>();
    private final List<Drawn> texts = new ArrayList<Drawn>();
    private final Supplier<String> clipboard;
    private final ScreenInput input;

    Ui(Supplier<String> clipboard, ScreenInput input) {
        this.clipboard = clipboard;
        this.input = input;
    }

    void mousePressed() {
        pointer.held = true;
        pointer.click = true;
    }

    void mouseReleased() {
        pointer.held = false;
    }

    void scrolled(double amount) {
        wheel += amount > 0 ? 1 : amount < 0 ? -1 : 0;
    }

    void key(UiKey key) {
        arrived.add(new Input(key));
    }

    void typed(char ch) {
        if (!Character.isISOControl(ch)) arrived.add(new Input(ch));
    }

    // A key acts on what the key before it has left, so each draw takes one key or one run of typed characters.
    private void takeInputs() {
        boolean spaceActivates = focus.ring && !typing();
        while (!arrived.isEmpty()) {
            Input next = arrived.get(0);
            boolean activates = spaceActivates && next.isTyped() && next.typed == ' ';
            boolean joinsTheRun = next.isTyped() && !activates && !inputs.isEmpty() && inputs.get(0).isTyped();
            if (!inputs.isEmpty() && !joinsTheRun) return;
            arrived.remove(0);
            inputs.add(activates ? new Input(UiKey.ENTER) : next);
        }
    }

    // The line of the game's font is 9 high with the baseline 7 below its top, and a larger em square grows from that baseline.
    // A held pointer keeps the sizes, so that the Size slider does not move away from under it.
    void textSize(float em) {
        if (pointer.held) return;
        float more = Math.max(0f, em - GAME_EM);
        rise = (int) Math.ceil(more * 0.75f);
        drop = (int) Math.ceil(more * 0.25f);
    }

    int line() { return GAME_LINE + rise + drop; }

    int linePitch() { return line() + 1; }

    int buttonH() { return line() + 5; }

    int rowH() { return line() + 3; }

    int centered(int y, int h) { return y + (h - line()) / 2 + 1; }

    void begin(Canvas target, int mouseX, int mouseY) {
        canvas = target;
        tooltip.begin(mouseX != pointer.x || mouseY != pointer.y, new Rect(0, 0, target.width(), target.height()));
        pointer.x = mouseX;
        pointer.y = mouseY;
        if (armed != null && now() - armed.at > CONFIRM_MS) armed = null;
        focus.begin();
        takeInputs();
        moveFocusWithKeys();
        widgets.clear();
        focusOrder.clear();
        textFields.clear();
        texts.clear();
        input.drawBegin();
        textCursor = null;
        textCursorField = null;
    }

    void end() {
        boolean clickedNothing = pointer.click;
        if (clickedNothing) {
            focus.id = null;
            armed = null;
            pointer.click = false;
        }
        if (!pointer.held) pointer.pressedId = null;
        focus.dropIfItsWidgetWentAway();
        if (textCursorField != null && !focus.is(textCursorField)) textCursor = null;
        wheel = 0;
        inputs.clear();
        redraw |= !arrived.isEmpty();
        Rect focused = focus.ring && focus.id != null ? widgets.get(focus.id) : null;
        if (focused != null) outline(focused.x - 1, focused.y - 1, focused.w + 2, focused.h + 2, TEXT);
        if (tooltip.showsNow()) tooltip.draw(this, pointer.x, pointer.y, drawnAreas());
    }

    private List<Rect> drawnAreas() {
        List<Rect> areas = new ArrayList<Rect>(widgets.values());
        for (Drawn t : texts) areas.add(new Rect(t.x, t.y, width(t.text), line()));
        return areas;
    }

    // Tab goes to the next group of widgets, which share the id up to its first dot, and the arrows go through every widget.
    private void moveFocusWithKeys() {
        boolean tab = takeKey(UiKey.TAB);
        int by = tab || takeKey(UiKey.DOWN) ? 1 : takeKey(UiKey.UP) ? -1 : 0;
        if (by == 0 || focusOrder.isEmpty()) return;
        int count = focusOrder.size(), from = focusOrder.indexOf(focus.id);
        int to = from < 0 ? (by > 0 ? 0 : count - 1) : Math.floorMod(from + by, count);
        if (tab && from >= 0) {
            String group = group(focus.id);
            while (to != from && group(focusOrder.get(to)).equals(group)) to = (to + 1) % count;
        }
        focus.id = focusOrder.get(to);
        focus.ring = true;
        tooltip.hideUntilMove();
    }

    private static String group(String id) {
        int dot = id.indexOf('.');
        return dot < 0 ? id : id.substring(0, dot);
    }

    Map<String, Rect> widgets() {
        return new LinkedHashMap<String, Rect>(widgets);
    }

    void tipDelay(int ms) { tooltip.delayMs = ms; }

    void tipBounds(Rect area) { tooltip.bounds(area); }

    Rect textCursor() { return textCursor; }

    boolean isFocused(String id) { return focus.is(id); }

    void focus(String id) { focus.id = id; }

    void focusWithKeys(String id) {
        focus.id = id;
        focus.ring = true;
    }

    void focusStop(String id, int x, int y, int w, int h) {
        press(id, new Rect(x, y, w, h), true);
    }

    boolean typing() { return focus.id != null && textFields.contains(focus.id); }

    int focusedRow(String idPrefix) {
        if (focus.id == null || !focus.id.startsWith(idPrefix)) return -1;
        try {
            return Integer.parseInt(focus.id.substring(idPrefix.length()));
        } catch (NumberFormatException notARow) {
            return -1;
        }
    }

    boolean focusWasDrawn() { return focus.drawn; }

    int focusableCount() { return focusOrder.size(); }

    // The arrow keys reach only drawn widgets, so a list keeps a row in view on each side of the row with the focus.
    void revealFocused(String scrollId, int first, boolean rowsHiddenBefore, boolean rowsHiddenAfter) {
        if (!focus.ring || !rowsHiddenBefore && !rowsHiddenAfter) return;
        scrollTo(scrollId, rowsHiddenAfter ? first + 1 : first - 1);
        redraw = true;
    }

    void revealFocusedRow(String scrollId, String rowIdPrefix, int first, int visible, int rows) {
        int focused = focusedRow(rowIdPrefix);
        if (focused < 0 || visible <= 1) return;
        boolean onFirst = focused == first, onLast = focused == first + visible - 1;
        revealFocused(scrollId, first, onFirst && first > 0, onLast && first + visible < rows);
    }

    boolean takeRedraw() {
        boolean wanted = redraw;
        redraw = false;
        return wanted;
    }

    boolean takeKey(UiKey key) {
        for (Iterator<Input> it = inputs.iterator(); it.hasNext(); ) {
            if (it.next().key == key) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    boolean disarm() {
        if (armed == null) return false;
        armed = null;
        return true;
    }

    void cancelPress() {
        pointer.pressedId = null;
        armed = null;
        focus.id = null;
    }

    static long now() {
        return System.currentTimeMillis();
    }

    private boolean hover(int x, int y, int w, int h) {
        return new Rect(x, y, w, h).contains(pointer.x, pointer.y);
    }

    private boolean press(String id, Rect area, boolean takesFocus) {
        widgets.put(id, area);
        if (takesFocus) {
            focusOrder.add(id);
            focus.drawn(id);
        }
        if (!pointer.click || !area.contains(pointer.x, pointer.y)) return false;
        pointer.click = false;
        pointer.pressedId = id;
        pointer.pressedArea = area;
        tooltip.hideUntilMove();
        focus.id = takesFocus ? id : null;
        focus.ring = false;
        disarmAllBut(id);
        return true;
    }

    private void disarmAllBut(String id) {
        if (armed != null && !id.equals(armed.id)) armed = null;
    }

    private boolean pressOrKey(String id, int x, int y, int w, int h) {
        boolean pressed = press(id, new Rect(x, y, w, h), true);
        if (!focus.ringOn(id) || !takeKey(UiKey.ENTER)) return pressed;
        disarmAllBut(id);
        return true;
    }

    private boolean dragging(String id) {
        return pointer.held && id.equals(pointer.pressedId);
    }

    void tip(int x, int y, int w, int h, String text) {
        if (text != null && hover(x, y, w, h)) tooltip.tip(new Rect(x, y, w, h), text);
    }

    void tipOutside(Rect keepClear, int x, int y, int w, int h, String text) {
        if (hover(x, y, w, h)) tooltip.tip(new Rect(x, y, w, h), keepClear, text);
    }

    void fill(int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) canvas.fill(x, y, x + w, y + h, color);
    }

    void round(int x, int y, int w, int h, int color) {
        fill(x + 1, y, w - 2, h, color);
        fill(x, y + 1, 1, h - 2, color);
        fill(x + w - 1, y + 1, 1, h - 2, color);
    }

    void panel(Rect r, int border, int body) {
        round(r.x, r.y, r.w, r.h, border);
        round(r.x + 1, r.y + 1, r.w - 2, r.h - 2, body);
    }

    void outline(int x, int y, int w, int h, int color) {
        fill(x + 1, y, w - 2, 1, color);
        fill(x + 1, y + h - 1, w - 2, 1, color);
        fill(x, y + 1, 1, h - 2, color);
        fill(x + w - 1, y + 1, 1, h - 2, color);
    }

    void swatch(int x, int y, int w, int h, int color) {
        fill(x, y, w, h, BORDER);
        fill(x + 1, y + 1, w - 2, h - 2, color);
    }

    void text(String s, int x, int y, int color) {
        text(s, x, y, color, false);
    }

    void text(String s, int x, int y, int color, boolean shadow) {
        if (s.isEmpty()) return;
        canvas.text(s, x, y + rise, color, shadow);
        texts.add(new Drawn(s, x, y));
    }

    void textRight(String s, int right, int y, int color) {
        text(s, right - width(s), y, color);
    }

    boolean textFit(String s, int x, int y, int w, int color) {
        if (w <= 0 || width(s) > w) return false;
        text(s, x, y, color);
        return true;
    }

    void textFirstFit(int x, int y, int w, int color, String... options) {
        for (String s : options) if (textFit(s, x, y, w, color)) return;
    }

    int width(String s) { return canvas.textWidth(s); }

    int buttonWidth(String label) { return width(label) + 12; }

    List<String> wrap(String s, int w) {
        List<String> lines = new ArrayList<String>();
        String line = "";
        for (String word : s.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (width(longer) > w && !line.isEmpty()) {
                lines.add(ellipsize(line, w));
                line = word;
            } else {
                line = longer;
            }
        }
        if (!line.isEmpty()) lines.add(ellipsize(line, w));
        return lines;
    }

    int paragraphHeight(String s, int w) {
        return wrap(s, w).size() * linePitch() - 1;
    }

    int paragraph(String s, int x, int y, int w, int color) {
        List<String> lines = wrap(s, w);
        for (int i = 0; i < lines.size(); i++) text(lines.get(i), x, y + i * linePitch(), color);
        return lines.size() * linePitch() - 1;
    }

    String ellipsize(String s, int w) {
        if (width(s) <= w) return s;
        int kept = 0, most = s.length();
        while (kept < most) {
            int middle = (kept + most + 1) / 2;
            if (width(s.substring(0, middle).trim() + ELLIPSIS) <= w) kept = middle;
            else most = middle - 1;
        }
        return kept == 0 ? "" : s.substring(0, kept).trim() + ELLIPSIS;
    }

    private static int body(Style style, boolean enabled, boolean hovered, boolean down) {
        if (style == Style.PRIMARY) return !enabled ? CARD : down ? ACCENT_PRESSED : hovered ? ACCENT_HOVER : ACCENT;
        if (style == Style.GHOST) return down ? CARD : hovered ? CARD_HOVER : 0;
        return !enabled ? PANEL : down ? PANEL : hovered ? CARD_HOVER : CARD;
    }

    boolean button(String id, int x, int y, int w, int h, String label, Style style, boolean enabled, String tipText) {
        return button(id, x, y, w, h, null, label, style, enabled, tipText);
    }

    boolean button(String id, int x, int y, int w, int h, Icon icon, String label, Style style, boolean enabled, String tipText) {
        boolean hovered = enabled && hover(x, y, w, h);
        int body = body(style, enabled, hovered, hovered && dragging(id));
        if (body != 0) round(x, y, w, h, body);
        int color = !enabled ? FAINT : style == Style.DANGER ? DANGER : style == Style.PRIMARY ? WHITE : TEXT;
        boolean cut = content(x, y, w, h, icon, label, color);
        tip(x, y, w, h, cut && tipText == null ? label : tipText);
        if (enabled) return pressOrKey(id, x, y, w, h);
        widgets.put(id, new Rect(x, y, w, h));
        // A press can switch its own button off, and the keys go on from there.
        if (focus.is(id)) {
            focusOrder.add(id);
            focus.drawn(id);
        }
        return false;
    }

    private boolean content(int x, int y, int w, int h, Icon icon, String label, int color) {
        int iconW = icon == null ? 0 : icon.w + (label.isEmpty() ? 0 : INSET);
        String shown = ellipsize(label, w - 2 * INSET - iconW);
        int contentX = x + (w - iconW - width(shown)) / 2;
        if (icon != null) icon.draw(this, contentX, y + (h - icon.h + 1) / 2, color);
        text(shown, contentX + iconW, centered(y, h), color);
        return !shown.equals(label);
    }

    boolean confirmButton(String id, int x, int y, int w, int h, Icon icon, String tipText, String confirmTip) {
        if (armed == null || !armed.id.equals(id)) {
            if (button(id, x, y, w, h, icon, "", Style.DANGER, true, tipText)) armed = new Armed(id, now());
            return false;
        }
        boolean hovered = hover(x, y, w, h);
        round(x, y, w, h, hovered ? DANGER_HOVER : DANGER);
        content(x, y, w, h, icon, "", WHITE);
        if (hovered) tooltip.tipNow(new Rect(x, y, w, h), confirmTip);
        if (!pressOrKey(id, x, y, w, h)) return false;
        armed = null;
        return true;
    }

    boolean area(String id, int x, int y, int w, int h, String tipText) {
        boolean hovered = hover(x, y, w, h);
        if (hovered) round(x, y, w, h, dragging(id) ? CARD : CARD_HOVER);
        tip(x, y, w, h, tipText);
        return pressOrKey(id, x, y, w, h);
    }

    boolean choice(String id, int x, int y, int w, int h, String label, String value, boolean chosen, String tipText) {
        boolean hovered = hover(x, y, w, h);
        round(x, y, w, h, hovered && dragging(id) ? PANEL : hovered ? CARD_HOVER : CARD);
        int textY = centered(y, h), labelW = width(label) + GAP, iconX = x + w - INSET - Icon.OPEN.w;
        String shown = ellipsize(value, iconX - INSET - (x + INSET + labelW));
        text(label, x + INSET, textY, MUTED);
        text(shown, x + INSET + labelW, textY, chosen ? TEXT : FAINT);
        Icon.OPEN.draw(this, iconX, y + (h - Icon.OPEN.h + 1) / 2, hovered ? TEXT : MUTED);
        tip(x, y, w, h, shown.equals(value) ? tipText : value + ". " + tipText);
        return pressOrKey(id, x, y, w, h);
    }

    boolean toggleRow(String id, int x, int y, int w, String label, boolean on, String tipText) {
        int h = rowH(), switchX = x + w - INSET - SWITCH_W, switchY = y + (h - SWITCH_H) / 2;
        boolean hovered = hover(x, y, w, h);
        if (hovered) round(x, y, w, h, CARD_HOVER);
        text(ellipsize(label, w - SWITCH_W - 3 * INSET), x + INSET, y + 2, TEXT);
        round(switchX, switchY, SWITCH_W, SWITCH_H, on ? (hovered ? ACCENT_HOVER : ACCENT) : (hovered ? FAINT : BORDER));
        round(on ? switchX + SWITCH_W - SWITCH_H + 1 : switchX + 1, switchY + 1, SWITCH_H - 2, SWITCH_H - 2, on ? WHITE : MUTED);
        tip(x, y, w, h, tipText);
        return pressOrKey(id, x, y, w, h) != on;
    }

    float[] dragArea(String id, int x, int y, int w, int h) {
        return drag(id, new Rect(x, y, w, h), false);
    }

    private float[] drag(String id, Rect drawn, boolean takesFocus) {
        if (!press(id, drawn, takesFocus) && !dragging(id)) return null;
        // A layout that moves under a held pointer must not move the value, so a drag measures in the area of its press.
        Rect area = pointer.pressedArea;
        float fx = Math.max(0f, Math.min(1f, (pointer.x - area.x) / (float) Math.max(1, area.w - 1)));
        float fy = Math.max(0f, Math.min(1f, (pointer.y - area.y) / (float) Math.max(1, area.h - 1)));
        return new float[]{fx, fy};
    }

    int slider(String id, int x, int y, int w, int value, int min, int max, int origin, String valueText, int valueW) {
        int h = rowH(), trackW = Math.max(10, w - valueW), trackY = y + h / 2 - 1, span = Math.max(1, max - min);
        int handleX = x + (trackW - HANDLE_W) * (value - min) / span, originX = x + (trackW - HANDLE_W) * (origin - min) / span;
        boolean lit = dragging(id) || hover(x, y, trackW, h);
        fill(x, trackY, trackW, 3, lit ? CARD_HOVER : CARD);
        if (origin == min) {
            fill(x, trackY, handleX - x + HANDLE_W / 2, 3, ACCENT);
        } else {
            fill(Math.min(handleX, originX) + HANDLE_W / 2, trackY, Math.abs(handleX - originX), 3, ACCENT);
            fill(originX + 1, trackY - 1, HANDLE_W - 2, 5, value == origin ? BORDER : ACCENT);
        }
        round(handleX, y + (h - HANDLE_H) / 2, HANDLE_W, HANDLE_H, lit ? ACCENT_HOVER : TEXT);
        textRight(valueText, x + w, y + 2, focus.is(id) ? TEXT : MUTED);
        float[] at = drag(id, new Rect(x, y, trackW, h), true);
        if (at != null) return min + Math.round(at[0] * span);
        if (!focus.is(id)) return value;
        int by = (takeKey(UiKey.RIGHT) ? 1 : 0) - (takeKey(UiKey.LEFT) ? 1 : 0);
        return Math.max(min, Math.min(max, value + by));
    }

    boolean textField(String id, TextField field, int x, int y, int w, int h, Icon icon, String placeholder, String tipText) {
        textFields.add(id);
        boolean hovered = hover(x, y, w, h);
        boolean hadFocus = focus.is(id);
        if (press(id, new Rect(x, y, w, h), true) && hadFocus) field.cursorToEnd();
        boolean focused = focus.is(id);
        round(x, y, w, h, focused ? ACCENT : hovered ? FAINT : BORDER);
        round(x + 1, y + 1, w - 2, h - 2, focused ? PANEL : CARD);
        tip(x, y, w, h, tipText);
        boolean changed = focused && edit(field);
        String all = field.text();
        input.fieldText(id, all);
        int iconW = icon == null ? 0 : icon.w + INSET;
        int textX = x + INSET + iconW, textY = centered(y, h), room = w - 2 * INSET - iconW;
        if (icon != null) icon.draw(this, x + INSET, y + (h - icon.h + 1) / 2, focused ? MUTED : FAINT);
        if (all.isEmpty()) text(ellipsize(placeholder, room), textX, textY, FAINT);
        int start = 0;
        while (width(all.substring(start)) > room && start < field.cursor()) start++;
        String visible = all.substring(start);
        while (width(visible) > room && !visible.isEmpty()) visible = visible.substring(0, visible.length() - 1);
        if (focused && field.allSelected() && !visible.isEmpty()) fill(textX - 1, textY - 1, width(visible) + 2, line() + 1, SELECTION);
        text(visible, textX, textY, TEXT);
        if (focus.is(id)) {
            int cursorX = textX + width(all.substring(start, Math.max(start, field.cursor())));
            textCursor = new Rect(cursorX, textY - 1, 1, line() + 1);
            textCursorField = id;
            if ((now() / BLINK_MS) % 2 == 0) fill(cursorX, textY - 1, 1, line() + 1, TEXT);
        }
        return changed;
    }

    private boolean edit(TextField field) {
        boolean changed = false;
        for (Iterator<Input> it = inputs.iterator(); it.hasNext(); ) {
            Input in = it.next();
            it.remove();
            if (in.key == UiKey.ESCAPE || in.key == UiKey.ENTER) {
                focus.id = null;
                break;
            }
            if (in.isTyped()) changed |= field.insert(String.valueOf(in.typed));
            else if (in.key == UiKey.PASTE) changed |= field.insert(clipboard.get());
            else changed |= field.key(in.key);
        }
        return changed;
    }

    int scroll(String id, Rect area, int rows, int rowHeight) {
        int visible = Math.max(1, area.h / rowHeight);
        int maxFirst = Math.max(0, rows - visible);
        return scrollIndex(id, area, maxFirst, 3, maxFirst > 0 ? area.h * visible / rows : area.h);
    }

    int scrollIndex(String id, Rect area, int maxFirst, int wheelStep, int thumbH) {
        Integer stored = scrolls.get(id);
        int first = stored == null ? 0 : Math.min(stored, maxFirst);
        if (wheel != 0 && hover(area.x, area.y, area.w, area.h)) first -= wheel * wheelStep;
        if (maxFirst > 0) first = scrollbar(id + ".bar", area, first, maxFirst, Math.max(8, thumbH));
        first = Math.max(0, Math.min(first, maxFirst));
        scrolls.put(id, first);
        return first;
    }

    private int scrollbar(String id, Rect area, int first, int maxFirst, int thumbH) {
        Rect bar = new Rect(area.right() - 5, area.y, 5, area.h);
        boolean hovered = bar.contains(pointer.x, pointer.y);
        float[] grab = drag(id, bar, false);
        int shown = Math.max(0, Math.min(grab == null ? first : Math.round(grab[1] * maxFirst), maxFirst));
        fill(bar.x + 2, bar.y, 2, bar.h, CARD);
        fill(bar.x + 2, bar.y + (bar.h - thumbH) * shown / maxFirst, 2, thumbH, dragging(id) ? TEXT : hovered ? MUTED : FAINT);
        return shown;
    }

    void resetScroll(String id) {
        scrolls.remove(id);
    }

    void scrollTo(String id, int first) {
        scrolls.put(id, first);
    }

    void scrollToEnd(String id) {
        scrollTo(id, Integer.MAX_VALUE);
    }
}
