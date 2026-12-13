package dev.letterpress.modern.font;

//? if unbaked_glyph {
import com.mojang.blaze3d.font.GlyphProvider;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.GlyphSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.client.gui.font.FontOption;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public final class UnbakedSelection {
    private List<GlyphProvider.Conditional> providers;
    private Set<FontOption> options;
    private List<GlyphProvider> gameProviders;
    private Int2ObjectMap<IntList> gameCodePointsByWidth;

    public List<GlyphProvider> select(List<GlyphProvider.Conditional> providers, Set<FontOption> options, Int2ObjectMap<IntList> codePointsByWidth,
            Function<List<GlyphProvider.Conditional>, List<GlyphProvider>> selectProviders) {
        if (!UnbakedProvider.in(providers)) return selectProviders.apply(providers);
        // selectProviders asks the providers for each code point that one of them has (over 200 000 with Unifont): hundreds of milliseconds.
        if (providers != this.providers || !options.equals(this.options)) {
            List<GlyphProvider.Conditional> ofGame = new ArrayList<>(providers);
            ofGame.removeIf(conditional -> conditional.provider() == UnbakedProvider.INSTANCE);
            gameProviders = selectProviders.apply(ofGame);
            gameCodePointsByWidth = new Int2ObjectOpenHashMap<>(codePointsByWidth);
            this.providers = providers;
            this.options = options;
        } else {
            codePointsByWidth.putAll(gameCodePointsByWidth);
        }
        replaceWithSamples(codePointsByWidth);
        List<GlyphProvider> selected = new ArrayList<>(gameProviders.size() + 1);
        selected.add(UnbakedProvider.INSTANCE);
        selected.addAll(gameProviders);
        return selected;
    }

    private static void replaceWithSamples(Int2ObjectMap<IntList> codePointsByWidth) {
        GlyphSet set = Letterpress.glyphs();
        Int2ObjectMap<IntList> samplesByWidth = set == null ? Int2ObjectMaps.<IntList>emptyMap() : GlyphWidths.samplesByWidth(set);
        IntSet samples = new IntOpenHashSet();
        for (IntList sameWidth : samplesByWidth.values()) samples.addAll(sameWidth);
        ObjectIterator<Int2ObjectMap.Entry<IntList>> entries = codePointsByWidth.int2ObjectEntrySet().iterator();
        while (entries.hasNext()) {
            Int2ObjectMap.Entry<IntList> entry = entries.next();
            IntList kept = withoutAny(entry.getValue(), samples);
            if (kept.isEmpty()) entries.remove();
            else entry.setValue(kept);
        }
        for (Int2ObjectMap.Entry<IntList> entry : samplesByWidth.int2ObjectEntrySet()) {
            IntList merged = new IntArrayList(entry.getValue());
            IntList ofGame = codePointsByWidth.get(entry.getIntKey());
            if (ofGame != null) merged.addAll(ofGame);
            codePointsByWidth.put(entry.getIntKey(), merged);
        }
    }

    private static IntList withoutAny(IntList codePoints, IntSet removed) {
        IntList kept = null;
        for (int i = 0; i < codePoints.size(); i++) {
            int codePoint = codePoints.getInt(i);
            if (removed.contains(codePoint)) {
                if (kept == null) kept = new IntArrayList(codePoints.subList(0, i));
            } else if (kept != null) {
                kept.add(codePoint);
            }
        }
        return kept == null ? codePoints : kept;
    }
}
//?}
