package dev.letterpress.core;

import dev.letterpress.core.config.Config;

import java.util.function.Predicate;

final class ToggleKey {
    private boolean wasDown;

    /** isDown: of an id such as "key.keyboard.f6" or "key.mouse.4". */
    boolean pressed(Config config, Predicate<String> isDown) {
        String key = Keys.idOf(config.toggleKey);
        boolean down = key != null && isDown.test(key);
        boolean pressed = down && !wasDown;
        wasDown = down;
        return pressed;
    }
}
