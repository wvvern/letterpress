package dev.letterpress.core.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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
    // What the file holds that this version does not understand. It goes back into the file until the player changes that setting.
    // In place of a list that is understood in part, it has the OtherItems.
    final Map<String, Object> kept;

    public Config(boolean enabled, List<Layer> layers, boolean keepPackGlyphs, List<String> blocked, String settingsKey, String toggleKey) {
        this(enabled, layers, keepPackGlyphs, blocked, settingsKey, toggleKey, Collections.<String, Object>emptyMap());
    }

    Config(boolean enabled, List<Layer> layers, boolean keepPackGlyphs, List<String> blocked, String settingsKey, String toggleKey,
           Map<String, Object> kept) {
        this.enabled = enabled;
        this.layers = Collections.unmodifiableList(firstLayers(layers));
        this.keepPackGlyphs = keepPackGlyphs;
        this.blocked = Collections.unmodifiableList(distinctNames(blocked));
        this.settingsKey = settingsKey;
        this.toggleKey = toggleKey;
        this.kept = kept;
    }

    public static Config defaults() {
        return new Config(true, null, true, null, "F8", NO_KEY);
    }

    // Above ConfigCodec.FORMAT in a file of a newer version.
    public int format() {
        Object format = kept.get(ConfigCodec.FORMAT_KEY);
        return format instanceof Number ? (int) ((Number) format).doubleValue() : ConfigCodec.FORMAT;
    }

    public Config withEnabled(boolean value) {
        return new Config(value, layers, keepPackGlyphs, blocked, settingsKey, toggleKey, ConfigCodec.without(kept, "enabled"));
    }

    public Config withLayers(List<Layer> value) {
        return new Config(enabled, value, keepPackGlyphs, blocked, settingsKey, toggleKey, keptWithNew("layers"));
    }

    public Config withKeepPackGlyphs(boolean value) {
        return new Config(enabled, layers, value, blocked, settingsKey, toggleKey, ConfigCodec.without(kept, "keepPackGlyphs"));
    }

    public Config withBlocked(List<String> value) {
        return new Config(enabled, layers, keepPackGlyphs, value, settingsKey, toggleKey, keptWithNew("blocked"));
    }

    private Map<String, Object> keptWithNew(String list) {
        boolean onlyOtherItems = kept.get(list) instanceof ConfigCodec.OtherItems;
        return onlyOtherItems ? kept : ConfigCodec.without(kept, list);
    }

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
                && blocked.equals(other.blocked) && settingsKey.equals(other.settingsKey) && toggleKey.equals(other.toggleKey)
                && kept.equals(other.kept);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, layers, keepPackGlyphs, blocked, settingsKey, toggleKey, kept);
    }
}
