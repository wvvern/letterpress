package dev.letterpress.modern.mixin;

//? if raw_glyph {
/*import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.RawGlyph;
import dev.letterpress.core.DevMode;
import dev.letterpress.modern.ModernFonts;
import dev.letterpress.modern.font.RawProvider;
import dev.letterpress.modern.font.RawSamples;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Mixin(FontSet.class)
public abstract class RawFontSetMixin implements ModernFonts.Refreshable {
    @Shadow @Final private static EmptyGlyph SPACE_GLYPH;
    @Shadow @Final private static Random RANDOM;
    @Shadow @Final private ResourceLocation name;
    @Shadow @Final private List<GlyphProvider> providers;
    @Shadow @Final private Int2ObjectMap<GlyphInfo> glyphInfos;
    @Shadow @Final private Int2ObjectMap<IntList> glyphsByWidth;

    @Unique private boolean letterpress$provided;
    @Unique private RawSamples letterpress$samples;

    @Shadow public abstract BakedGlyph getGlyph(int codePoint);
    @Shadow public abstract void reload(List<GlyphProvider> gameProviders);

    // After the selection and not in its list: there the game asks the first provider for every code point that any provider of
    // the font supports, which are more than 50 000 with its Unifont.
    @Inject(method = "reload", at = @At("RETURN"))
    private void letterpress$provide(List<GlyphProvider> gameProviders, CallbackInfo ci) {
        if (!ModernFonts.replaces(name)) return;
        RawProvider.putFirst(providers, name);
        letterpress$provided = true;
        letterpress$samples = RawSamples.ofStack();
        ModernFonts.track(this);
        DevMode.hookRan("provider");
    }

    // The font manager closes its font sets at a resource reload, but they stay tracked until they are collected. A refresh of a
    // closed font set would register a font texture under the name that the new font set of the same font uses.
    @Inject(method = "close", at = @At("HEAD"))
    private void letterpress$closed(CallbackInfo ci) {
        letterpress$provided = false;
    }

    // getGlyphInfo answers from glyphInfos before it comes to the advance that the game has for a space.
    @Inject(method = "getGlyphInfo", at = @At("HEAD"))
    private void letterpress$space(int codePoint, CallbackInfoReturnable<GlyphInfo> cir) {
        if (codePoint != ' ' || !letterpress$provided || glyphInfos.containsKey(codePoint)) return;
        GlyphInfo space = RawProvider.space(name);
        if (space == null) return;
        glyphInfos.put(codePoint, space);
        DevMode.hookRan("space");
    }

    @Inject(method = "stitch", at = @At("HEAD"), cancellable = true)
    private void letterpress$blank(RawGlyph glyph, CallbackInfoReturnable<BakedGlyph> cir) {
        if (RawProvider.isBlank(glyph)) cir.setReturnValue(SPACE_GLYPH);
    }

    // The game looks for a code point of exactly the same whole width and draws its missing glyph when it has none. Its table has
    // the widths of its own fonts, which a glyph of the mod need not have.
    @Inject(method = "getRandomGlyph", at = @At("HEAD"), cancellable = true)
    private void letterpress$obfuscate(GlyphInfo obfuscated, CallbackInfoReturnable<BakedGlyph> cir) {
        if (!letterpress$provided || !RawProvider.gave(obfuscated)) return;
        int standIn = letterpress$samples.standIn(obfuscated, glyphsByWidth, RANDOM);
        if (standIn == RawSamples.NO_STAND_IN) return;
        cir.setReturnValue(getGlyph(standIn));
        DevMode.hookRan("obfuscate");
    }

    @Override
    public void letterpress$refresh() {
        if (!letterpress$provided) return;
        Int2ObjectMap<IntList> byWidth = new Int2ObjectOpenHashMap<>(glyphsByWidth);
        List<GlyphProvider> selected = new ArrayList<>(providers);
        // reload closes the providers of this list, which belong to the game. With none to select from, it only drops the baked
        // glyphs and the font textures; a selection asks the providers for every code point of the font.
        providers.clear();
        try {
            reload(Collections.emptyList());
        } finally {
            providers.clear();
            providers.addAll(selected);
            glyphsByWidth.putAll(byWidth);
        }
    }
}
*///?}
