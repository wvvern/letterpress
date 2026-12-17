package dev.letterpress.modern.mixin;

//? if >=26.3 {
import dev.letterpress.core.DevMode;
import dev.letterpress.modern.font.DebugScaledGlyph;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// require = 0: without these hooks only the debug screen is rough.
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScaleMixin {
    @ModifyArg(method = "extractRenderState", index = 0, require = 0,
            at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;"))
    private float letterpress$enter(float shareOfGuiScale) {
        DevMode.hookRan("debug_scale");
        DebugScaledGlyph.enter(shareOfGuiScale);
        return shareOfGuiScale;
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"), require = 0)
    private void letterpress$leave(CallbackInfo ci) {
        DebugScaledGlyph.leave();
    }
}
//?}
