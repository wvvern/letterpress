package dev.letterpress.core;

import dev.letterpress.core.config.Config;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class KeysTest {
    @Test
    void aNameGivesTheKeyOfTheGameAndOfLwjgl2() {
        assertEquals("key.keyboard.f8", Keys.byName("F8").minecraftName);
        assertEquals(0x42, Keys.byName("F8").lwjgl2);
        assertEquals("key.keyboard.keypad.5", Keys.byName("KP_5").minecraftName);
        assertEquals("key.keyboard.right.alt", Keys.byName("RIGHT_ALT").minecraftName);
        assertEquals("key.keyboard.q", Keys.byName("Q").minecraftName);
        assertEquals(0x10, Keys.byName("Q").lwjgl2);
        assertEquals(0x0B, Keys.byName("0").lwjgl2);
    }

    @Test
    void aNameReadsInAnyCaseAndWithSpacesAround() {
        assertNotNull(Keys.byName("PAGE_UP"));
        assertSame(Keys.byName("PAGE_UP"), Keys.byName(" page_up "));
    }

    @Test
    void noKeyAndAnUnknownNameGiveNoKey() {
        assertNull(Keys.byName(Config.NO_KEY));
        assertNull(Keys.byName("F20"));
        assertNull(Keys.byName(""));
    }

    @Test
    void everyKeyHasItsNameInTheFile() {
        assertEquals("F8", Keys.nameOf("key.keyboard.f8"));
        assertEquals("KP_ENTER", Keys.nameOf("key.keyboard.keypad.enter"));
        assertEquals("F19", Keys.nameOf("key.keyboard.f19"));
        assertEquals(0x71, Keys.byName("F19").lwjgl2);
        assertEquals("LEFT_WIN", Keys.nameOf("key.keyboard.left.win"));
        assertEquals("PRINT_SCREEN", Keys.nameOf("key.keyboard.print.screen"));
        assertEquals("KP_EQUAL", Keys.nameOf("key.keyboard.keypad.equal"));
        assertEquals("MENU", Keys.nameOf("key.keyboard.menu"));
        assertNull(Keys.nameOf("key.mouse.4"));
    }
}
