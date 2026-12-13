package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FontNamesTest {
    @TempDir File dir;

    private File file(String name, byte[] content) throws IOException {
        File file = new File(dir, name);
        Files.createDirectories(file.getParentFile().toPath());
        Files.write(file.toPath(), content);
        return file;
    }

    private static TestFont light() { return new TestFont("Sans Lt", "Italic").typographic("Sans", "Light Italic").weight(300).width(3); }

    @Test
    void readsTheNamesTheWeightAndTheWidth() throws IOException {
        FontNames names = FontNames.read(file("light.ttf", light().bytes())).get(0);
        assertEquals("Sans", names.family);
        assertEquals("Light Italic", names.style);
        assertEquals("Sans Lt", names.oldFamily);
        assertEquals(300, names.weight);
        assertEquals(3, names.width);
        assertTrue(names.italic);
        assertTrue(names.isOf("SANS LT italic", null));
        assertTrue(names.isOf("another", "Sans-Lt-Italic"));
        assertFalse(names.isOf("another", null));
        FontNames old = FontNames.read(file("old.ttf", new TestFont("Sans", "Regular").bytes())).get(0);
        assertNull(old.family);
        assertNull(old.style);
        assertFalse(old.italic);
    }

    @Test
    void knowsAVariableFontThatStartsThin() throws IOException {
        assertTrue(FontNames.read(file("a.ttf", new TestFont("Sans", "Regular").weights(100, 100, 900).bytes())).get(0).startsThin);
        assertFalse(FontNames.read(file("b.ttf", new TestFont("Sans", "Regular").weights(100, 400, 900).bytes())).get(0).startsThin);
        assertFalse(FontNames.read(file("c.ttf", new TestFont("Sans", "Regular").weights(100, 100, 300).bytes())).get(0).startsThin);
        assertFalse(FontNames.read(file("d.ttf", light().bytes())).get(0).startsThin, "a light font of its own");
    }

    @Test
    void readsEachFontOfACollection() throws IOException {
        List<FontNames> names = FontNames.read(file("two.ttc", Sfnt.collection(light().sfnt(), new TestFont("Serif", "Bold").sfnt())));
        assertEquals(2, names.size());
        assertEquals("Sans", names.get(0).family);
        assertEquals("Serif", names.get(1).oldFamily);
        assertEquals(700, names.get(1).weight);
    }

    @Test
    void aDamagedFileNeverFails() throws IOException {
        assertTrue(FontNames.read(new File(dir, "missing.ttf")).isEmpty());
        assertTrue(FontNames.read(file("empty.ttf", new byte[0])).isEmpty());
        byte[] sound = light().bytes();
        for (int length = 0; length < sound.length; length += 97) FontNames.read(file("cut.ttf", Arrays.copyOf(sound, length)));
        Random random = new Random(7);
        for (int i = 0; i < 300; i++) {
            byte[] broken = sound.clone();
            for (int j = 0; j < 8; j++) broken[random.nextInt(Math.min(broken.length, 2000))] = (byte) random.nextInt();
            FontNames.read(file("broken.ttf", broken));
        }
    }

    @Test
    void theFilesOfTheSystemAreFoundByFaceAndThoseOfThePlayerWin() throws IOException {
        file("system/deep/light.ttf", light().bytes());
        file("system/light.txt", new TestFont("Text", "Regular").bytes());
        file("player/light.OTF", light().bytes());
        SystemFontFiles files = new SystemFontFiles();
        files.add(new File(dir, "player"), true);
        files.add(new File(dir, "system"), false);
        files.add(new File(dir, "nowhere"), false);
        assertTrue(files.find("Sans Lt Italic", null).own);
        assertEquals("Sans", files.find("no such face", "Sans-Lt-Italic").names.family);
        assertNull(files.find("Text", null));
    }
}
