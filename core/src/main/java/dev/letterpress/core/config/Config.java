package dev.letterpress.core.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Config {
    public static final int MAX_LAYERS = 8;
    public static final String NO_KEY = "NONE";

    public final boolean enabled;
    // The top of the stack first.
    public final List<Layer> layers;
    public final boolean keepPackGlyphs;
    public final List<String> blocked;
    public final String settingsKey, toggleKey;

    public Config(boolean enabled, List<Layer> layers, boolean keepPackGlyphs, List<String> blocked, String settingsKey, String toggleKey) {
        this.enabled = enabled;
        this.layers = Collections.unmodifiableList(firstLayers(layers));
        this.keepPackGlyphs = keepPackGlyphs;
        this.blocked = Collections.unmodifiableList(distinctNames(blocked));
        this.settingsKey = settingsKey;
        this.toggleKey = toggleKey;
    }

    public static Config defaults() {
        return new Config(true, null, true, null, "F8", NO_KEY);
    }

    public Config withEnabled(boolean value) { return new Config(value, layers, keepPackGlyphs, blocked, settingsKey, toggleKey); }

    public Config withLayers(List<Layer> value) { return new Config(enabled, value, keepPackGlyphs, blocked, settingsKey, toggleKey); }

    public Config withKeepPackGlyphs(boolean value) { return new Config(enabled, layers, value, blocked, settingsKey, toggleKey); }

    public Config withBlocked(List<String> value) { return new Config(enabled, layers, keepPackGlyphs, value, settingsKey, toggleKey); }

    public Config withLayer(int index, Layer layer) {
        List<Layer> next = new ArrayList<Layer>(layers);
        next.set(index, layer);
        return withLayers(next);
    }

    public boolean isBlocked(String font) {
        for (String name : blocked) if (name.equalsIgnoreCase(font)) return true;
        return false;
    }

    private static List<Layer> firstLayers(List<Layer> layers) {
        if (layers == null) return new ArrayList<Layer>();
        return new ArrayList<Layer>(layers.subList(0, Math.min(MAX_LAYERS, layers.size())));
    }

    private static List<String> distinctNames(List<String> names) {
        List<String> distinct = new ArrayList<String>();
        if (names == null) return distinct;
        for (String name : names) {
            String trimmed = name.trim();
            if (!trimmed.isEmpty() && !distinct.contains(trimmed)) distinct.add(trimmed);
        }
        return distinct;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Config)) return false;
        Config other = (Config) o;
        return enabled == other.enabled && keepPackGlyphs == other.keepPackGlyphs && layers.equals(other.layers)
                && blocked.equals(other.blocked) && settingsKey.equals(other.settingsKey) && toggleKey.equals(other.toggleKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, layers, keepPackGlyphs, blocked, settingsKey, toggleKey);
    }
}
