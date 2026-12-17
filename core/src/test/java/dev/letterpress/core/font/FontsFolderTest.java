package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FontsFolderTest {
    @Test
    void eachSystemHasItsProgram() {
        assertEquals("explorer.exe", FontsFolder.program("Windows 11"));
        assertEquals("open", FontsFolder.program("Mac OS X"));
        assertEquals("xdg-open", FontsFolder.program("Linux"));
    }
}
