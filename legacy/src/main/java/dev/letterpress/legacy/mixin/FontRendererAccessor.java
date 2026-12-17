package dev.letterpress.legacy.mixin;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FontRenderer.class)
public interface FontRendererAccessor {
    @Accessor("colorCode")
    int[] letterpress$colorCode();

    @Accessor("locationFontTexture")
    ResourceLocation letterpress$fontTexture();

    @Accessor("posX")
    float letterpress$posX();

    @Accessor("posX")
    void letterpress$posX(float x);

    @Accessor("posY")
    float letterpress$posY();

    @Accessor("posY")
    void letterpress$posY(float y);

    @Accessor("red")
    float letterpress$red();

    @Accessor("blue")
    float letterpress$blue();

    @Accessor("green")
    float letterpress$green();

    @Accessor("alpha")
    float letterpress$alpha();

    @Accessor("randomStyle")
    void letterpress$randomStyle(boolean on);

    @Accessor("boldStyle")
    void letterpress$boldStyle(boolean on);

    @Accessor("italicStyle")
    void letterpress$italicStyle(boolean on);

    @Accessor("underlineStyle")
    void letterpress$underlineStyle(boolean on);

    @Accessor("strikethroughStyle")
    void letterpress$strikethroughStyle(boolean on);

    @Invoker("renderStringAtPos")
    void letterpress$renderStringAtPos(String text, boolean shadow);
}
