package dev.letterpress.modern.font;

//? if sheet_glyph || sheet_glyph_gpu {
/*import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.SheetGlyphInfo;
import com.mojang.blaze3d.platform.NativeImage;
//? if sheet_glyph_gpu {
/^import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
^///?}
import dev.letterpress.core.DevMode;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
//? if <1.20.5 {
/^import dev.letterpress.modern.ModernFonts;
^///?}
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

public class SheetProvider implements GlyphProvider {
    public static final int PICK_OF_GAME = -1;
    private static final SheetProvider INSTANCE = new SheetProvider();
    private static final Random RANDOM = new Random();

    //? if <1.20.5 {
    /^private static final SheetProvider OF_UNIFORM = new SheetProvider() {
        @Override
        GlyphSet glyphs() {
            return ModernFonts.glyphsOf(true);
        }
    };
    ^///?}

    private SheetProvider() {}

    GlyphSet glyphs() {
        return Letterpress.glyphs();
    }

    public static List<GlyphProvider> inFront(List<GlyphProvider> fromGame, Object fontId) {
        List<GlyphProvider> providers = new ArrayList<>(fromGame.size() + 1);
        //? if >=1.20.5 {
        providers.add(INSTANCE);
        //?} else {
        /^providers.add(ModernFonts.isUniform(fontId) ? OF_UNIFORM : INSTANCE);
        ^///?}
        providers.addAll(fromGame);
        return providers;
    }

    public static int obfuscating(GlyphInfo hidden, Int2ObjectMap<IntList> gameCodePointsByAdvance) {
        GlyphSet set = Letterpress.glyphs();
        if (set == null) return PICK_OF_GAME;
        int advance = Mth.ceil(hidden.getAdvance(false));
        IntList ofGame = gameCodePointsByAdvance.get(advance);
        if (ofGame != null && !ofGame.isEmpty()) {
            int codePoint = ofGame.getInt(RANDOM.nextInt(ofGame.size()));
            // The game listed the code point by the advance of its own glyph, and the font set draws the glyph of the stack if there is one.
            Glyph ofStack = set.glyph(codePoint, GlyphSet.REGULAR);
            if (ofStack == null || GlyphWidths.wholeAdvance(ofStack) == advance) return codePoint;
        }
        return widestSampleWithin(set, advance);
    }

    private static int widestSampleWithin(GlyphSet set, int advance) {
        Int2ObjectMap<IntList> samples = GlyphWidths.samplesByWidth(set);
        int widest = -1;
        for (int width : samples.keySet()) {
            if (width <= advance) widest = Math.max(widest, width);
        }
        if (widest < 0) return PICK_OF_GAME;
        IntList sameWidth = samples.get(widest);
        return sameWidth.getInt(RANDOM.nextInt(sameWidth.size()));
    }

    @Override
    public GlyphInfo getGlyph(int codePoint) {
        GlyphSet set = glyphs();
        Glyph glyph = set == null ? null : set.glyph(codePoint, GlyphSet.REGULAR);
        return glyph == null ? null : new Letter(glyph);
    }

    // Only the selection of a font set asks, and this provider joins the font set after it.
    @Override
    public IntSet getSupportedGlyphs() {
        return IntSets.EMPTY_SET;
    }

    private static final class Letter implements GlyphInfo, SheetGlyphInfo {
        //? if <1.20.5 {
        /^private static final float BEARING_Y_OF_LINE_TOP = 3.0F;
        ^///?}
        private final Glyph glyph;

        Letter(Glyph glyph) {
            this.glyph = glyph;
        }

        @Override public float getAdvance() { return glyph.advance; }
        @Override public float getBoldOffset() { return glyph.boldOffset; }
        @Override public float getShadowOffset() { return glyph.shadowOffset; }

        @Override
        public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> stitcher) {
            return glyph.blank() ? EmptyGlyph.INSTANCE : stitcher.apply(this);
        }

        @Override public int getPixelWidth() { return glyph.width; }
        @Override public int getPixelHeight() { return glyph.height; }
        @Override public float getOversample() { return glyph.scale; }
        @Override public boolean isColored() { return true; }

        //? if >=1.20.5 {
        @Override public float getBearingLeft() { return glyph.left; }
        @Override public float getBearingTop() { return GlyphProvider.BASELINE - glyph.top; }
        // The game takes the top edge as BASELINE minus the top bearing, which is not exact in floats.
        @Override public float getTop() { return glyph.top; }
        //?} else {
        /^@Override public float getBearingX() { return glyph.left; }
        @Override public float getBearingY() { return glyph.top + BEARING_Y_OF_LINE_TOP; }
        ^///?}

        @Override
        //? if sheet_glyph_gpu {
        /^public void upload(int x, int y, GpuTexture texture) {
        ^///?} else {
        public void upload(int x, int y) {
        //?}
            int[] argb = glyph.pixels();
            NativeImage image = new NativeImage(NativeImage.Format.RGBA, glyph.width, glyph.height, false);
            for (int row = 0, i = 0; row < glyph.height; row++) {
                for (int column = 0; column < glyph.width; column++, i++) {
                    //? if >=1.21.2 {
                    image.setPixel(column, row, argb[i]);
                    //?} else {
                    /^image.setPixelRGBA(column, row, abgr(argb[i]));
                    ^///?}
                }
            }
            //? if >=1.21.6 {
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image, 0, 0, x, y, glyph.width, glyph.height, 0, 0);
            image.close();
            //?} elif >=1.21.5 {
            /^RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image, 0, x, y, glyph.width, glyph.height, 0, 0);
            image.close();
            ^///?} else {
            /^// The last argument closes the image after the upload, which the game puts off when the caller is not on the render thread.
            image.upload(0, x, y, true);
            ^///?}
            DevMode.hookRan("glyph");
        }

        //? if <1.21.2 {
        /^private static int abgr(int argb) {
            return (argb & 0xFF00FF00) | (argb & 0xFF) << 16 | (argb >> 16 & 0xFF);
        }
        ^///?}
    }
}
*///?}
