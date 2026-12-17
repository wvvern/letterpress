package dev.letterpress.modern.font;

//? if >=26.3 {
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.UnbakedGlyph;
import dev.letterpress.core.font.GlyphSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;

// The debug screen can be drawn smaller than the rest of the GUI, and a glyph picture that is drawn smaller loses strokes. The game
// measures and lays out the text of that screen between enter and leave.
public final class DebugScaledGlyph implements BakedGlyph {
    private static final int NOT_ENTERED = 0;
    private static int debugScale = NOT_ENTERED;

    private final UnbakedLetter letter;
    private final UnbakedGlyph.Stitcher stitcher;
    private final BakedGlyph guiGlyph;
    private GlyphSet debugSet;
    private BakedGlyph debugGlyph;

    DebugScaledGlyph(UnbakedLetter letter, UnbakedGlyph.Stitcher stitcher) {
        this.letter = letter;
        this.stitcher = stitcher;
        this.guiGlyph = letter.faces(stitcher);
    }

    public static void enter(float shareOfGuiScale) {
        debugScale = Math.round(shareOfGuiScale * Minecraft.getInstance().getWindow().getGuiScale());
    }

    public static void leave() {
        debugScale = NOT_ENTERED;
    }

    @Override public GlyphInfo info() { return current().info(); }

    @Override
    public TextRenderable.Styled createGlyph(float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset) {
        return current().createGlyph(x, y, color, shadowColor, style, boldOffset, shadowOffset);
    }

    private BakedGlyph current() {
        if (debugScale == NOT_ENTERED) return guiGlyph;
        GlyphSet set = letter.set.at(debugScale);
        if (set != debugSet) {
            UnbakedLetter debugLetter = UnbakedLetter.of(set, letter.codePoint);
            debugGlyph = debugLetter == null ? guiGlyph : debugLetter.faces(stitcher);
            debugSet = set;
        }
        return debugGlyph;
    }
}
//?}
