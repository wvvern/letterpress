package dev.letterpress.core;

import dev.letterpress.core.config.Config;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToggleKeyTest {
    private static final Config CONFIG = new Config(true, null, true, null, "F7");

    private final ToggleKey toggleKey = new ToggleKey();
    private final Set<String> down = new HashSet<String>();

    private boolean poll(Config config) {
        return toggleKey.pressed(config, down::contains);
    }

    @Test
    void aKeyThatGoesDownIsOnePress() {
        assertFalse(poll(CONFIG));
        down.add("key.keyboard.f7");
        assertTrue(poll(CONFIG));
        assertFalse(poll(CONFIG), "a held key is not pressed again");
        down.clear();
        assertFalse(poll(CONFIG));
        down.add("key.keyboard.f7");
        assertTrue(poll(CONFIG));
    }

    @Test
    void withoutAKeyNothingIsPressed() {
        down.add("key.keyboard.f7");
        assertFalse(poll(new Config(true, null, true, null, Config.NO_KEY)));
        assertFalse(poll(new Config(true, null, true, null, "no such key")));
    }

    @Test
    void aKeyWithoutANameIsPressedByItsId() {
        down.add("key.keyboard.code.300");
        assertTrue(poll(new Config(true, null, true, null, "key.keyboard.code.300")));
        down.clear();
        assertFalse(poll(CONFIG));
        down.add("key.mouse.4");
        assertTrue(poll(new Config(true, null, true, null, "key.mouse.4")));
    }

    @Test
    void aKeyBoundWhileItIsDownIsAPress() {
        down.add("key.keyboard.k");
        assertFalse(poll(CONFIG));
        assertTrue(poll(new Config(true, null, true, null, "k")));
    }
}
