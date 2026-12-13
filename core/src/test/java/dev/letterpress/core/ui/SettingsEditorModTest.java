package dev.letterpress.core.ui;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Tuning;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsEditorModTest {
    // The JVM has one mod, and its font loader thread can write to the config folder at any time: the folder must outlive this test.
    private static Letterpress mod() {
        Letterpress made = Letterpress.get();
        if (made != null) return made;
        try {
            Path dir = Files.createTempDirectory("letterpress-ui-test");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> deleteTree(dir)));
            return Letterpress.init(new UiTestPlatform(dir.toFile()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void deleteTree(Path dir) {
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        } catch (IOException ignored) {
        }
    }

    @Test
    void theScreenOfTheGameReadsAndChangesTheConfigOfTheMod() {
        Letterpress mod = mod();
        Config before = mod.config();
        try {
            // A layer with no font has the same rows in every state of the font loader, which answers on its own thread.
            mod.apply(Config.defaults().withLayers(Collections.singletonList(new Layer(""))));
            EditorDriver d = EditorDriver.open(new SettingsEditor(mod), new RecordingCanvas(480, 270));
            assertNotNull(d.find("Choose a font"), "the screen shows the config of the mod: " + d.labels());
            assertNull(d.editor.textCursor());
            assertFalse(d.editor.isClosed());

            d.click("Enabled");
            assertFalse(mod.config().enabled, "a click changes the config of the mod at once");
            d.click("Enabled");
            assertTrue(mod.config().enabled);
            d.slide(Knob.SIZE.id(), 1f);
            assertEquals(Tuning.MAX_SIZE, mod.config().layers.get(0).tuning.size);

            mod.apply(Config.defaults());
            d.render();
            assertNotNull(d.find("No fonts yet"), "a config from outside shows in the next frame: " + d.labels());

            d.editor.mouseScrolled(-1);
            d.editor.charTyped('a');
            d.key(UiKey.ESCAPE);
            assertTrue(d.editor.isClosed());
        } finally {
            mod.apply(before);
        }
    }
}
