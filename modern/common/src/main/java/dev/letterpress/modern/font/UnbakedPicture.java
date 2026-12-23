package dev.letterpress.modern.font;

//? if unbaked_glyph {
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture;
//?} else {
/*import com.mojang.blaze3d.textures.GpuTexture;
*///?}
import dev.letterpress.core.DevMode;
import dev.letterpress.core.font.Glyph;

final class UnbakedPicture implements GlyphInfo, GlyphBitmap {
    private final Glyph glyph;

    UnbakedPicture(Glyph glyph) {
        this.glyph = glyph;
    }

    @Override public float getAdvance() { return glyph.advance; }

    @Override public float getBoldOffset() { return glyph.boldOffset; }

    @Override public float getShadowOffset() { return glyph.shadowOffset; }

    @Override public int getPixelWidth() { return glyph.width; }

    @Override public int getPixelHeight() { return glyph.height; }

    @Override public float getOversample() { return glyph.scale; }

    @Override public boolean isColored() { return true; }

    @Override public float getLeft() { return glyph.left; }

    @Override public float getTop() { return glyph.top; }

    @Override
    public void upload(int x, int y, GpuTexture texture) {
        int[] argb = glyph.pixels();
        try (NativeImage image = new NativeImage(NativeImage.Format.RGBA, glyph.width, glyph.height, false)) {
            for (int row = 0, i = 0; row < glyph.height; row++) {
                for (int column = 0; column < glyph.width; column++) image.setPixel(column, row, argb[i++]);
            }
            //? if >=26.4 {
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture, 0, 0, x, y);
            //?} elif >=26.2 {
            /*RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image, 0, 0, x, y);
            *///?} else {
            /*RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image, 0, 0, x, y, glyph.width, glyph.height, 0, 0);
            *///?}
        }
        DevMode.hookRan("glyph");
    }
}
//?}
