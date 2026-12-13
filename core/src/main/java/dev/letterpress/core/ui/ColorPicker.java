package dev.letterpress.core.ui;

final class ColorPicker {
    static final int HEIGHT = 44;
    private static final int[] PALETTE = {
            0xFFFFFF, 0xC8C8C8, 0x8C8C8C, 0x505050, 0xFFF4E0, 0xE0F0FF, 0x6D4C41, 0xFF7043,
            0xE53935, 0xFB8C00, 0xFDD835, 0x7CB342, 0x43A047, 0x00ACC1, 0x1E88E5, 0x8E24AA,
    };
    private static final int PALETTE_COLUMNS = 8;
    private static final int MAX_SQUARE_W = 84;
    private static final int HUE_BAR_W = 8;
    private static final int SWATCH = 9, CELL = SWATCH + 2;
    private static final int MARKER = 5;
    private static final int OPAQUE = 0xFF000000;

    private final Ui ui;
    // Kept apart from the color, which has no hue at zero saturation or brightness.
    private float hue, saturation, brightness;
    private int shown = ColorField.NO_COLOR;

    ColorPicker(Ui ui) {
        this.ui = ui;
    }

    static int rgb(float hue, float saturation, float brightness) {
        float sector = (hue - (float) Math.floor(hue)) * 6f;
        int index = (int) sector;
        float rise = sector - index;
        float low = brightness * (1 - saturation);
        float falling = brightness * (1 - saturation * rise), rising = brightness * (1 - saturation * (1 - rise));
        float r, g, b;
        switch (index) {
            case 0: r = brightness; g = rising; b = low; break;
            case 1: r = falling; g = brightness; b = low; break;
            case 2: r = low; g = brightness; b = rising; break;
            case 3: r = low; g = falling; b = brightness; break;
            case 4: r = rising; g = low; b = brightness; break;
            default: r = brightness; g = low; b = falling;
        }
        return Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }

    int draw(String id, int x, int y, int w, int rgb) {
        if (rgb != shown) show(rgb);
        int squareW = Math.min(MAX_SQUARE_W, w / 3);
        int hueX = x + squareW + 4, paletteX = hueX + HUE_BAR_W + 6;
        boolean squareDragged = square(id + ".sv", x, y, squareW);
        boolean hueDragged = hueBar(id + ".hue", hueX, y);
        if (squareDragged || hueDragged) shown = rgb(hue, saturation, brightness);
        Integer picked = palette(id + ".pal.", paletteX, y, x + w - paletteX);
        if (picked != null) show(picked);
        return shown;
    }

    private void show(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255f, g = (rgb >> 8 & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), spread = max - Math.min(r, Math.min(g, b));
        saturation = max == 0 ? 0 : spread / max;
        brightness = max;
        if (spread > 0) {
            float turn = (max == r ? (g - b) / spread : max == g ? (b - r) / spread + 2 : (r - g) / spread + 4) / 6f;
            hue = turn < 0 ? turn + 1 : turn;
        }
        shown = rgb;
    }

    private boolean square(String id, int x, int y, int w) {
        for (int cy = 0; cy < HEIGHT; cy += 3) {
            for (int cx = 0; cx < w; cx += 3) {
                int color = OPAQUE | rgb(hue, cx / (float) (w - 1), 1 - cy / (float) (HEIGHT - 1));
                ui.fill(x + cx, y + cy, Math.min(3, w - cx), Math.min(3, HEIGHT - cy), color);
            }
        }
        int markerX = x + Math.round(saturation * (w - 1)) - MARKER / 2, markerY = y + Math.round((1 - brightness) * (HEIGHT - 1)) - MARKER / 2;
        int insideX = Math.max(x, Math.min(markerX, x + w - MARKER)), insideY = Math.max(y, Math.min(markerY, y + HEIGHT - MARKER));
        ui.outline(insideX, insideY, MARKER, MARKER, brightness > 0.5f ? OPAQUE : Ui.WHITE);
        ui.tip(x, y, w, HEIGHT, "Saturation and brightness.");
        float[] at = ui.dragArea(id, x, y, w, HEIGHT);
        if (at == null) return false;
        saturation = at[0];
        brightness = 1 - at[1];
        return true;
    }

    private boolean hueBar(String id, int x, int y) {
        for (int cy = 0; cy < HEIGHT; cy += 2) ui.fill(x, y + cy, HUE_BAR_W, Math.min(2, HEIGHT - cy), OPAQUE | rgb(cy / (float) HEIGHT, 1, 1));
        ui.fill(x - 1, y + Math.round(hue * (HEIGHT - 1)), HUE_BAR_W + 2, 1, Ui.WHITE);
        ui.tip(x, y, HUE_BAR_W, HEIGHT, "Hue.");
        float[] at = ui.dragArea(id, x, y, HUE_BAR_W, HEIGHT);
        if (at == null) return false;
        hue = Math.min(at[1], 0.999f);
        return true;
    }

    private Integer palette(String idPrefix, int x, int y, int w) {
        int fitting = w / CELL, rows = HEIGHT / CELL;
        int columns = fitting >= PALETTE_COLUMNS ? PALETTE_COLUMNS : Math.min(fitting, PALETTE.length / rows);
        Integer picked = null;
        for (int i = 0; i < Math.min(PALETTE.length, columns * rows); i++) {
            int cellX = x + i % columns * CELL, cellY = y + i / columns * CELL;
            boolean clicked = ui.area(idPrefix + i, cellX, cellY, CELL, CELL, ColorField.format(PALETTE[i]));
            if (PALETTE[i] == shown) ui.outline(cellX, cellY, CELL, CELL, Ui.ACCENT);
            ui.swatch(cellX + 1, cellY + 1, SWATCH, SWATCH, OPAQUE | PALETTE[i]);
            if (clicked) picked = PALETTE[i];
        }
        return picked;
    }
}
