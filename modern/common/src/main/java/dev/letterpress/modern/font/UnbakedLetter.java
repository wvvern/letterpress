package dev.letterpress.modern.font;

//? if unbaked_glyph {
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.UnbakedGlyph;
import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.network.chat.Style;

final class UnbakedLetter implements UnbakedGlyph, GlyphInfo {
    final GlyphSet set;
    final int codePoint;
    private final Glyph regular;

    private UnbakedLetter(GlyphSet set, int codePoint, Glyph regular) {
        this.set = set;
        this.codePoint = codePoint;
        this.regular = regular;
    }

    static UnbakedLetter of(GlyphSet set, int codePoint) {
        Glyph regular = set.glyph(codePoint, GlyphSet.REGULAR);
        return regular == null ? null : new UnbakedLetter(set, codePoint, regular);
    }

    @Override public GlyphInfo info() { return this; }

    @Override
    public BakedGlyph bake(UnbakedGlyph.Stitcher stitcher) {
        //? if >=26.3 {
        return new DebugScaledGlyph(this, stitcher);
        //?} else {
        /*return faces(stitcher);
        *///?}
    }

    BakedGlyph faces(UnbakedGlyph.Stitcher stitcher) { return new Faces(stitcher); }

    @Override public float getAdvance() { return regular.advance; }

    @Override
    public float getAdvance(boolean bold) {
        Glyph boldFace = bold ? set.glyph(codePoint, GlyphSet.BOLD) : null;
        return boldFace == null ? GlyphInfo.super.getAdvance(bold) : boldFace.advance;
    }

    @Override public float getBoldOffset() { return regular.boldOffset; }

    @Override public float getShadowOffset() { return regular.shadowOffset; }

    private final class Faces implements BakedGlyph {
        private final UnbakedGlyph.Stitcher stitcher;
        private final BakedGlyph[] baked = new BakedGlyph[GlyphSet.STYLES];

        Faces(UnbakedGlyph.Stitcher stitcher) {
            this.stitcher = stitcher;
        }

        @Override public GlyphInfo info() { return UnbakedLetter.this; }

        @Override
        //? if >=1.21.11 {
        public TextRenderable.Styled createGlyph(float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset) {
        //?} else {
        /*public TextRenderable createGlyph(float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset) {
        *///?}
            int face = (style.isBold() ? GlyphSet.BOLD : 0) | (style.isItalic() ? GlyphSet.ITALIC : 0);
            Glyph styled = face == GlyphSet.REGULAR ? null : set.glyph(codePoint, face);
            if (styled == null) {
                return baked(GlyphSet.REGULAR, regular).createGlyph(x, y, color, shadow(regular, shadowColor), style, boldOffset, shadowOffset);
            }
            Style unstyled = style.withBold(false).withItalic(false);
            float centered = x + centerInUprightSlot(getAdvance(style.isBold()), styled);
            return baked(face, styled).createGlyph(centered, y, color, shadow(styled, shadowColor), unstyled, 0f, styled.shadowOffset);
        }

        // With an offset of 0 the game would draw the shadow behind the letter itself, and it draws none without a color.
        private int shadow(Glyph glyph, int color) {
            return glyph.shadowOffset == 0f ? 0 : color;
        }

        // The game asks for the advance without the italic bit
        private float centerInUprightSlot(float laidOutAdvance, Glyph styled) {
            float fontPixels = (laidOutAdvance - styled.advance) / 2 * styled.scale;
            return Math.round(fontPixels) / styled.scale;
        }

        private BakedGlyph baked(int face, Glyph glyph) {
            if (baked[face] == null) baked[face] = glyph.blank() ? new EmptyGlyph(glyph.advance).bake(stitcher) : stitch(glyph);
            return baked[face];
        }

        private BakedGlyph stitch(Glyph glyph) {
            UnbakedPicture picture = new UnbakedPicture(glyph);
            return stitcher.stitch(picture, picture);
        }
    }
}
//?}
