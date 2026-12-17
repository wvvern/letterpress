package dev.letterpress.core.dev;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HookRunsTest {
    @Test
    void theLineHasEachCounterByName() {
        HookRuns runs = new HookRuns();
        for (int i = 0; i < 12; i++) runs.count("provider");
        runs.count("glyph");
        assertEquals("hooks: glyph=1 provider=12", runs.line());
    }
}
