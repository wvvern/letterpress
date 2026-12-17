package dev.letterpress.modern.font;

//? if raw_glyph {
/*import com.mojang.blaze3d.font.GlyphInfo;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.GlyphSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.util.Mth;

import java.util.Random;

public final class RawSamples {
    public static final int NO_STAND_IN = -1;
    private static final int FEWEST_CHOICES = 4;

    private final int[][] choicesByWidth;

    private RawSamples(int[][] choicesByWidth) {
        this.choicesByWidth = choicesByWidth;
    }

    public static RawSamples ofStack() {
        GlyphSet set = Letterpress.glyphs();
        Int2ObjectMap<IntList> byWidth = set == null ? Int2ObjectMaps.<IntList>emptyMap() : GlyphWidths.samplesByWidth(set);
        int widest = -1;
        for (int width : byWidth.keySet()) widest = Math.max(widest, width);
        int[][] choicesByWidth = new int[widest + 1][];
        for (int width = 0; width <= widest; width++) {
            IntList choices = new IntArrayList();
            for (int distance = 0; distance <= widest && choices.size() < FEWEST_CHOICES; distance++) {
                addSameWidth(choices, byWidth, width - distance);
                if (distance > 0) addSameWidth(choices, byWidth, width + distance);
            }
            choicesByWidth[width] = choices.toIntArray();
        }
        return new RawSamples(choicesByWidth);
    }

    private static void addSameWidth(IntList choices, Int2ObjectMap<IntList> byWidth, int width) {
        IntList sameWidth = byWidth.get(width);
        if (sameWidth != null) choices.addAll(sameWidth);
    }

    public int standIn(GlyphInfo obfuscated, Int2ObjectMap<IntList> gameCodePointsByWidth, Random random) {
        int width = wholeWidth(obfuscated);
        if (choicesByWidth.length == 0) return ofNearestWidth(gameCodePointsByWidth, width, random);
        int[] choices = choicesByWidth[Mth.clamp(width, 0, choicesByWidth.length - 1)];
        return choices[random.nextInt(choices.length)];
    }

    private static int ofNearestWidth(Int2ObjectMap<IntList> codePointsByWidth, int width, Random random) {
        IntList nearest = null;
        int leastDistance = Integer.MAX_VALUE;
        for (Int2ObjectMap.Entry<IntList> sameWidth : codePointsByWidth.int2ObjectEntrySet()) {
            int distance = Math.abs(sameWidth.getIntKey() - width);
            if (distance >= leastDistance || sameWidth.getValue().isEmpty()) continue;
            leastDistance = distance;
            nearest = sameWidth.getValue();
        }
        return nearest == null ? NO_STAND_IN : nearest.getInt(random.nextInt(nearest.size()));
    }

    // FontSet.getRandomGlyph groups the code points by this number.
    private static int wholeWidth(GlyphInfo glyph) {
        return Mth.ceil(glyph.getAdvance(false));
    }
}
*///?}
