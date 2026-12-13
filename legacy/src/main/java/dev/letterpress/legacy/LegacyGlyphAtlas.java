package dev.letterpress.legacy;

import dev.letterpress.core.font.Glyph;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class LegacyGlyphAtlas {
    static final int PAGE_SIZE = 512;
    private static final int GAP = 1;
    private static final int MAX_PICTURE_SIZE = PAGE_SIZE - 2 * GAP;
    private static final int SHELF_HEIGHT_STEP = 4;
    private static final int MAX_PAGES = 64;
    private static final int ARGB_INT_FORMAT = GL12.GL_BGRA, ARGB_INT_TYPE = GL12.GL_UNSIGNED_INT_8_8_8_8_REV;

    static final class Slot {
        final Page page;
        final float u0, v0, u1, v1;

        Slot(Page page, int x, int y, int width, int height) {
            this.page = page;
            this.u0 = x / (float) PAGE_SIZE;
            this.v0 = y / (float) PAGE_SIZE;
            this.u1 = (x + width) / (float) PAGE_SIZE;
            this.v1 = (y + height) / (float) PAGE_SIZE;
        }
    }

    private static final class Shelf {
        final int y, height;
        int nextX = GAP;

        Shelf(int y, int height) {
            this.y = y;
            this.height = height;
        }

        boolean hasRoom(int width) {
            return nextX + width + GAP <= PAGE_SIZE;
        }
    }

    static final class Page {
        final int texture;
        private final List<Shelf> shelves = new ArrayList<Shelf>();
        private int nextShelfY = GAP;

        Page(int texture) {
            this.texture = texture;
        }

        int[] place(int width, int height) {
            int shelfHeight = Math.min((height + SHELF_HEIGHT_STEP - 1) / SHELF_HEIGHT_STEP * SHELF_HEIGHT_STEP, MAX_PICTURE_SIZE);
            Shelf shelf = shelf(shelfHeight, shelfHeight, width);
            if (shelf == null) shelf = newShelf(shelfHeight);
            if (shelf == null) shelf = shelf(height, PAGE_SIZE, width);
            if (shelf == null) return null;
            int[] xy = {shelf.nextX, shelf.y};
            shelf.nextX += width + GAP;
            return xy;
        }

        private Shelf shelf(int minHeight, int maxHeight, int width) {
            for (Shelf shelf : shelves) {
                if (shelf.height >= minHeight && shelf.height <= maxHeight && shelf.hasRoom(width)) return shelf;
            }
            return null;
        }

        private Shelf newShelf(int height) {
            if (nextShelfY + height + GAP > PAGE_SIZE) return null;
            Shelf shelf = new Shelf(nextShelfY, height);
            shelves.add(shelf);
            nextShelfY += height + GAP;
            return shelf;
        }
    }

    private final Map<Glyph, Slot> slots = new IdentityHashMap<Glyph, Slot>();
    private final List<Page> pages = new ArrayList<Page>();
    private IntBuffer uploadBuffer;

    Slot find(Glyph glyph) {
        return slots.get(glyph);
    }

    // A full atlas deletes every page, so quads of slots found earlier must be drawn before.
    Slot add(Glyph glyph) {
        Slot slot = upload(glyph);
        slots.put(glyph, slot);
        return slot;
    }

    void clear() {
        for (Page page : pages) GlStateManager.deleteTexture(page.texture);
        pages.clear();
        slots.clear();
    }

    private Slot upload(Glyph glyph) {
        int width = glyph.width, height = glyph.height;
        int[] pixels = glyph.pixels();
        Page page = null;
        int[] xy = null;
        for (int i = 0; i < pages.size() && xy == null; i++) {
            page = pages.get(i);
            xy = page.place(width, height);
        }
        if (xy == null) {
            if (pages.size() >= MAX_PAGES) clear();
            page = newTransparentPage();
            xy = page.place(width, height);
        }
        GlStateManager.bindTexture(page.texture);
        uploadBuffer.clear();
        uploadBuffer.put(pixels).flip();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, xy[0], xy[1], width, height, ARGB_INT_FORMAT, ARGB_INT_TYPE, uploadBuffer);
        return new Slot(page, xy[0], xy[1], width, height);
    }

    private Page newTransparentPage() {
        if (uploadBuffer == null) uploadBuffer = BufferUtils.createIntBuffer(PAGE_SIZE * PAGE_SIZE);
        Page page = new Page(GlStateManager.generateTexture());
        pages.add(page);
        GlStateManager.bindTexture(page.texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        // glTexImage2D without pixels leaves the content undefined, and the gaps between the pictures must be transparent.
        uploadBuffer.clear();
        for (int i = 0; i < PAGE_SIZE * PAGE_SIZE; i++) uploadBuffer.put(i, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, PAGE_SIZE, PAGE_SIZE, 0, ARGB_INT_FORMAT, ARGB_INT_TYPE, uploadBuffer);
        return page;
    }
}
