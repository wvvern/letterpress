package dev.letterpress.core.dev;

import dev.letterpress.core.config.Config;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HarnessFontCommandsTest {
    private static final Config ONE = StackEdit.withFont(Config.defaults(), "Inter");

    private static Catalog catalog(String... families) {
        List<FontEntry> entries = new ArrayList<>();
        for (String family : families) entries.add(new FontEntry(family, family, null, false, false));
        return new Catalog(entries);
    }

    private static LayerStatus status(LayerStatus.State state) {
        return new LayerStatus(state, null, null);
    }

    @Test
    void autoTakesTheFirstKnownFamilyThenTheFirstOfTheCatalog() {
        assertEquals("DejaVu Sans", HarnessFontCommands.autoFamily(catalog("Zilla", "Arial", "DejaVu Sans")));
        assertEquals("Comic Neue", HarnessFontCommands.autoFamily(catalog("Zilla", "Comic Neue")));
        assertNull(HarnessFontCommands.autoFamily(Catalog.EMPTY));
    }

    @Test
    void fontsAreSettledWhenTheGameDrawsWhatTheConfigGives() {
        List<LayerStatus> none = Collections.emptyList();
        List<LayerStatus> ok = Collections.singletonList(status(LayerStatus.State.OK));
        List<LayerStatus> missing = Collections.singletonList(status(LayerStatus.State.NOT_FOUND));
        assertTrue(HarnessFontCommands.settled(ONE, ok, true));
        assertFalse(HarnessFontCommands.settled(ONE, ok, false), "the core did not take the stack yet");
        assertFalse(HarnessFontCommands.settled(ONE, Collections.singletonList(status(LayerStatus.State.LOADING)), true));
        assertFalse(HarnessFontCommands.settled(ONE, none, false), "the loader has no status of the layer yet");
        assertTrue(HarnessFontCommands.settled(ONE, missing, false), "no layer has a font");
        assertFalse(HarnessFontCommands.settled(ONE, missing, true), "the glyphs of the stack before still show");
        assertTrue(HarnessFontCommands.settled(Config.defaults(), none, false), "no layers");
        assertTrue(HarnessFontCommands.settled(ONE.withEnabled(false), ok, false), "the mod is off");
        assertFalse(HarnessFontCommands.settled(ONE.withEnabled(false), ok, true));
    }

    @Test
    void theFontsLinesNameEachLayer() {
        LayerStatus ok = new LayerStatus(LayerStatus.State.OK, new FontEntry("Inter Regular", "Inter", null, false, false), null);
        LayerStatus blocked = new LayerStatus(LayerStatus.State.BLOCKED, null, "blocked after a crash");
        Config three = StackEdit.withLayer(StackEdit.withLayer(ONE, "Bad"), "Late");
        assertEquals(Arrays.asList(
                "fonts: catalog 2 faces in 2 families, scanning; 3 layers, mod on",
                "fonts: layer 1 \"Inter\": OK Inter Regular",
                "fonts: layer 2 \"Bad\": BLOCKED (blocked after a crash)",
                "fonts: layer 3 \"Late\": no status"),
                HarnessFontCommands.statusLines(three, catalog("Inter", "Bad"), true, Arrays.asList(ok, blocked)));
    }
}
