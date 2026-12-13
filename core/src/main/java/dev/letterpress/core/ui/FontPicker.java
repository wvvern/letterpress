package dev.letterpress.core.ui;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.Fonts;

import java.util.Collections;
import java.util.List;

final class FontPicker {
    static final String FOLDER = "config/" + Letterpress.MOD_ID + "/" + Fonts.FOLDER;
    static final String SCANNING = "Looking for fonts...";
    static final String NO_MATCH = "No font name contains ";
    static final String NO_FONTS = "No fonts found.";
    static final String FAMILY_ROW = "family.", STYLE_ROW = "face.";
    private static final String TITLE = "Choose a font";
    private static final String FOLDER_HINT = "Put font files (.ttf, .otf) into " + FOLDER + ", then click Rescan.";
    private static final String FILE_TAG = "file";
    private static final String SEARCH = "search", FAMILIES = "families", STYLES = "faces";

    private final Session session;
    private final Ui ui;
    private final Runnable close;
    private final TextField search = new TextField(48, TextField.PLAIN);
    private String clickedFamily;

    FontPicker(Session session, Ui ui, Runnable close) {
        this.session = session;
        this.ui = ui;
        this.close = close;
    }

    void opened() {
        search.set("");
        clickedFamily = null;
        ui.focus(SEARCH);
        ui.resetScroll(STYLES);
        Catalog catalog = session.host().catalog();
        FontEntry used = usedFace(catalog, session.selectedLayer());
        int usedFamily = used == null ? 0 : indexIgnoringCase(catalog.families(), used.family);
        ui.scrollTo(FAMILIES, Math.max(0, usedFamily - 2));
    }

    private static FontEntry usedFace(Catalog catalog, Layer layer) {
        return layer.font.isEmpty() ? null : catalog.find(layer.font);
    }

    private static int indexIgnoringCase(List<String> names, String name) {
        for (int i = 0; i < names.size(); i++) if (names.get(i).equalsIgnoreCase(name)) return i;
        return -1;
    }

    void draw(Rect area) {
        Layer layer = session.selectedLayer();
        Catalog catalog = session.host().catalog();
        boolean scanning = session.host().scanning();
        FontEntry used = usedFace(catalog, layer);
        String usedFamily = used == null ? null : used.family;
        List<String> families = catalog.familiesWith(search.text());
        keysOfTheSearch(families);
        String chosenFamily = clickedFamily != null ? clickedFamily : usedFamily;
        String shownFamily = chosenFamily != null && indexIgnoringCase(families, chosenFamily) >= 0 ? chosenFamily : null;

        int rowH = ui.buttonH(), hintH = ui.line() + 1;
        header(new Rect(area.x, area.y, area.w, rowH), layer, scanning);
        int searchY = area.y + rowH + Ui.INSET;
        searchRow(area.x, searchY, area.w, rowH, families.size(), scanning);
        int listsY = searchY + rowH + Ui.INSET, hintY = area.bottom() - hintH, listsH = hintY - 3 - listsY;
        int familiesW = area.w * 3 / 5 - 3, stylesX = area.x + familiesW + Ui.GAP;
        families(new Rect(area.x, listsY, familiesW, listsH), families, shownFamily, usedFamily, scanning);
        List<Catalog.Style> faces = shownFamily == null ? Collections.<Catalog.Style>emptyList() : catalog.styles(shownFamily);
        styles(new Rect(stylesX, listsY, area.right() - stylesX, listsH), faces, used);
        ui.textFirstFit(area.x, hintY + 1, area.w, Ui.FAINT, FOLDER_HINT, "Font files go into " + FOLDER, FOLDER);
        ui.tip(area.x, hintY, area.w, hintH, FOLDER_HINT);
    }

    private void keysOfTheSearch(List<String> families) {
        if (!ui.isFocused(SEARCH)) return;
        if (ui.takeKey(UiKey.ESCAPE)) {
            if (search.text().isEmpty()) close.run();
            else search.set("");
            session.relayout();
        } else if (!families.isEmpty() && ui.takeKey(UiKey.ENTER)) {
            clickedFamily = families.get(0);
            ui.resetScroll(FAMILIES);
            ui.resetScroll(STYLES);
            ui.focusWithKeys(FAMILY_ROW + 0);
            session.relayout();
        }
    }

    private void header(Rect area, Layer layer, boolean scanning) {
        if (ui.button("back", area.x, area.y, area.h, area.h, Icon.BACK, "", Ui.Style.GHOST, true, "Back (Esc)")) close.run();
        int rescanW = ui.buttonWidth("Rescan"), textY = ui.centered(area.y, area.h);
        int titleX = area.x + area.h + Ui.INSET, currentX = titleX + ui.width(TITLE) + 8, currentW = area.right() - rescanW - Ui.GAP - currentX;
        ui.text(TITLE, titleX, textY, Ui.TEXT);
        if (!layer.font.isEmpty()) ui.text(ui.ellipsize("Current: " + layer.font, currentW), currentX, textY, Ui.MUTED);
        String rescanTip = scanning ? "Still looking for fonts." : "Looks again for fonts on your system and in " + FOLDER + ".";
        if (ui.button("rescan", area.right() - rescanW, area.y, rescanW, area.h, "Rescan", Ui.Style.NORMAL, !scanning, rescanTip)) {
            session.host().rescan();
        }
    }

    private void searchRow(int x, int y, int w, int h, int matches, boolean scanning) {
        String count = scanning ? SCANNING : matches + (matches == 1 ? " family" : " families");
        int countW = ui.width(count), minFieldW = w / 2;
        boolean countFits = countW <= w - minFieldW - Ui.GAP;
        if (countFits) ui.textRight(count, x + w, ui.centered(y, h), scanning ? Ui.WARN : Ui.MUTED);
        int fieldW = countFits ? w - countW - Ui.GAP : w;
        if (ui.textField(SEARCH, search, x, y, fieldW, h, Icon.SEARCH, "Search fonts", "Type part of a font name.")) {
            ui.resetScroll(FAMILIES);
            session.relayout();
        }
    }

    private void families(Rect area, List<String> families, String shownFamily, String usedFamily, boolean scanning) {
        ui.round(area.x, area.y, area.w, area.h, Ui.PANEL);
        if (families.isEmpty()) {
            String why = !session.host().catalog().families().isEmpty() ? NO_MATCH + "\"" + search.text().trim() + "\"."
                    : scanning ? "Looking for the fonts of your system..." : NO_FONTS;
            ui.paragraph(why, area.x + Ui.INSET + 1, area.y + Ui.INSET, area.w - 2 * Ui.INSET - 2, Ui.MUTED);
            return;
        }
        Rect rows = new Rect(area.x + 1, area.y + 1, area.w - 2, area.h - 2);
        int rowH = ui.rowH(), visible = Math.max(1, rows.h / rowH);
        int first = ui.scroll(FAMILIES, rows, families.size(), rowH);
        int rowW = families.size() > visible ? rows.w - Ui.SCROLLBAR : rows.w;
        for (int i = first; i < Math.min(families.size(), first + visible); i++) {
            String family = families.get(i);
            boolean hasFile = session.host().catalog().hasFile(family);
            String tip = hasFile ? "From a file in your fonts folder." : null;
            boolean clicked = row(FAMILY_ROW + i, rows.x, rows.y + (i - first) * rowH, rowW, family, tip,
                    family.equalsIgnoreCase(shownFamily), family.equalsIgnoreCase(usedFamily), hasFile);
            if (clicked) {
                clickedFamily = family;
                ui.resetScroll(STYLES);
                session.relayout();
            }
        }
        ui.revealFocusedRow(FAMILIES, FAMILY_ROW, first, visible, families.size());
    }

    private void styles(Rect area, List<Catalog.Style> faces, FontEntry used) {
        ui.round(area.x, area.y, area.w, area.h, Ui.PANEL);
        if (faces.isEmpty()) {
            ui.paragraph("Click a family to see its styles.", area.x + Ui.INSET + 1, area.y + Ui.INSET, area.w - 2 * Ui.INSET - 2, Ui.MUTED);
            return;
        }
        Rect rows = new Rect(area.x + 1, area.y + 1, area.w - 2, area.h - 2);
        int rowH = ui.rowH(), visible = Math.max(1, rows.h / rowH);
        int first = ui.scroll(STYLES, rows, faces.size(), rowH);
        int rowW = faces.size() > visible ? rows.w - Ui.SCROLLBAR : rows.w;
        for (int i = first; i < Math.min(faces.size(), first + visible); i++) {
            Catalog.Style face = faces.get(i);
            FontEntry entry = face.entry;
            String tip = entry.fromFile() ? "From the file " + entry.fileName + " in your fonts folder." : null;
            boolean isUsed = entry == used;
            if (row(STYLE_ROW + i, rows.x, rows.y + (i - first) * rowH, rowW, entry.styleName(), tip, isUsed, isUsed, entry.fromFile())) {
                session.editSelected(l -> l.withFont(face.layerFont));
            }
        }
        ui.revealFocusedRow(STYLES, STYLE_ROW, first, visible, faces.size());
    }

    private boolean row(String id, int x, int y, int w, String name, String tip, boolean highlighted, boolean used, boolean fromFile) {
        int h = ui.rowH();
        if (highlighted) ui.round(x, y, w, h, Ui.CARD);
        int tagW = fromFile ? ui.width(FILE_TAG) + Ui.GAP : 0;
        String shownName = ui.ellipsize(name, w - 2 * Ui.INSET - 1 - tagW);
        String fullTip = shownName.equals(name) ? tip : tip == null ? name : name + ". " + tip;
        boolean clicked = ui.area(id, x, y, w, h, fullTip);
        if (used) ui.fill(x, y + 2, 2, h - 4, Ui.ACCENT);
        ui.text(shownName, x + Ui.INSET + 1, y + 2, highlighted ? Ui.TEXT : Ui.MUTED);
        if (fromFile) ui.textRight(FILE_TAG, x + w - Ui.INSET, y + 2, Ui.FAINT);
        return clicked;
    }
}
