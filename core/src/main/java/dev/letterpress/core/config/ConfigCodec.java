package dev.letterpress.core.config;

import dev.letterpress.core.Keys;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ConfigCodec {
    // Left out of the file while it is 1. A change of the format that an older version would misread makes it higher.
    public static final int FORMAT = 1;
    static final String FORMAT_KEY = "format";
    // Version 0.1.0 had a key of its own for the menu. Now it is in the controls of the game.
    static final String OLD_MENU_KEY = "settings";
    private static final String OLD_MENU_DEFAULT = "F8";
    private static final List<String> ROOT_KEYS = Arrays.asList(FORMAT_KEY, "enabled", "layers", "keepPackGlyphs", "blocked", "keys");
    private static final List<String> KEY_KEYS = Arrays.asList(OLD_MENU_KEY, "toggle");
    private static final List<String> LAYER_KEYS = Arrays.asList("font", "size", "weight", "slant", "width", "spacing", "baseline", "shadow",
            "pixelate", "smoothing", "color", "warmth", "ranges");
    private static final String RANGE_HINT = "expected a code point range such as \"0000-024F\" or \"U+2000\"";
    private static final Pattern CODE_POINT = Pattern.compile("(?:[Uu]\\+)?([0-9A-Fa-f]{1,6})");
    private static final Pattern COLOR = Pattern.compile("#?([0-9A-Fa-f]{6})");

    private ConfigCodec() {}

    // The report gets each setting that this version does not understand. The config keeps these settings for the next save.
    public static Config decode(String json, Consumer<String> report) {
        Fields root = new Fields(object(Json.parse(json), "config"), "", report);
        root.keepUnknown(ROOT_KEYS);
        keepNewerFormat(root);
        Config defaults = Config.defaults();
        Fields keys = root.object("keys");
        keys.keepUnknown(KEY_KEYS);
        // The menu key of 0.1.0 had a name. The toggle key can also be one without a name, by its id.
        String menu = keyName(keys, OLD_MENU_KEY, OLD_MENU_DEFAULT, name -> Keys.byName(name) != null);
        String toggle = keyName(keys, "toggle", defaults.toggleKey, name -> Keys.idOf(name) != null);
        boolean wasChosen = Keys.byName(menu) != null && !OLD_MENU_DEFAULT.equalsIgnoreCase(menu.trim());
        if (!keys.kept.isEmpty()) root.keep("keys");
        boolean enabled = root.bool("enabled", defaults.enabled), keepPackGlyphs = root.bool("keepPackGlyphs", defaults.keepPackGlyphs);
        List<Layer> layers = root.list("layers", Config.MAX_LAYERS, (item, place) -> layer(item, place, report));
        List<String> blocked = root.list("blocked", Integer.MAX_VALUE, ConfigCodec::name);
        return new Config(enabled, layers, keepPackGlyphs, blocked, wasChosen ? menu : null, toggle, root.kept);
    }

    public static String encode(Config config) {
        Map<String, Object> root = new LinkedHashMap<String, Object>();
        root.put("enabled", config.enabled);
        List<Object> layers = new ArrayList<Object>();
        for (Layer layer : config.layers) layers.add(layer(layer));
        root.put("layers", layers);
        root.put("keepPackGlyphs", config.keepPackGlyphs);
        root.put("blocked", config.blocked);
        Map<String, Object> keys = new LinkedHashMap<String, Object>();
        if (config.oldMenuKey != null) keys.put(OLD_MENU_KEY, config.oldMenuKey);
        keys.put("toggle", config.toggleKey);
        root.put("keys", keys);
        addKept(root, config.kept);
        StringBuilder json = new StringBuilder();
        Json.write(json, root, "");
        return json.append('\n').toString();
    }

    private static void keepNewerFormat(Fields root) {
        Number format = root.value(FORMAT_KEY, Number.class, "expected a number", FORMAT);
        if (format.doubleValue() <= FORMAT) return;
        root.keep(FORMAT_KEY, "a newer version of the mod wrote this file, and this version knows format " + FORMAT);
    }

    private static Layer layer(Object item, String place, Consumer<String> report) {
        Fields json = new Fields(object(item, place), place + ".", report);
        json.keepUnknown(LAYER_KEYS);
        Tuning defaults = Tuning.DEFAULT;
        Tuning tuning = new Tuning((float) json.number("size", defaults.size), json.whole("weight", defaults.weight),
                json.whole("slant", defaults.slant), json.whole("width", defaults.width), json.whole("spacing", defaults.spacing),
                (float) json.number("baseline", defaults.baseline), json.whole("shadow", defaults.shadow),
                json.whole("pixelate", defaults.pixelate), json.whole("smoothing", defaults.smoothing), json.color("color", defaults.color),
                json.whole("warmth", defaults.warmth));
        keepMoved(json, tuning);
        List<Range> ranges = json.list("ranges", Integer.MAX_VALUE, ConfigCodec::range);
        return new Layer(json.string("font", ""), tuning, ranges, json.kept);
    }

    private static void keepMoved(Fields json, Tuning tuning) {
        for (Map.Entry<String, Object> used : tuning(tuning).entrySet()) {
            String key = used.getKey();
            Object inFile = json.values.get(key);
            boolean numbers = inFile instanceof Number && used.getValue() instanceof Number;
            if (!numbers || json.kept.containsKey(key)) continue;
            boolean moved = ((Number) inFile).doubleValue() != ((Number) used.getValue()).doubleValue();
            if (moved) json.keep(key, "this version uses " + used.getValue() + " in place of " + inFile);
        }
    }

    private static Range range(Object json, String place) {
        if (!(json instanceof String)) throw invalid(place, RANGE_HINT);
        String[] ends = ((String) json).split("-", 2);
        int first = codePoint(ends[0], place);
        return new Range(first, ends.length == 1 ? first : codePoint(ends[1], place));
    }

    private static int codePoint(String text, String place) {
        Matcher hex = CODE_POINT.matcher(text.trim());
        if (!hex.matches()) throw invalid(place, RANGE_HINT);
        int codePoint = Integer.parseInt(hex.group(1), 16);
        if (codePoint > Range.MAX_CODE_POINT) throw invalid(place, RANGE_HINT);
        return codePoint;
    }

    private static String name(Object json, String place) {
        if (!(json instanceof String)) throw invalid(place, "expected a string");
        return (String) json;
    }

    private static String keyName(Fields keys, String action, String absent, Predicate<String> isKey) {
        String name = keys.string(action, absent);
        boolean known = isKey.test(name) || Config.NO_KEY.equalsIgnoreCase(name.trim());
        if (known) return name;
        keys.keep(action, "unknown key \"" + name + "\"");
        return absent;
    }

    private static Map<?, ?> object(Object json, String place) {
        if (!(json instanceof Map)) throw invalid(place, "expected an object");
        return (Map<?, ?>) json;
    }

    private static IllegalArgumentException invalid(String place, String problem) {
        return new IllegalArgumentException(place + ": " + problem);
    }

    private static Map<String, Object> layer(Layer layer) {
        Map<String, Object> json = new LinkedHashMap<String, Object>();
        json.put("font", layer.font);
        json.putAll(tuning(layer.tuning));
        List<Object> ranges = new ArrayList<Object>();
        for (Range range : layer.ranges) ranges.add(hex(range.first, 4) + (range.last == range.first ? "" : "-" + hex(range.last, 4)));
        json.put("ranges", ranges);
        addKept(json, layer.kept);
        return json;
    }

    static Map<String, Object> tuning(Tuning t) {
        Map<String, Object> json = new LinkedHashMap<String, Object>();
        json.put("size", number(t.size));
        json.put("weight", t.weight);
        json.put("slant", t.slant);
        json.put("width", t.width);
        json.put("spacing", t.spacing);
        json.put("baseline", number(t.baseline));
        json.put("shadow", t.shadow);
        json.put("pixelate", t.pixelate);
        json.put("smoothing", t.smoothing);
        json.put("color", "#" + hex(t.color, 6));
        json.put("warmth", t.warmth);
        return json;
    }

    private static Number number(float value) {
        if (value == Math.rint(value)) return (int) value;
        return value;
    }

    private static void addKept(Map<String, Object> json, Map<String, Object> kept) {
        for (Map.Entry<String, Object> entry : kept.entrySet()) {
            Object own = json.get(entry.getKey()), other = entry.getValue();
            if (other instanceof OtherItems) {
                List<Object> items = new ArrayList<Object>((List<?>) own);
                ((OtherItems) other).forEach((index, item) -> items.add(Math.min(index, items.size()), item));
                other = items;
            }
            json.put(entry.getKey(), other);
        }
    }

    static Map<String, Object> without(Map<String, Object> kept, String key) {
        if (!kept.containsKey(key)) return kept;
        Map<String, Object> others = new LinkedHashMap<String, Object>(kept);
        others.remove(key);
        return others;
    }

    private static String hex(int value, int minDigits) {
        return String.format(Locale.ROOT, "%0" + minDigits + "X", value);
    }

    // The items of a list that are not understood, by their index in the file, because the order of the layers counts.
    static final class OtherItems extends TreeMap<Integer, Object> {}

    private static final class Fields {
        final Map<?, ?> values;
        final Map<String, Object> kept = new LinkedHashMap<String, Object>();
        private final String placePrefix;
        private final Consumer<String> report;

        Fields(Map<?, ?> values, String placePrefix, Consumer<String> report) {
            this.values = values;
            this.placePrefix = placePrefix;
            this.report = report;
        }

        String place(String key) {
            return placePrefix + key;
        }

        void keep(String key) {
            kept.put(key, values.get(key));
        }

        void keep(String key, String problem) {
            keep(key);
            report.accept(place(key) + ": " + problem);
        }

        void keepUnknown(List<String> known) {
            for (Object key : values.keySet()) if (!known.contains(key)) keep((String) key, "unknown setting");
        }

        boolean bool(String key, boolean absent) {
            return value(key, Boolean.class, "expected true or false", absent);
        }

        String string(String key, String absent) {
            return value(key, String.class, "expected a string", absent);
        }

        double number(String key, double absent) {
            return value(key, Number.class, "expected a number", absent).doubleValue();
        }

        int whole(String key, int absent) {
            double number = number(key, absent);
            if (number == Math.rint(number)) return (int) number;
            keep(key, "expected a whole number");
            return absent;
        }

        int color(String key, int absent) {
            if (!values.containsKey(key)) return absent;
            Object value = values.get(key);
            Matcher hex = COLOR.matcher(value instanceof String ? ((String) value).trim() : "");
            if (hex.matches()) return Integer.parseInt(hex.group(1), 16);
            keep(key, "expected a color such as \"#FF8000\"");
            return absent;
        }

        <T> List<T> list(String key, int most, BiFunction<Object, String, T> read) {
            List<T> items = new ArrayList<T>();
            OtherItems others = new OtherItems();
            int index = 0;
            for (Object item : value(key, List.class, "expected a list", Collections.emptyList())) {
                String place = place(key + "[" + index + "]");
                try {
                    if (items.size() == most) throw invalid(place, "this version uses at most " + most);
                    items.add(read.apply(item, place));
                } catch (IllegalArgumentException e) {
                    report.accept(e.getMessage());
                    others.put(index, item);
                }
                index++;
            }
            if (!others.isEmpty()) kept.put(key, others);
            return items;
        }

        Fields object(String key) {
            return new Fields(value(key, Map.class, "expected an object", Collections.emptyMap()), place(key) + ".", report);
        }

        <T> T value(String key, Class<T> type, String expectation, T absent) {
            if (!values.containsKey(key)) return absent;
            Object value = values.get(key);
            if (type.isInstance(value)) return type.cast(value);
            keep(key, expectation);
            return absent;
        }
    }
}
