package dev.letterpress.core.ui;

import dev.letterpress.core.DevMode;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SettingsEditor {
    private static final int MAX_W = 640, MAX_H = 400;
    private static final int MIN_STACK_W = 124;
    private static final int MIN_SAMPLE_LINES = 2, MAX_SAMPLE_LINES = 6;
    private static final int MAX_DRAWS = 4;
    private static final String ENABLED = "Enabled";
    private static final String ENABLED_TIP = "Off: the game uses its own fonts. Your settings stay.";
    private static final String NOT_SAVED = "Not saved";
    private static final String DONE = "Done";

    final Ui ui;
    private final ScreenInput input;
    private final Frame frame = new Frame();
    private final Session session;
    private final StackPanel stack;
    private final LayerPanel layer;
    private final FontPicker picker;
    private final Preview preview;
    private final Map<String, Rect> regions = new LinkedHashMap<String, Rect>();
    private boolean outdated;
    private boolean picking;
    private boolean closed;

    public SettingsEditor(Letterpress mod) {
        this(EditorHost.of(mod), DevMode.hooks().screenInput());
    }

    SettingsEditor(EditorHost host, ScreenInput input) {
        this.input = input;
        this.ui = new Ui(host::clipboard, input);
        this.session = new Session(host, this::relayout);
        this.stack = new StackPanel(session, ui, this::openPicker);
        this.layer = new LayerPanel(session, ui, this::openPicker);
        this.picker = new FontPicker(session, ui, this::closePicker);
        this.preview = new Preview(ui);
    }

    public void mousePressed() { ui.mousePressed(); }

    public void mouseReleased() { ui.mouseReleased(); }

    public void mouseScrolled(double amount) { ui.scrolled(amount); }

    public void keyPressed(UiKey key) { ui.key(key); }

    public void charTyped(char c) { ui.typed(c); }

    public boolean isClosed() { return closed; }

    // {x, y, width, height} in GUI pixels while a text field has the focus, else null.
    public int[] textCursor() {
        Rect r = ui.textCursor();
        return r == null ? null : new int[]{r.x, r.y, r.w, r.h};
    }

    public void render(Canvas canvas, int mouseX, int mouseY) {
        boolean scripted = input.active();
        if (scripted) canvas = input.beginFrame(canvas, ui);
        int x = input.x(mouseX), y = input.y(mouseY);
        ui.textSize(session.sizeOfTheScreenText());
        for (int draws = 0; draws == 0 || draws < MAX_DRAWS && (outdated | ui.takeRedraw()); draws++) {
            outdated = false;
            draw(frame.begin(canvas), x, y);
        }
        frame.show();
        if (scripted) input.endFrame(ui);
    }

    Map<String, Rect> regions() {
        return new LinkedHashMap<String, Rect>(regions);
    }

    boolean picking() { return picking; }

    int selected() { return session.selected(); }

    private void relayout() {
        outdated = true;
    }

    private void openPicker() {
        if (session.selected() == Session.NONE) return;
        picking = true;
        picker.opened();
        relayout();
    }

    private void closePicker() {
        picking = false;
        ui.focus(LayerPanel.FONT);
        relayout();
    }

    private void draw(Canvas canvas, int mouseX, int mouseY) {
        ui.begin(canvas, mouseX, mouseY);
        if (session.followLayersFromOutside()) {
            ui.cancelPress();
            picking = false;
        }
        regions.clear();

        int w = canvas.width(), h = canvas.height();
        boolean small = w < 440 || h < 260;
        int margin = small ? 4 : 10, pad = small ? 6 : 8;
        int panelW = Math.min(w - 2 * margin, MAX_W * ui.line() / Ui.GAME_LINE);
        int panelH = Math.min(h - 2 * margin, MAX_H * ui.line() / Ui.GAME_LINE);
        Rect panel = region("panel", new Rect((w - panelW) / 2, (h - panelH) / 2, panelW, panelH));
        ui.fill(0, 0, w, h, Ui.SCRIM);
        ui.round(panel.x, panel.y, panel.w, panel.h, Ui.BG);
        ui.tipBounds(panel);

        int x = panel.x + pad, contentW = panelW - 2 * pad;
        Rect header = region("header", new Rect(x, panel.y + pad, contentW, ui.buttonH()));
        header(session.config(), header);
        // After the header, whose switch can meet an edit of the config file that takes the layer away.
        if (session.selected() == Session.NONE) picking = false;
        ui.fill(x, header.bottom() + 2, contentW, 1, Ui.BORDER);
        int top = header.bottom() + 5, bottom = panel.bottom() - pad;

        int spareLines = (bottom - top - Ui.GAP - layer.minHeight() - Preview.EDGES) / ui.linePitch();
        Rect samples = region("preview", preview.draw(x, bottom, contentW, Math.max(MIN_SAMPLE_LINES, Math.min(MAX_SAMPLE_LINES, spareLines))));
        int bodyH = samples.y - Ui.GAP - top;
        if (picking) {
            picker.draw(region("picker", new Rect(x, top, contentW, bodyH)));
        } else {
            int stackW = Math.max(MIN_STACK_W, Math.min(stack.wantedWidth(), contentW * 2 / 5));
            Rect stackArea = region("stack", new Rect(x, top, stackW, bodyH));
            Rect layerArea = region("layer", new Rect(x + stackW + pad, top, contentW - stackW - pad, bodyH));
            stack.draw(stackArea);
            layer.draw(layerArea);
        }
        escape();
        ui.end();
    }

    private Rect region(String name, Rect area) {
        regions.put(name, area);
        return area;
    }

    private void header(Config config, Rect area) {
        int doneW = Math.max(44, ui.buttonWidth(DONE));
        boolean on = config.enabled;
        int switchW = ui.width(ENABLED) + Ui.SWITCH_W + 3 * Ui.INSET, switchX = area.right() - doneW - Ui.GAP - switchW;
        if (ui.toggleRow("enabled", switchX, area.y + (area.h - ui.rowH()) / 2, switchW, ENABLED, on, ENABLED_TIP) != on) {
            session.edit(c -> c.withEnabled(!on));
        }
        if (ui.button("done", area.right() - doneW, area.y, doneW, area.h, DONE, Ui.Style.PRIMARY, true, "Close (Esc)")) closed = true;
        int textY = ui.centered(area.y, area.h);
        String name = ui.ellipsize(Letterpress.NAME, switchX - Ui.GAP - area.x);
        ui.text(name, area.x, textY, Ui.TEXT);
        int offX = area.x + ui.width(name) + 8;
        if (session.host().unsaved()) ui.textFirstFit(offX, textY, switchX - Ui.GAP - offX, Ui.WARN, NOT_SAVED + ": see the log", NOT_SAVED);
        else if (!on) ui.textFirstFit(offX, textY, switchX - Ui.GAP - offX, Ui.WARN, "Off: the game uses its own fonts", "Off");
    }

    private void escape() {
        if (!ui.takeKey(UiKey.ESCAPE) || ui.disarm()) return;
        if (picking) closePicker();
        else if (layer.closeColorPicker()) relayout();
        else closed = true;
    }
}
