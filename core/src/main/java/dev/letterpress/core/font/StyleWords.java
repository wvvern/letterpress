package dev.letterpress.core.font;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** What the words at the end of the name of a font say, for a font whose file does not tell it. */
public final class StyleWords {
    static final int REGULAR = 400, BOLD = 700, NORMAL_WIDTH = 5;

    private static final Map<String, Integer> WEIGHTS = new HashMap<String, Integer>(), WIDTHS = new HashMap<String, Integer>();
    /** Words that only count before a weight or a width, as in "Extra Light". */
    private static final Set<String> DEGREES = new HashSet<String>(Arrays.asList("extra", "ultra", "semi", "demi"));

    static {
        put(WEIGHTS, 100, "thin", "th", "hairline");
        put(WEIGHTS, 200, "extralight", "ultralight", "extlt", "xlight");
        put(WEIGHTS, 300, "light", "lt");
        put(WEIGHTS, 350, "semilight", "demilight");
        put(WEIGHTS, REGULAR, "regular", "book", "normal", "roman");
        put(WEIGHTS, 500, "medium", "med", "md");
        put(WEIGHTS, 600, "semibold", "demibold", "demi", "sembd", "semibd");
        put(WEIGHTS, BOLD, "bold", "bd");
        put(WEIGHTS, 800, "extrabold", "ultrabold", "extbd", "xbold");
        // Noto writes "Bk" for Black where the name has no room.
        put(WEIGHTS, 900, "black", "blk", "bk", "heavy");
        put(WIDTHS, 2, "extracondensed", "ultracondensed", "extcond", "compressed");
        put(WIDTHS, 3, "condensed", "cond", "narrow");
        put(WIDTHS, 4, "semicondensed", "semcond");
        put(WIDTHS, 6, "semiexpanded");
        put(WIDTHS, 7, "expanded", "extended");
        put(WIDTHS, 8, "extraexpanded", "ultraexpanded", "extraextended");
    }

    private StyleWords() {}

    private static void put(Map<String, Integer> values, int value, String... words) {
        for (String word : words) values.put(word, value);
    }

    /** The name without the weight and the width at its end: "Noto Sans Arabic UI" for "Noto Sans Arabic UI Lt". At least one word stays. */
    public static String familyOf(String name) {
        String rest = name;
        while (true) {
            int space = rest.lastIndexOf(' ');
            if (space <= 0) return rest;
            String last = rest.substring(space + 1).toLowerCase(Locale.ROOT);
            if (!WEIGHTS.containsKey(last) && !WIDTHS.containsKey(last)) return rest;
            rest = rest.substring(0, space).trim();
            int before = rest.lastIndexOf(' ');
            if (before > 0 && DEGREES.contains(rest.substring(before + 1).toLowerCase(Locale.ROOT))) rest = rest.substring(0, before).trim();
        }
    }

    static int weight(String style) { return value(WEIGHTS, style, REGULAR); }

    static int width(String style) { return value(WIDTHS, style, NORMAL_WIDTH); }

    static boolean isItalic(String style) {
        String lower = style.toLowerCase(Locale.ROOT);
        return lower.contains("italic") || lower.contains("oblique");
    }

    private static int value(Map<String, Integer> values, String style, int otherwise) {
        String degree = "";
        int found = otherwise;
        for (String word : style.toLowerCase(Locale.ROOT).split("[ -]+")) {
            Integer value = values.containsKey(degree + word) ? values.get(degree + word) : values.get(word);
            if (value != null) found = value;
            degree = DEGREES.contains(word) ? word : "";
        }
        return found;
    }
}
