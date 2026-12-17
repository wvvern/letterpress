package dev.letterpress.legacy.mixin;

import dev.letterpress.core.DevMode;
import dev.letterpress.legacy.LegacyFont;
import net.minecraft.client.renderer.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlStateManager.class)
public abstract class GlStateManagerMixin {
    @Inject(method = "enableBlend", at = @At("HEAD"), require = 0)
    private static void letterpress$blendOn(CallbackInfo ci) {
        DevMode.hookRan("blend_on");
        LegacyFont.gameBlends(true);
    }

    @Inject(method = "disableBlend", at = @At("HEAD"), require = 0)
    private static void letterpress$blendOff(CallbackInfo ci) {
        DevMode.hookRan("blend_off");
        LegacyFont.gameBlends(false);
    }

    @Inject(method = "alphaFunc", at = @At("HEAD"), require = 0)
    private static void letterpress$alphaFunc(int func, float ref, CallbackInfo ci) {
        DevMode.hookRan("alpha_func");
        LegacyFont.gameAlphaTest(func, ref);
    }
}
