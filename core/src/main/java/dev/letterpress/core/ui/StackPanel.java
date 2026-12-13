package dev.letterpress.core.ui;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.font.LayerStatus;

final class StackPanel {
    static final String NO_FONT = "No font chosen";
    static final String GAME_ROW = "Minecraft and resource packs";
    static final String ROW = "layer.";
    private static final String GAME_TIP = "The game draws what your fonts do not have, with its own font and the fonts of resource packs.";
    private static final String ADD = "Add font";
    private static final String KEEP = "Keep pack icons";
    private static final String KEEP_TIP = "Leaves the icons of servers and resource packs to the game, so that your fonts do not"
            + " replace them.";
    private static final String MOVE_UP_TIP = "Move up. The game tries the fonts from the top.";
    private static final String MOVE_DOWN_TIP = "Move down. The game tries the fonts from the top.";
    private static final String LIST = "layers";
    private static final int MARK_W = StatusMark.SIZE + 2 * Ui.INSET;
    private static final int ROW_BUTTON_W = 13;
    private static final int ROW_BUTTONS_W = 3 * ROW_BUTTON_W;

    private final Session session;
    private final Ui ui;
    private final Runnable openPicker;
    private int revealedSelection = Session.NONE;

    StackPanel(Session session, Ui ui, Runnable openPicker) {
        this.session = session;
        this.ui = ui;
        this.openPicker = openPicker;
    }

    int wantedWidth() {
        int gameRow = ui.width(GAME_ROW) + MARK_W + Ui.INSET, keep = ui.width(KEEP) + Ui.SWITCH_W + 3 * Ui.INSET;
        return Math.max(gameRow, Math.max(keep, ui.buttonWidth(ADD) + Icon.PLUS.w + Ui.INSET));
    }

    void draw(Rect area) {
        Config config = session.config();
        int layers = config.layers.size(), rows = layers + 1;
        int widestPitch = ui.buttonH() + 1, room = Math.max(widestPitch, area.h - (Ui.INSET + ui.buttonH()) - (Ui.GAP + ui.rowH()));
        int pitch = widestPitch;
        while (pitch > widestPitch - 2 && rows * pitch > room) pitch--;
        if (rows * pitch > room) pitch = widestPitch;
        int visible = Math.max(1, Math.min(rows, room / pitch)), listH = visible * pitch;
        int first = ui.scroll(LIST, new Rect(area.x, area.y, area.w, listH), rows, pitch);
        revealSelection(first, visible);
        int rowW = rows > visible ? area.w - Ui.SCROLLBAR : area.w;
        for (int i = first; i < Math.min(rows, first + visible); i++) {
            int rowY = area.y + (i - first) * pitch;
            if (i == layers) gameRow(area.x, rowY, rowW, pitch - 1);
            else layerRow(config, i, area.x, rowY, rowW, pitch - 1);
        }
        ui.revealFocusedRow(LIST, ROW, first, visible, rows);
        addButton(area.x, area.y + listH + Ui.INSET - 1, area.w, layers);
        boolean keep = config.keepPackGlyphs;
        if (ui.toggleRow("keep", area.x, area.bottom() - ui.rowH(), area.w, KEEP, keep, KEEP_TIP) != keep) {
            session.edit(c -> c.withKeepPackGlyphs(!keep));
        }
    }

    private void addButton(int x, int y, int w, int layers) {
        boolean full = layers >= Config.MAX_LAYERS;
        String tip = full ? "The list holds " + Config.MAX_LAYERS + " fonts at most."
                : layers == 0 ? "Choose a font to draw the text of the game with."
                : "Adds a font below the others, for the characters that they do not have.";
        Ui.Style style = layers == 0 ? Ui.Style.PRIMARY : Ui.Style.NORMAL;
        if (ui.button("add", x, y, w, ui.buttonH(), Icon.PLUS, ADD, style, !full, tip) && session.addLayer()) openPicker.run();
    }

    private void revealSelection(int first, int visible) {
        int selected = session.selected();
        if (selected == revealedSelection) return;
        revealedSelection = selected;
        if (selected == Session.NONE || selected >= first && selected < first + visible) return;
        ui.scrollTo(LIST, selected < first ? selected : selected - visible + 1);
        session.relayout();
    }

    private void layerRow(Config config, int index, int x, int y, int w, int h) {
        Layer layer = config.layers.get(index);
        boolean selected = index == session.selected();
        LayerStatus status = session.status(index);
        String name = layer.font.isEmpty() ? NO_FONT : layer.font;
        int nameW = w - MARK_W - (selected ? ROW_BUTTONS_W : 0) - Ui.INSET;
        String shownName = ui.ellipsize(name, nameW);
        String tip = rowTip(layer, status, selected);
        if (!shownName.equals(name)) tip = tip == null ? name : name + ". " + tip;
        if (selected) {
            ui.round(x, y, w, h, Ui.CARD);
            ui.fill(x, y + 2, 2, h - 4, Ui.ACCENT);
            ui.tip(x, y, w - ROW_BUTTONS_W, h, tip);
            ui.focusStop(ROW + index, x, y, w - ROW_BUTTONS_W, h);
        } else if (ui.area(ROW + index, x, y, w, h, tip)) {
            session.select(index);
        }
        int markX = x + Ui.INSET, markY = y + (h - StatusMark.SIZE + 1) / 2;
        if (layer.font.isEmpty()) StatusMark.drawNoFont(ui, markX, markY);
        else StatusMark.draw(ui, markX, markY, status.state);
        ui.text(shownName, x + MARK_W, ui.centered(y, h), layer.font.isEmpty() ? Ui.FAINT : Ui.TEXT);
        if (selected) rowButtons(index, config.layers.size(), x + w - ROW_BUTTONS_W, y, h);
    }

    private static String rowTip(Layer layer, LayerStatus status, boolean selected) {
        String title = layer.font.isEmpty() ? null : StatusMark.title(status.state);
        if (title == null) return null;
        return selected || status.state == LayerStatus.State.LOADING ? title + "." : title + ". Select it to see why.";
    }

    private void rowButtons(int index, int layers, int x, int y, int h) {
        int w = ROW_BUTTON_W;
        if (ui.button("layer.up", x, y, w, h, Icon.UP, "", Ui.Style.GHOST, index > 0, MOVE_UP_TIP)) {
            session.moveSelected(-1);
        }
        if (ui.button("layer.down", x + w, y, w, h, Icon.DOWN, "", Ui.Style.GHOST, index < layers - 1, MOVE_DOWN_TIP)) {
            session.moveSelected(1);
        }
        if (ui.confirmButton("layer.remove", x + 2 * w, y, w, h, Icon.CLOSE, "Remove this font from the list.", "Click again to remove it.")) {
            session.removeSelected();
        }
    }

    private void gameRow(int x, int y, int w, int h) {
        int markX = x + Ui.INSET, markY = y + (h - StatusMark.SIZE + 1) / 2;
        ui.fill(markX, markY, 3, 3, Ui.FAINT);
        ui.fill(markX + 4, markY + 4, 3, 3, Ui.FAINT);
        ui.fill(markX + 4, markY, 3, 3, Ui.BORDER);
        ui.fill(markX, markY + 4, 3, 3, Ui.BORDER);
        ui.textFirstFit(x + MARK_W, ui.centered(y, h), w - MARK_W - Ui.INSET, Ui.FAINT, GAME_ROW, "Minecraft and packs", "Minecraft");
        ui.tip(x, y, w, h, GAME_TIP);
    }
}
