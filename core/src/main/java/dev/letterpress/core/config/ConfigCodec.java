package dev.letterpress.core.config;

import dev.letterpress.core.Keys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ConfigCodec {
    private static final String RANGE_HINT = "expected a code point range such as \"0000-024F\" or \"U+2000\"";
    private static final Pattern CODE_POINT = Pattern.compile("(?:[Uu]\\+)?([0-9A-Fa-f]{1,6})");
    private static final Pattern COLOR = Pattern.compile("#?([0-9A-Fa-f]{6})");

    private ConfigCodec() {}

    public static Config decode(String json) {
        Fields root = new Fields(object(Json.parse(json), "config"), "");
        Config defaults = Config.defaults();
        Fields keys = root.object("keys");
        return new Config(root.bool("enabled", defaults.enabled), layers(root.list("layers")),
                root.bool("keepPackGlyphs", defaults.keepPackGlyphs), blocked(root.list("blocked")),
                keyName(keys, "settings", defaults.settingsKey), keyName(keys, "toggle", defaults.toggleKey));
    }

    public static String encode(Config config) {
        StringBuilder json = new StringBuilder();
        json.append("{\n  \"enabled\": ").append(config.enabled).append(",\n  \"layers\": [");
        for (int i = 0; i < config.layers.size(); i++) {
            json.append(i == 0 ? "\n" : ",\n");
            appendLayer(json, config.layers.get(i));
        }
        json.append(config.layers.isEmpty() ? "],\n" : "\n  ],\n");
        json.append("  \"keepPackGlyphs\": ").append(config.keepPackGlyphs).append(",\n  \"blocked\": [");
        for (int i = 0; i < config.blocked.size(); i++) {
            if (i > 0) json.append(", ");
            Json.quote(json, config.blocked.get(i));
        }
        json.append("],\n  \"keys\": { \"settings\": ");
        Json.quote(json, config.settingsKey);
        json.append(", \"toggle\": ");
        Json.quote(json, config.toggleKey);
        return json.append(" }\n}\n").toString();
    }

    private static List<Layer> layers(List<?> json) {
        if (json.size() > Config.MAX_LAYERS) throw invalid("layers", "expected at most " + Config.MAX_LAYERS + " layers");
        List<Layer> layers = new ArrayList<Layer>();
        for (int i = 0; i < json.size(); i++) {
            String place = "layers[" + i + "]";
            layers.add(layer(new Fields(object(json.get(i), place), place + ".")));
        }
        return layers;
    }

    private static Layer layer(Fields json) {
        Tuning defaults = Tuning.DEFAULT;
        Tuning tuning = new Tuning((float) json.number("size", defaults.size), json.whole("weight", defaults.weight),
                json.whole("slant", defaults.slant), json.whole("width", defaults.width), json.whole("spacing", defaults.spacing),
                (float) json.number("baseline", defaults.baseline), json.whole("shadow", defaults.shadow),
                json.whole("pixelate", defaults.pixelate), json.whole("smoothing", defaults.smoothing), json.color("color", defaults.color),
                json.whole("warmth", defaults.warmth));
        List<?> rangesJson = json.list("ranges");
        List<Range> ranges = new ArrayList<Range>();
        for (int i = 0; i < rangesJson.size(); i++) ranges.add(range(rangesJson.get(i), json.place("ranges[" + i + "]")));
        return new Layer(json.string("font", ""), tuning, ranges);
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

    private static List<String> blocked(List<?> json) {
        List<String> blocked = new ArrayList<String>();
        for (int i = 0; i < json.size(); i++) {
            if (!(json.get(i) instanceof String)) throw invalid("blocked[" + i + "]", "expected a string");
            blocked.add((String) json.get(i));
        }
        return blocked;
    }

    private static String keyName(Fields keys, String action, String absent) {
        String name = keys.string(action, absent);
        boolean known = Keys.byName(name) != null || Config.NO_KEY.equalsIgnoreCase(name.trim());
        if (!known) throw invalid(keys.place(action), "unknown key \"" + name + "\"");
        return name;
    }

    private static Map<?, ?> object(Object json, String place) {
        if (!(json instanceof Map)) throw invalid(place, "expected an object");
        return (Map<?, ?>) json;
    }

    private static IllegalArgumentException invalid(String place, String problem) {
        return new IllegalArgumentException(place + ": " + problem);
    }

    private static void appendLayer(StringBuilder json, Layer layer) {
        Tuning t = layer.tuning;
        json.append("    {\n      \"font\": ");
        Json.quote(json, layer.font);
        json.append(",\n      \"size\": ").append(number(t.size));
        json.append(",\n      \"weight\": ").append(t.weight);
        json.append(",\n      \"slant\": ").append(t.slant);
        json.append(",\n      \"width\": ").append(t.width);
        json.append(",\n      \"spacing\": ").append(t.spacing);
        json.append(",\n      \"baseline\": ").append(number(t.baseline));
        json.append(",\n      \"shadow\": ").append(t.shadow);
        json.append(",\n      \"pixelate\": ").append(t.pixelate);
        json.append(",\n      \"smoothing\": ").append(t.smoothing);
        json.append(",\n      \"color\": \"#").append(hex(t.color, 6));
        json.append("\",\n      \"warmth\": ").append(t.warmth);
        json.append(",\n      \"ranges\": [");
        for (int i = 0; i < layer.ranges.size(); i++) {
            Range range = layer.ranges.get(i);
            json.append(i == 0 ? "\"" : ", \"").append(hex(range.first, 4));
            if (range.last != range.first) json.append('-').append(hex(range.last, 4));
            json.append('"');
        }
        json.append("]\n    }");
    }

    private static String number(float value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String hex(int value, int minDigits) {
        return String.format(Locale.ROOT, "%0" + minDigits + "X", value);
    }

    private static final class Fields {
        private final Map<?, ?> values;
        private final String placePrefix;

        Fields(Map<?, ?> values, String placePrefix) {
            this.values = values;
            this.placePrefix = placePrefix;
        }

        String place(String key) {
            return placePrefix + key;
        }

        boolean bool(String key, boolean absent) {
            return value(key, Boolean.class, "expected true or false", absent);
        }

        String string(String key, String absent) {
            return value(key, String.class, "expected a string", absent);
        }

        double number(String key, double absent) {
            return value(key, Double.class, "expected a number", absent);
        }

        int whole(String key, int absent) {
            double number = number(key, absent);
            if (number != Math.rint(number)) throw invalid(place(key), "expected a whole number");
            return (int) number;
        }

        int color(String key, int absent) {
            if (!values.containsKey(key)) return absent;
            Object value = values.get(key);
            Matcher hex = COLOR.matcher(value instanceof String ? ((String) value).trim() : "");
            if (!hex.matches()) throw invalid(place(key), "expected a color such as \"#FF8000\"");
            return Integer.parseInt(hex.group(1), 16);
        }

        List<?> list(String key) {
            return value(key, List.class, "expected a list", Collections.emptyList());
        }

        Fields object(String key) {
            return new Fields(value(key, Map.class, "expected an object", Collections.emptyMap()), place(key) + ".");
        }

        private <T> T value(String key, Class<T> type, String expectation, T absent) {
            if (!values.containsKey(key)) return absent;
            Object value = values.get(key);
            if (!type.isInstance(value)) throw invalid(place(key), expectation);
            return type.cast(value);
        }
    }
}
