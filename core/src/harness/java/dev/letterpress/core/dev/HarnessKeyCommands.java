package dev.letterpress.core.dev;

import dev.letterpress.core.Keys;

import java.util.HashSet;
import java.util.Set;

final class HarnessKeyCommands {
    private static final Keys.Key LEFT_CONTROL = Keys.byName("LEFT_CONTROL"), RIGHT_CONTROL = Keys.byName("RIGHT_CONTROL");

    private final HarnessHost host;
    private final Set<Keys.Key> held = new HashSet<>();

    HarnessKeyCommands(HarnessHost host) {
        this.host = host;
    }

    void tap(String keyName) {
        press(keyName);
        release(keyName);
    }

    void press(String keyName) {
        Keys.Key key = keyNamed(keyName);
        held.add(key);
        send(key, true);
    }

    void release(String keyName) {
        Keys.Key key = keyNamed(keyName);
        held.remove(key);
        send(key, false);
    }

    void type(String text) {
        int dropped = 0;
        for (char c : text.toCharArray()) {
            Keys.Key key = c < 128 && Character.isLetterOrDigit(c) ? Keys.byName(String.valueOf(c)) : null;
            if (key != null) host.key(key, true, controlHeld());
            if (!host.character(c)) dropped++;
            if (key != null) host.key(key, false, controlHeld());
        }
        if (dropped > 0) HarnessLog.fail("the window dropped " + dropped + " of " + text.length() + " typed characters");
    }

    private static Keys.Key keyNamed(String name) {
        Keys.Key key = Keys.byName(name);
        if (key == null) throw new IllegalArgumentException("unknown key: " + name);
        return key;
    }

    private void send(Keys.Key key, boolean down) {
        host.key(key, down, controlHeld());
    }

    private boolean controlHeld() {
        return held.contains(LEFT_CONTROL) || held.contains(RIGHT_CONTROL);
    }
}
