package dev.letterpress.modern.font;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntLists;
import net.minecraft.util.Mth;

final class GlyphWidths {
    private static volatile Samples lastSamples = new Samples(null, Int2ObjectMaps.<IntList>emptyMap());

    private GlyphWidths() {}

    static int wholeAdvance(Glyph glyph) {
        return Math.max(0, Mth.ceil(glyph.advance));
    }

    static Int2ObjectMap<IntList> samplesByWidth(GlyphSet set) {
        Samples last = lastSamples;
        if (last.set != set) lastSamples = last = new Samples(set, group(set));
        return last.byWidth;
    }

    private static Int2ObjectMap<IntList> group(GlyphSet set) {
        Int2ObjectMap<IntList> byWidth = new Int2ObjectOpenHashMap<>();
        for (int codePoint : set.sampleCodePoints()) {
            Glyph glyph = set.glyph(codePoint, GlyphSet.REGULAR);
            if (glyph == null) continue;
            int width = wholeAdvance(glyph);
            IntList sameWidth = byWidth.get(width);
            if (sameWidth == null) byWidth.put(width, sameWidth = new IntArrayList());
            sameWidth.add(codePoint);
        }
        for (Int2ObjectMap.Entry<IntList> entry : byWidth.int2ObjectEntrySet()) entry.setValue(IntLists.unmodifiable(entry.getValue()));
        return Int2ObjectMaps.unmodifiable(byWidth);
    }

    private static final class Samples {
        final GlyphSet set;
        final Int2ObjectMap<IntList> byWidth;

        Samples(GlyphSet set, Int2ObjectMap<IntList> byWidth) {
            this.set = set;
            this.byWidth = byWidth;
        }
    }
}
