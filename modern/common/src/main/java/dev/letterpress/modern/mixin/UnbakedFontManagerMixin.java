package dev.letterpress.modern.mixin;

//? if unbaked_glyph {
import com.mojang.blaze3d.font.GlyphProvider;
import dev.letterpress.modern.font.UnbakedProvider;
import net.minecraft.client.gui.font.FontManager;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

@Mixin(FontManager.class)
public abstract class UnbakedFontManagerMixin {
    @ModifyVariable(method = "createFontSet", at = @At("HEAD"), argsOnly = true)
    //? if >=1.21.11 {
    private List<GlyphProvider.Conditional> letterpress$first(List<GlyphProvider.Conditional> providers, Identifier id) {
    //?} else {
    /*private List<GlyphProvider.Conditional> letterpress$first(List<GlyphProvider.Conditional> providers, ResourceLocation id) {
    *///?}
        return UnbakedProvider.first(id, providers);
    }
}
//?}
