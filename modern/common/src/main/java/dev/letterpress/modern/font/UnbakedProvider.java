package dev.letterpress.modern.font;

//? if unbaked_glyph {
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.modern.ModernFonts;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.gui.font.FontOption;

import java.util.ArrayList;
import java.util.List;

public final class UnbakedProvider implements GlyphProvider {
    static final UnbakedProvider INSTANCE = new UnbakedProvider();

    private UnbakedProvider() {}

    public static List<GlyphProvider.Conditional> first(Object fontId, List<GlyphProvider.Conditional> providers) {
        if (!ModernFonts.replaces(fontId)) return providers;
        List<GlyphProvider.Conditional> withThis = new ArrayList<>(providers.size() + 1);
        withThis.add(new GlyphProvider.Conditional(INSTANCE, FontOption.Filter.ALWAYS_PASS));
        withThis.addAll(providers);
        return withThis;
    }

    public static boolean in(List<GlyphProvider.Conditional> providers) {
        for (GlyphProvider.Conditional conditional : providers) {
            if (conditional.provider() == INSTANCE) return true;
        }
        return false;
    }

    @Override
    public UnbakedGlyph getGlyph(int codePoint) {
        GlyphSet set = Letterpress.glyphs();
        return set == null ? null : UnbakedLetter.of(set, codePoint);
    }

    @Override
    public IntSet getSupportedGlyphs() {
        GlyphSet set = Letterpress.glyphs();
        return set == null ? new IntOpenHashSet() : new IntOpenHashSet(set.sampleCodePoints());
    }
}
//?}
