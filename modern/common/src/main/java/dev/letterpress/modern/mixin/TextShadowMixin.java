package dev.letterpress.modern.mixin;

//? if raw_glyph || sheet_glyph || sheet_glyph_gpu {
/*import dev.letterpress.core.DevMode;
//? if <1.21.4 {
/^import dev.letterpress.modern.font.ShadowPass;
^///?}
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
//? if <1.21.4 {
/^import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Final;
^///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21.4 {
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/^import org.spongepowered.asm.mixin.injection.ModifyVariable;
^///?}

// With an offset of 0 the game draws the shadow behind the letter itself, where it darkens the smooth edges.
// require = 0: without this hook only text with the shadow at 0 differs, and a mod can replace the text renderer.
//? if >=1.21.4 {
@Mixin(BakedGlyph.GlyphInstance.class)
public abstract class TextShadowMixin {
    @Shadow public abstract float shadowOffset();

    @Inject(method = "hasShadow", at = @At("HEAD"), cancellable = true, require = 0)
    private void letterpress$noShadow(CallbackInfoReturnable<Boolean> cir) {
        DevMode.hookRan("shadow");
        if (shadowOffset() == 0f) cir.setReturnValue(false);
    }
}
//?} else {
/^@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
public abstract class TextShadowMixin {
    @Shadow @Final private boolean dropShadow;

    @ModifyVariable(method = "accept", at = @At("STORE"), require = 0)
    private BakedGlyph letterpress$noShadow(BakedGlyph picture, int index, Style style, int codePoint) {
        DevMode.hookRan("shadow");
        return dropShadow ? ShadowPass.pictureOf(picture, style.getFont(), codePoint) : picture;
    }
}
^///?}
*///?}
