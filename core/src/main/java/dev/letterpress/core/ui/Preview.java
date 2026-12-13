package dev.letterpress.core.ui;

import java.util.ArrayList;
import java.util.List;

final class Preview {
    static final int EDGES = 5;
    private static final String RESET = "\u00a7r";
    private static final String[][] SAMPLE_ROWS = {
            {"Sphinx", "of", "black", "quartz,", "judge", "my", "vow.", "0123456789"},
            {"\u00a7lBold", "\u00a7oItalic", "\u00a7nUnderline", "\u00a7mStrike", "\u00a7cRed", "\u00a7aGreen", "\u00a79Blue"},
            {"\u00c5\u00e9\u00f1\u00f6\u00df", "\u041f\u0440\u0438\u0432\u0435\u0442", "\u0393\u03b5\u03b9\u03ac", "\u4f60\u597d",
                "\u3053\u3093\u306b\u3061\u306f", "\uc548\ub155", "\u2605", "\u2764", "\u2192"},
    };
    private static final String TIP = "How the text of the game looks with these settings. A character that a font does not have"
            + " comes from the next font of the list, and at last from the game.";

    private final Ui ui;

    Preview(Ui ui) {
        this.ui = ui;
    }

    Rect draw(int x, int bottom, int w, int maxLines) {
        List<String> lines = lines(w - 2 * Ui.INSET);
        if (lines.size() > maxLines) lines = lines(w - 2 * Ui.INSET - Ui.SCROLLBAR);
        int visible = Math.max(1, Math.min(lines.size(), maxLines)), pitch = ui.linePitch();
        int h = visible * pitch + EDGES;
        Rect area = new Rect(x, bottom - h, w, h);
        ui.round(area.x, area.y, area.w, area.h, Ui.PANEL);
        ui.tip(area.x, area.y, area.w, area.h, TIP);
        int first = ui.scrollIndex("preview", area, lines.size() - visible, 1, h * visible / Math.max(1, lines.size()));
        for (int i = first; i < Math.min(lines.size(), first + visible); i++) {
            ui.text(lines.get(i), x + Ui.INSET, area.y + 3 + (i - first) * pitch, Ui.WHITE, true);
        }
        return area;
    }

    // A sample ends with a reset code, so that a line is one text with the spaces of its font and each sample keeps its own style.
    private List<String> lines(int w) {
        List<String> lines = new ArrayList<String>();
        for (String[] row : SAMPLE_ROWS) {
            String line = "";
            for (String sample : row) {
                String longer = line.isEmpty() ? sample + RESET : line + " " + sample + RESET;
                if (ui.width(longer) <= w) {
                    line = longer;
                } else if (ui.width(sample) <= w) {
                    if (!line.isEmpty()) lines.add(line);
                    line = sample + RESET;
                }
            }
            if (!line.isEmpty()) lines.add(line);
        }
        return lines;
    }
}
