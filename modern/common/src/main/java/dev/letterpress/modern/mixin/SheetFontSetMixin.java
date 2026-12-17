package dev.letterpress.modern.mixin;

//? if sheet_glyph || sheet_glyph_gpu {
/*import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import dev.letterpress.core.DevMode;
import dev.letterpress.modern.ModernFonts;
import dev.letterpress.modern.font.SheetProvider;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntList;
//? if >=1.20.5 {
import net.minecraft.client.gui.font.FontOption;
//?}
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if <1.20.5 {
/^import java.util.ArrayList;
^///?}
import java.util.Collections;
import java.util.List;
//? if >=1.20.5 {
import java.util.Set;
//?}

@Mixin(FontSet.class)
public abstract class SheetFontSetMixin implements ModernFonts.Refreshable {
    @Shadow @Final private ResourceLocation name;
    @Shadow @Final private Int2ObjectMap<IntList> glyphsByWidth;
    //? if >=1.20.5 {
    @Shadow private List<GlyphProvider.Conditional> allProviders;
    @Shadow private List<GlyphProvider> activeProviders;
    @Unique private Set<FontOption> letterpress$options;
    //?} else {
    /^@Shadow @Final private List<GlyphProvider> providers;
    ^///?}
    @Unique private boolean letterpress$provided;

    @Shadow public abstract BakedGlyph getGlyph(int codePoint);

    //? if >=1.20.5 {
    @Shadow public abstract void reload(Set<FontOption> options);

    @Inject(method = "reload(Ljava/util/Set;)V", at = @At("TAIL"))
    private void letterpress$provide(Set<FontOption> options, CallbackInfo ci) {
        if (!ModernFonts.replaces(name)) return;
        letterpress$options = options;
        activeProviders = SheetProvider.inFront(activeProviders, name);
    //?} else {
    /^@Shadow public abstract void reload(List<GlyphProvider> providers);

    @Unique
    private void letterpress$setProviders(List<GlyphProvider> selected) {
        providers.clear();
        providers.addAll(selected);
    }

    @Inject(method = "reload(Ljava/util/List;)V", at = @At("TAIL"))
    private void letterpress$provide(CallbackInfo ci) {
        if (!ModernFonts.replaces(name)) return;
        letterpress$setProviders(SheetProvider.inFront(providers, name));
    ^///?}
        letterpress$provided = true;
        ModernFonts.track(this);
        DevMode.hookRan("provider");
    }

    // require = 0: without this hook only obfuscated text differs, and a mod can replace the method.
    @Inject(method = "getRandomGlyph", at = @At("HEAD"), cancellable = true, require = 0)
    private void letterpress$obfuscate(GlyphInfo hidden, CallbackInfoReturnable<BakedGlyph> cir) {
        if (!letterpress$provided) return;
        DevMode.hookRan("obfuscate");
        int codePoint = SheetProvider.obfuscating(hidden, glyphsByWidth);
        if (codePoint != SheetProvider.PICK_OF_GAME) cir.setReturnValue(getGlyph(codePoint));
    }

    // The font manager closes its font sets at a resource reload, but they stay tracked until they are collected. A refresh of a
    // closed font set would register a font texture under the name that the new font set of the same font uses.
    @Inject(method = "close", at = @At("HEAD"))
    private void letterpress$closed(CallbackInfo ci) {
        letterpress$provided = false;
    }

    @Override
    public void letterpress$refresh() {
        if (!letterpress$provided) return;
        Int2ObjectMap<IntList> byWidth = new Int2ObjectOpenHashMap<>(glyphsByWidth);
        //? if >=1.20.5 {
        List<GlyphProvider.Conditional> all = allProviders;
        List<GlyphProvider> selected = activeProviders;
        // With no provider to select from, reload only drops the baked glyphs and the font textures. A selection asks the providers
        // for every code point of the font.
        allProviders = Collections.emptyList();
        try {
            reload(letterpress$options);
        } finally {
            allProviders = all;
            activeProviders = selected;
            glyphsByWidth.putAll(byWidth);
        }
        //?} else {
        /^List<GlyphProvider> selected = new ArrayList<>(providers);
        // reload closes the providers of this list, which belong to the game. With none to select from, it only drops the baked
        // glyphs and the font textures; a selection asks the providers for every code point of the font.
        providers.clear();
        try {
            reload(Collections.emptyList());
        } finally {
            letterpress$setProviders(selected);
            glyphsByWidth.putAll(byWidth);
        }
        ^///?}
    }
}
*///?}
