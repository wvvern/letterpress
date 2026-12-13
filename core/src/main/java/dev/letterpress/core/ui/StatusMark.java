package dev.letterpress.core.ui;

import dev.letterpress.core.font.LayerStatus;

final class StatusMark {
    static final int SIZE = 7;

    private StatusMark() {}

    static int color(LayerStatus.State state) {
        switch (state) {
            case OK: return Ui.ACCENT;
            case NOT_FOUND: return Ui.WARN;
            case BLOCKED: case FAILED: return Ui.DANGER;
            default: return Ui.MUTED;
        }
    }

    static void draw(Ui ui, int x, int y, LayerStatus.State state) {
        int color = color(state);
        switch (state) {
            case OK:
                ui.round(x + 1, y + 1, 5, 5, color);
                break;
            case NOT_FOUND:
                ui.fill(x + 2, y, 3, 4, color);
                ui.fill(x + 2, y + 5, 3, 2, color);
                break;
            case BLOCKED:
                ui.round(x, y, SIZE, SIZE, color);
                ui.fill(x + 1, y + 3, 5, 1, Ui.WHITE);
                break;
            case FAILED:
                Icon.CLOSE.draw(ui, x, y, color);
                break;
            default:
                ui.outline(x + 1, y + 1, 5, 5, color);
        }
    }

    static void drawNoFont(Ui ui, int x, int y) {
        ui.fill(x + 1, y + 3, 5, 1, Ui.FAINT);
    }

    static String title(LayerStatus.State state) {
        switch (state) {
            case OK: return null;
            case NOT_FOUND: return "Not found";
            case BLOCKED: return "Blocked";
            case FAILED: return "Did not load";
            default: return "Loading";
        }
    }

    static String reason(LayerStatus status) {
        String why = status.message;
        return ".!?".indexOf(why.charAt(why.length() - 1)) >= 0 ? why : why + ".";
    }
}
