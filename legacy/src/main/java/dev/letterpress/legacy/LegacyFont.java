package dev.letterpress.legacy;

import dev.letterpress.core.DevMode;
import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.core.text.LegacyText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import org.lwjgl.opengl.GL11;

public final class LegacyFont {
    public static final int RUN_VANILLA = Integer.MIN_VALUE;
    private static final String DRAW_HOOK = "legacy_draw", WIDTH_HOOK = "legacy_width";
    private static final ThreadLocal<boolean[]> RUNNING_VANILLA = ThreadLocal.withInitial(() -> new boolean[1]);
    private static final LegacyGlyphAtlas ATLAS = new LegacyGlyphAtlas();
    private static volatile LegacyTextHost host;
    private static boolean gameBlends;
    private static float alphaCut;

    private LegacyFont() {}

    public static boolean draw(FontRenderer font, String text, boolean shadow) {
        GlyphSet glyphs = glyphsFor(font);
        if (glyphs == null) return false;
        DevMode.hookRan(DRAW_HOOK);
        hostOf(font).draw(glyphs, text, shadow);
        return true;
    }

    public static int stringWidth(FontRenderer font, String text) {
        GlyphSet glyphs = glyphsFor(font);
        if (glyphs == null) return RUN_VANILLA;
        DevMode.hookRan(WIDTH_HOOK);
        return LegacyText.stringWidth(glyphs, hostOf(font), text);
    }

    public static int charWidth(FontRenderer font, char c) {
        GlyphSet glyphs = glyphsFor(font);
        return glyphs == null ? RUN_VANILLA : LegacyText.charWidth(glyphs, hostOf(font), c);
    }

    public static String trim(FontRenderer font, String text, int width, boolean reverse) {
        GlyphSet glyphs = glyphsFor(font);
        if (glyphs == null) return null;
        DevMode.hookRan(WIDTH_HOOK);
        return LegacyText.trim(glyphs, hostOf(font), text, width, reverse);
    }

    public static int lineBreak(FontRenderer font, String text, int wrapWidth) {
        GlyphSet glyphs = glyphsFor(font);
        if (glyphs == null) return RUN_VANILLA;
        DevMode.hookRan(WIDTH_HOOK);
        return LegacyText.lineBreak(glyphs, hostOf(font), text, wrapWidth);
    }

    public static void gameBlends(boolean on) {
        gameBlends = on;
    }

    static boolean gameBlends() {
        return gameBlends;
    }

    public static void gameAlphaTest(int func, float ref) {
        alphaCut = func == GL11.GL_GREATER ? ref : 0f;
    }

    static float alphaCut() {
        return alphaCut;
    }

    static void dropGlyphTextures() {
        ATLAS.clear();
    }

    static boolean enterVanilla() {
        boolean[] running = RUNNING_VANILLA.get();
        boolean before = running[0];
        running[0] = true;
        return before;
    }

    static void leaveVanilla(boolean before) {
        RUNNING_VANILLA.get()[0] = before;
    }

    private static GlyphSet glyphsFor(FontRenderer font) {
        GlyphSet glyphs = Letterpress.glyphs();
        if (glyphs == null || font.getClass() != FontRenderer.class || font != Game.font() || RUNNING_VANILLA.get()[0]) return null;
        // Set for one text, as the settings menu does it for letters that are not Latin, and not by the language or the options of the player.
        boolean unicodeForThisText = font.getUnicodeFlag() && !Minecraft.getMinecraft().isUnicode();
        return unicodeForThisText ? null : glyphs;
    }

    private static LegacyTextHost hostOf(FontRenderer font) {
        LegacyTextHost current = host;
        if (current == null || current.font != font) host = current = new LegacyTextHost(font, ATLAS);
        return current;
    }
}
