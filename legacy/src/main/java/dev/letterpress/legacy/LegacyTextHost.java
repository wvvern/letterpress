package dev.letterpress.legacy;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.core.text.LegacyText;
import dev.letterpress.legacy.mixin.FontRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

final class LegacyTextHost implements LegacyText.Host {
    private static final float BYTE = 255f;
    private static final int OPAQUE = 0xFF000000, SIDEBAR_COLOR = 0x20FFFFFF;

    final FontRenderer font;
    private final FontRendererAccessor fields;
    private final LegacyGlyphAtlas atlas;
    private final QuadBatch quads = Game.quads();
    private LegacyGlyphAtlas.Page batchedPage;
    private boolean coverageReady, statePushed, opaqueInk;
    private boolean stateDiffersFromVanilla;
    private int callColor, lastColor;

    LegacyTextHost(FontRenderer font, LegacyGlyphAtlas atlas) {
        this.font = font;
        this.fields = (FontRendererAccessor) font;
        this.atlas = atlas;
    }

    void draw(GlyphSet glyphs, String text, boolean shadow) {
        // FontRenderer keeps the green channel in its field "blue" and the blue channel in "green".
        int color = channel(fields.letterpress$alpha()) << 24 | channel(fields.letterpress$red()) << 16
                | channel(fields.letterpress$blue()) << 8 | channel(fields.letterpress$green());
        lastColor = callColor = color;
        float startX = fields.letterpress$posX();
        float penX;
        try {
            penX = LegacyText.draw(glyphs, this, text, startX, fields.letterpress$posY(), color, shadow);
        } finally {
            restoreVanillaState();
        }
        fields.letterpress$posX(endX(startX, penX));
    }

    static float endX(float startX, float penX) {
        return startX + LegacyText.roundUp(penX - startX);
    }

    private static int channel(float value) {
        return Math.round(value * BYTE) & 0xFF;
    }

    @Override
    public void glyph(Glyph glyph, float x, float y, int color) {
        LegacyGlyphAtlas.Slot slot = atlas.find(glyph);
        if (slot == null) {
            drawBatch();
            slot = atlas.add(glyph);
            stateDiffersFromVanilla = true;
        }
        if (slot.page != batchedPage) {
            drawBatch();
            prepareCoverage();
            quads.begin();
            batchedPage = slot.page;
        }
        float x0 = x + glyph.left, y0 = y + glyph.top;
        float x1 = x0 + glyph.width / glyph.scale, y1 = y0 + glyph.height / glyph.scale;
        int ink = blended(color);
        quads.vertex(x0, y1, slot.u0, slot.v1, ink);
        quads.vertex(x1, y1, slot.u1, slot.v1, ink);
        quads.vertex(x1, y0, slot.u1, slot.v0, ink);
        quads.vertex(x0, y0, slot.u0, slot.v0, ink);
        lastColor = color;
    }

    @Override
    public void bar(float x0, float y0, float x1, float y1, int color) {
        drawBatch();
        GlStateManager.disableTexture2D();
        int ink = blended(color);
        quads.begin();
        quads.vertex(x0, y1, 0f, 0f, ink);
        quads.vertex(x1, y1, 0f, 0f, ink);
        quads.vertex(x1, y0, 0f, 0f, ink);
        quads.vertex(x0, y0, 0f, 0f, ink);
        quads.draw();
        GlStateManager.enableTexture2D();
        stateDiffersFromVanilla = true;
        lastColor = color;
    }

    @Override
    public int formatColor(int index) {
        return fields.letterpress$colorCode()[index];
    }

    @Override
    public float gameAdvance(char c) {
        boolean before = LegacyFont.enterVanilla();
        try {
            return font.getCharWidth(c);
        } finally {
            LegacyFont.leaveVanilla(before);
        }
    }

    @Override
    public void gameChar(char c, float x, float y, int color, int style, boolean shadow) {
        drawBatch();
        restoreCoverage();
        setGlColor(color);
        fields.letterpress$posX(x);
        fields.letterpress$posY(y);
        fields.letterpress$randomStyle((style & LegacyText.OBFUSCATED) != 0);
        fields.letterpress$boldStyle((style & LegacyText.BOLD) != 0);
        fields.letterpress$italicStyle((style & LegacyText.ITALIC) != 0);
        fields.letterpress$underlineStyle(false);
        fields.letterpress$strikethroughStyle(false);
        boolean before = LegacyFont.enterVanilla();
        try {
            fields.letterpress$renderStringAtPos(String.valueOf(c), shadow);
        } finally {
            LegacyFont.leaveVanilla(before);
            // During a takeover FontRenderer never parses a format code, so its style fields are off between calls.
            fields.letterpress$randomStyle(false);
            fields.letterpress$boldStyle(false);
            fields.letterpress$italicStyle(false);
        }
        lastColor = color;
    }

    @Override
    public int random(int bound) {
        return font.fontRandom.nextInt(bound);
    }

    private void drawBatch() {
        if (batchedPage == null) return;
        int texture = batchedPage.texture;
        batchedPage = null;
        stateDiffersFromVanilla = true;
        GlStateManager.bindTexture(texture);
        quads.draw();
    }

    // Without blending a text alpha does nothing but soft glyph edges need it, so the ink turns opaque and blending goes on.
    private void prepareCoverage() {
        if (coverageReady) return;
        coverageReady = true;
        int alpha = callColor >>> 24;
        if (!callerBlends()) {
            // Plain GL calls between push and pop, so that GlStateManager's cache is right again after the pop.
            GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glEnable(GL11.GL_BLEND);
            // The alpha factors also blend alpha, for a HUD that a mod draws into a framebuffer of its own.
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            statePushed = opaqueInk = true;
        } else if (alpha != 0xFF && LegacyFont.alphaCut() > 0f) {
            // The alpha test of the game cuts a soft edge at the same coverage for every text alpha only when its limit
            // follows that alpha. Otherwise the dim name that shows through a wall (0x20FFFFFF) keeps one pixel in five.
            GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glAlphaFunc(GL11.GL_GREATER, LegacyFont.alphaCut() * alpha / BYTE);
            statePushed = true;
        }
    }

    // glIsEnabled stalls on the driver thread, so it is asked only for a color with alpha (not the sidebar's, on every line).
    private boolean callerBlends() {
        if (LegacyFont.gameBlends()) return true;
        boolean alphaMatters = callColor >>> 24 != 0xFF && callColor != SIDEBAR_COLOR;
        return alphaMatters && GL11.glIsEnabled(GL11.GL_BLEND);
    }

    private void restoreCoverage() {
        coverageReady = false;
        if (!statePushed) return;
        GL11.glPopAttrib();
        statePushed = opaqueInk = false;
    }

    private int blended(int color) {
        return opaqueInk ? color | OPAQUE : color;
    }

    private void restoreVanillaState() {
        drawBatch();
        restoreCoverage();
        if (!stateDiffersFromVanilla) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(fields.letterpress$fontTexture());
        setGlColor(lastColor);
        stateDiffersFromVanilla = false;
    }

    private static void setGlColor(int argb) {
        // A draw with a color per vertex leaves GL's current color undefined, whatever GlStateManager has cached.
        GlStateManager.resetColor();
        GlStateManager.color((argb >> 16 & 0xFF) / BYTE, (argb >> 8 & 0xFF) / BYTE, (argb & 0xFF) / BYTE, (argb >>> 24) / BYTE);
    }
}
