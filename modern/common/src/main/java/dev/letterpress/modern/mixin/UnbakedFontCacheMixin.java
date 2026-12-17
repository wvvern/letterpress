package dev.letterpress.modern.mixin;

//? if unbaked_glyph {
import dev.letterpress.modern.font.UnbakedCaches;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.font.FontManager$CachedFontProvider")
public abstract class UnbakedFontCacheMixin implements UnbakedCaches.Cache {
    @Shadow public abstract void invalidate();

    @Inject(method = "<init>", at = @At("RETURN"))
    private void letterpress$track(CallbackInfo ci) {
        UnbakedCaches.track(this);
    }

    @Override
    public void letterpress$invalidate() {
        invalidate();
    }
}
//?}
