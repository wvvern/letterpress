package dev.letterpress.modern.font;

//? if <1.21.4 {
/*import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.modern.ModernFonts;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;

public final class ShadowPass {
    private static final BakedGlyph NOTHING = new EmptyGlyph();

    private ShadowPass() {}

    public static BakedGlyph pictureOf(BakedGlyph picture, Object fontId, int codePoint) {
        GlyphSet set = Letterpress.glyphs();
        Glyph glyph = set == null ? null : set.glyph(codePoint, GlyphSet.REGULAR);
        // The name of the font comes last, because it makes a string.
        boolean hasNoShadow = glyph != null && glyph.shadowOffset == 0f && ModernFonts.replaces(fontId);
        return hasNoShadow ? NOTHING : picture;
    }
}
*///?}
