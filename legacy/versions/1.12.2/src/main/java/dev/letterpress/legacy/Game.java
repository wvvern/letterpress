package dev.letterpress.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

import java.io.File;

public final class Game {
    private Game() {}

    public static FontRenderer font() {
        return Minecraft.getMinecraft().fontRenderer;
    }

    public static File gameDir() {
        return Minecraft.getMinecraft().gameDir;
    }

    public static boolean inWorld() {
        return Minecraft.getMinecraft().world != null;
    }

    public static void showMessage(String message) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.ingameGUI != null) mc.ingameGUI.setOverlayMessage(message, false);
    }

    static QuadBatch quads() {
        return new QuadBatch() {
            @Override
            void begin() {
                tessellator.getBuffer().begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            }

            @Override
            void addQuad(int[] ints) {
                tessellator.getBuffer().addVertexData(ints);
            }
        };
    }
}
