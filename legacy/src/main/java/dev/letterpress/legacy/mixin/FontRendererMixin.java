package dev.letterpress.legacy.mixin;

import dev.letterpress.legacy.LegacyFont;
import net.minecraft.client.gui.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Priority 500 is below the default of 1000 on purpose: Mixin puts the HEAD callbacks of all mixins before the same first
// instruction in rising priority, so the lowest priority runs first. These handlers must run before the HEAD handlers of
// other mods (Patcher's cached text for one), which would cancel the call and keep the mod's glyphs off the screen.
@Mixin(value = FontRenderer.class, priority = 500)
public abstract class FontRendererMixin {
    @Inject(method = "renderStringAtPos", at = @At("HEAD"), cancellable = true)
    private void letterpress$draw(String text, boolean shadow, CallbackInfo ci) {
        if (LegacyFont.draw((FontRenderer) (Object) this, text, shadow)) ci.cancel();
    }

    @Inject(method = "getStringWidth", at = @At("HEAD"), cancellable = true)
    private void letterpress$stringWidth(String text, CallbackInfoReturnable<Integer> cir) {
        int width = LegacyFont.stringWidth((FontRenderer) (Object) this, text);
        if (width != LegacyFont.RUN_VANILLA) cir.setReturnValue(width);
    }

    @Inject(method = "getCharWidth", at = @At("HEAD"), cancellable = true)
    private void letterpress$charWidth(char character, CallbackInfoReturnable<Integer> cir) {
        int width = LegacyFont.charWidth((FontRenderer) (Object) this, character);
        if (width != LegacyFont.RUN_VANILLA) cir.setReturnValue(width);
    }

    @Inject(method = "trimStringToWidth(Ljava/lang/String;IZ)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void letterpress$trim(String text, int width, boolean reverse, CallbackInfoReturnable<String> cir) {
        String trimmed = LegacyFont.trim((FontRenderer) (Object) this, text, width, reverse);
        if (trimmed != null) cir.setReturnValue(trimmed);
    }

    @Inject(method = "sizeStringToWidth", at = @At("HEAD"), cancellable = true)
    private void letterpress$lineBreak(String text, int wrapWidth, CallbackInfoReturnable<Integer> cir) {
        int length = LegacyFont.lineBreak((FontRenderer) (Object) this, text, wrapWidth);
        if (length != LegacyFont.RUN_VANILLA) cir.setReturnValue(length);
    }
}
