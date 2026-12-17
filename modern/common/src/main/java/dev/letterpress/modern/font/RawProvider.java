package dev.letterpress.modern.font;

//? if raw_glyph {
/*import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.RawGlyph;
import com.mojang.blaze3d.platform.NativeImage;
import dev.letterpress.core.DevMode;
import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.modern.ModernFonts;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;

import java.util.List;

public final class RawProvider implements GlyphProvider {
    private static final RawProvider OF_DEFAULT = new RawProvider(false), OF_UNIFORM = new RawProvider(true);
    // BakedGlyph.render puts the top edge of a picture at line y + getBearingY() - 3.
    private static final float BEARING_Y_AT_LINE_TOP = 3;

    private final boolean uniform;

    private RawProvider(boolean uniform) {
        this.uniform = uniform;
    }

    private static RawProvider of(Object fontId) {
        return ModernFonts.isUniform(fontId) ? OF_UNIFORM : OF_DEFAULT;
    }

    public static void putFirst(List<GlyphProvider> selected, Object fontId) {
        selected.add(0, of(fontId));
    }

    public static GlyphInfo space(Object fontId) {
        return of(fontId).getGlyph(' ');
    }

    public static boolean gave(GlyphInfo glyph) {
        return glyph instanceof Letter;
    }

    public static boolean isBlank(RawGlyph glyph) {
        return glyph instanceof Letter && ((Letter) glyph).glyph.blank();
    }

    @Override
    public RawGlyph getGlyph(int codePoint) {
        GlyphSet set = ModernFonts.glyphsOf(uniform);
        if (set == null) return null;
        Glyph glyph = set.glyph(codePoint, GlyphSet.REGULAR);
        return glyph == null ? null : new Letter(glyph);
    }

    // Only the selection of a font set asks, and this provider joins the font set after it.
    @Override
    public IntSet getSupportedGlyphs() {
        return IntSets.EMPTY_SET;
    }

    private static final class Letter implements RawGlyph {
        private final Glyph glyph;

        Letter(Glyph glyph) {
            this.glyph = glyph;
        }

        @Override public float getAdvance() { return glyph.advance; }
        @Override public float getBoldOffset() { return glyph.boldOffset; }
        @Override public float getShadowOffset() { return glyph.shadowOffset; }

        @Override public int getPixelWidth() { return glyph.width; }
        @Override public int getPixelHeight() { return glyph.height; }
        @Override public float getOversample() { return glyph.scale; }
        @Override public boolean isColored() { return true; }

        @Override public float getBearingX() { return glyph.left; }
        @Override public float getBearingY() { return glyph.top + BEARING_Y_AT_LINE_TOP; }

        @Override
        public void upload(int x, int y) {
            int[] argb = glyph.pixels();
            NativeImage image = new NativeImage(NativeImage.Format.RGBA, glyph.width, glyph.height, false);
            for (int row = 0, i = 0; row < glyph.height; row++) {
                for (int column = 0; column < glyph.width; column++) image.setPixelRGBA(column, row, abgr(argb[i++]));
            }
            // The last argument closes the image after the upload, which the game puts off when the caller is not on the render thread.
            image.upload(0, x, y, 0, 0, glyph.width, glyph.height, false, true);
            DevMode.hookRan("glyph");
        }

        private static int abgr(int argb) {
            return argb & 0xFF00FF00 | argb >> 16 & 0xFF | (argb & 0xFF) << 16;
        }
    }
}
*///?}
