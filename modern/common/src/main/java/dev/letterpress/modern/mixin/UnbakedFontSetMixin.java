package dev.letterpress.modern.mixin;

//? if unbaked_glyph {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.GlyphProvider;
import dev.letterpress.core.DevMode;
import dev.letterpress.modern.ModernFonts;
import dev.letterpress.modern.font.UnbakedCaches;
import dev.letterpress.modern.font.UnbakedProvider;
import dev.letterpress.modern.font.UnbakedSelection;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Set;

@Mixin(FontSet.class)
public abstract class UnbakedFontSetMixin implements ModernFonts.Refreshable {
    @Unique private final UnbakedSelection letterpress$selection = new UnbakedSelection();
    @Unique private Set<FontOption> letterpress$options;
    @Unique private boolean letterpress$closed;

    @Shadow @Final private Int2ObjectMap<IntList> glyphsByWidth;

    @Shadow public abstract void reload(Set<FontOption> options);

    @Inject(method = "reload(Ljava/util/List;Ljava/util/Set;)V", at = @At("HEAD"))
    private void letterpress$track(List<GlyphProvider.Conditional> providers, Set<FontOption> options, CallbackInfo ci) {
        if (!UnbakedProvider.in(providers)) return;
        ModernFonts.track(this);
        DevMode.hookRan("provider");
    }

    @Inject(method = "reload(Ljava/util/Set;)V", at = @At("HEAD"))
    private void letterpress$keepOptions(Set<FontOption> options, CallbackInfo ci) {
        letterpress$options = options;
    }

    // require = 0: another mod may wrap the same call
    @WrapOperation(method = "reload(Ljava/util/Set;)V", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/font/FontSet;selectProviders(Ljava/util/List;Ljava/util/Set;)Ljava/util/List;"))
    private List<GlyphProvider> letterpress$select(FontSet set, List<GlyphProvider.Conditional> providers, Set<FontOption> options,
            Operation<List<GlyphProvider>> selectProviders) {
        DevMode.hookRan("select");
        return letterpress$selection.select(providers, options, glyphsByWidth, ofGame -> selectProviders.call(set, ofGame, options));
    }

    // The font manager caches the white glyph of a font texture that this reload closed, and before 26.3 it keeps it at an option change.
    @Inject(method = "reload(Ljava/util/Set;)V", at = @At("TAIL"))
    private void letterpress$invalidateCaches(Set<FontOption> options, CallbackInfo ci) {
        UnbakedCaches.invalidate();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void letterpress$markClosed(CallbackInfo ci) {
        letterpress$closed = true;
    }

    // A closed font set stays tracked until it is collected, and its reload would take the texture names of the font set that replaced it.
    @Override
    public void letterpress$refresh() {
        if (!letterpress$closed) reload(letterpress$options);
    }
}
//?}
