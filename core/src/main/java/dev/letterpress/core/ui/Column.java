package dev.letterpress.core.ui;

import java.util.List;
import java.util.function.IntUnaryOperator;

final class Column {
    interface Draw {
        void at(int x, int y, int w);
    }

    static final class Item {
        private final IntUnaryOperator heightAtWidth;
        private final Draw draw;

        Item(IntUnaryOperator heightAtWidth, Draw draw) {
            this.heightAtWidth = heightAtWidth;
            this.draw = draw;
        }

        Item(int height, Draw draw) {
            this(w -> height, draw);
        }
    }

    private Column() {}

    static void draw(Ui ui, String id, Rect area, List<Item> items) {
        int w = area.w;
        int[] heights = heights(items, w);
        if (sum(heights, 0) > area.h) {
            w -= Ui.SCROLLBAR;
            heights = heights(items, w);
        }
        int first = ui.scrollIndex(id, area, lastFirst(heights, area.h), 1, area.h * area.h / Math.max(1, sum(heights, 0)));
        int y = area.y, last = first - 1, focused = -1, firstWithWidgets = -1, lastWithWidgets = -1;
        for (int i = first; i < items.size() && y + heights[i] <= area.bottom(); i++) {
            boolean focusWasDrawn = ui.focusWasDrawn();
            int widgetsBefore = ui.focusableCount();
            items.get(i).draw.at(area.x, y, w);
            if (!focusWasDrawn && ui.focusWasDrawn()) focused = i;
            if (ui.focusableCount() > widgetsBefore) {
                if (firstWithWidgets < 0) firstWithWidgets = i;
                lastWithWidgets = i;
            }
            y += heights[i];
            last = i;
        }
        if (focused < 0) return;
        ui.revealFocused(id, first, focused == firstWithWidgets && first > 0, focused == lastWithWidgets && last < items.size() - 1);
    }

    private static int lastFirst(int[] heights, int room) {
        int first = 0;
        while (first < heights.length - 1 && sum(heights, first) > room) first++;
        return first;
    }

    private static int[] heights(List<Item> items, int w) {
        int[] out = new int[items.size()];
        for (int i = 0; i < out.length; i++) out[i] = items.get(i).heightAtWidth.applyAsInt(w);
        return out;
    }

    private static int sum(int[] heights, int from) {
        int total = 0;
        for (int i = from; i < heights.length; i++) total += heights[i];
        return total;
    }
}
