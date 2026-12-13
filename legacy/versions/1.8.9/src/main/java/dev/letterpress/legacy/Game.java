package dev.letterpress.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

import java.io.File;

public final class Game {
    private Game() {}

    public static FontRenderer font() {
        return Minecraft.getMinecraft().fontRendererObj;
    }

    public static File gameDir() {
        return Minecraft.getMinecraft().mcDataDir;
    }

    public static boolean inWorld() {
        return Minecraft.getMinecraft().theWorld != null;
    }

    public static void showMessage(String message) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.ingameGUI != null) mc.ingameGUI.setRecordPlaying(message, false);
    }

    static QuadBatch quads() {
        return new QuadBatch() {
            @Override
            void begin() {
                tessellator.getWorldRenderer().begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            }

            @Override
            void addQuad(int[] ints) {
                tessellator.getWorldRenderer().addVertexData(ints);
            }
        };
    }
}
