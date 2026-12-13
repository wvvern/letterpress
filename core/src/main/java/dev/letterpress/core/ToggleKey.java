package dev.letterpress.core;

import dev.letterpress.core.config.Config;

import java.util.function.Predicate;

final class ToggleKey {
    private boolean wasDown;

    boolean pressed(Config config, Predicate<Keys.Key> isDown) {
        Keys.Key key = Keys.byName(config.toggleKey);
        boolean down = key != null && isDown.test(key);
        boolean pressed = down && !wasDown;
        wasDown = down;
        return pressed;
    }
}
