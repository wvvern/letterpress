package dev.letterpress.core.font;

import dev.letterpress.core.config.Layer;

final class LoadedLayer {
    // Default_Ignorable_Code_Point of Unicode, without the Hangul fillers, which are blank letters with a width. Java has no method for
    // it, and the categories of Java 8 lack some of them.
    private static final int[] FIRST_AND_LAST_OF_THE_INVISIBLE = {
        0xAD, 0xAD, 0x34F, 0x34F, 0x61C, 0x61C, 0x17B4, 0x17B5, 0x180B, 0x180F, 0x200B, 0x200F, 0x202A, 0x202E, 0x2060, 0x206F,
        0xFE00, 0xFE0F, 0xFEFF, 0xFEFF, 0xFFF0, 0xFFF8, 0x1BCA0, 0x1BCA3, 0x1D173, 0x1D17A, 0xE0000, 0xE0FFF};

    final Layer layer;
    final OpenFont font;

    LoadedLayer(Layer layer, OpenFont font) {
        this.layer = layer;
        this.font = font;
    }

    boolean draws(int codePoint) {
        return layer.takes(codePoint) && (font.has(codePoint) || isInvisible(codePoint));
    }

    // Joiners, direction marks, variation selectors and the like. Many fonts have help marks for them, and the game's own font draws
    // boxes with letters.
    static boolean isInvisible(int codePoint) {
        for (int i = 0; i < FIRST_AND_LAST_OF_THE_INVISIBLE.length && codePoint >= FIRST_AND_LAST_OF_THE_INVISIBLE[i]; i += 2) {
            if (codePoint <= FIRST_AND_LAST_OF_THE_INVISIBLE[i + 1]) return true;
        }
        return false;
    }
}
