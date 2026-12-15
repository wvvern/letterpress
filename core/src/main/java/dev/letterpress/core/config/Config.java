package dev.letterpress.core.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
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
    // The key of the menu that the player chose in a file of 0.1.0, until the game has it, or null.
    public final String oldMenuKey;
    public final String toggleKey;
    // What the file holds that this version does not understand. It goes back into the file until the player changes that setting.
    // In place of a list that is understood in part, it has the OtherItems.
    final Map<String, Object> kept;

    public Config(boolean enabled, List<Layer> layers, boolean keepPackGlyphs, List<String> blocked, String toggleKey) {
        this(enabled, layers, keepPackGlyphs, blocked, null, toggleKey, Collections.<String, Object>emptyMap());
    }

    Config(boolean enabled, List<Layer> layers, boolean keepPackGlyphs, List<String> blocked, String oldMenuKey, String toggleKey,
           Map<String, Object> kept) {
        this.enabled = enabled;
        this.layers = Collections.unmodifiableList(firstLayers(layers));
        this.keepPackGlyphs = keepPackGlyphs;
        this.blocked = Collections.unmodifiableList(distinctNames(blocked));
        this.oldMenuKey = oldMenuKey;
        this.toggleKey = toggleKey;
        this.kept = kept;
    }

    public static Config defaults() {
        return new Config(true, null, true, null, NO_KEY);
    }

    // Above ConfigCodec.FORMAT in a file of a newer version.
    public int format() {
        Object format = kept.get(ConfigCodec.FORMAT_KEY);
        return format instanceof Number ? (int) ((Number) format).doubleValue() : ConfigCodec.FORMAT;
    }

    public Config withEnabled(boolean value) {
        return new Config(value, layers, keepPackGlyphs, blocked, oldMenuKey, toggleKey, ConfigCodec.without(kept, "enabled"));
    }

    public Config withLayers(List<Layer> value) {
        return new Config(enabled, value, keepPackGlyphs, blocked, oldMenuKey, toggleKey, keptWithNew("layers"));
    }

    public Config withKeepPackGlyphs(boolean value) {
        return new Config(enabled, layers, value, blocked, oldMenuKey, toggleKey, ConfigCodec.without(kept, "keepPackGlyphs"));
    }

    public Config withBlocked(List<String> value) {
        return new Config(enabled, layers, keepPackGlyphs, value, oldMenuKey, toggleKey, keptWithNew("blocked"));
    }

    public Config withoutOldMenuKey() {
        return new Config(enabled, layers, keepPackGlyphs, blocked, null, toggleKey, keptWithKey(ConfigCodec.OLD_MENU_KEY, null));
    }

    public Config withToggleKey(String value) {
        return new Config(enabled, layers, keepPackGlyphs, blocked, oldMenuKey, value, keptWithKey("toggle", value));
    }

    private Map<String, Object> keptWithKey(String action, String value) {
        // A "keys" that is no object goes, or it would stand in the file in place of the key that the player chose.
        if (!(kept.get("keys") instanceof Map)) return ConfigCodec.without(kept, "keys");
        Map<String, Object> keys = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> key : ((Map<?, ?>) kept.get("keys")).entrySet()) keys.put((String) key.getKey(), key.getValue());
        if (value == null) keys.remove(action);
        else keys.put(action, value);
        Map<String, Object> others = new LinkedHashMap<String, Object>(kept);
        others.put("keys", keys);
        return others;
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

    public boolean isFull() { return layers.size() >= MAX_LAYERS; }

    /** The same config when the list is full. */
    public Config withLayerAdded(int index, Layer layer) {
        if (isFull()) return this;
        List<Layer> next = new ArrayList<Layer>(layers);
        next.add(index, layer);
        return withLayers(next);
    }

    public Config withLayerMoved(int from, int to) {
        List<Layer> next = new ArrayList<Layer>(layers);
        next.add(to, next.remove(from));
        return withLayers(next);
    }

    public Config withoutLayer(int index) {
        List<Layer> next = new ArrayList<Layer>(layers);
        next.remove(index);
        return withLayers(next);
    }

    /** The place of the layer with this id, or -1. */
    public int indexOf(int layerId) {
        for (int i = 0; i < layers.size(); i++) if (layers.get(i).id == layerId) return i;
        return -1;
    }

    /** For a config that was read again: a layer gets the id of the one before that is equal, or else of the next one with its font. */
    public Config withIdsOf(Config before) {
        List<Layer> free = new ArrayList<Layer>(before.layers), next = new ArrayList<Layer>(layers);
        for (int i = 0; i < next.size(); i++) {
            int same = free.indexOf(next.get(i));
            if (same >= 0) next.set(i, free.remove(same));
        }
        for (int i = 0; i < next.size(); i++) {
            if (before.indexOf(next.get(i).id) >= 0) continue;
            for (Layer layer : free) {
                if (!layer.font.equals(next.get(i).font)) continue;
                next.set(i, next.get(i).withId(layer.id));
                free.remove(layer);
                break;
            }
        }
        return new Config(enabled, next, keepPackGlyphs, blocked, oldMenuKey, toggleKey, kept);
    }

    public Config withUnblocked(List<String> names) {
        List<String> stillBlocked = new ArrayList<String>(blocked);
        for (String name : names) stillBlocked.removeIf(name::equalsIgnoreCase);
        return withBlocked(stillBlocked);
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
                && blocked.equals(other.blocked) && Objects.equals(oldMenuKey, other.oldMenuKey) && toggleKey.equals(other.toggleKey)
                && kept.equals(other.kept);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, layers, keepPackGlyphs, blocked, oldMenuKey, toggleKey, kept);
    }
}
