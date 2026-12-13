package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public final class Catalog {
    public static final Catalog EMPTY = new Catalog(Collections.<FontEntry>emptyList());
    private static final int NO_MATCH = Integer.MAX_VALUE, FARTHEST = 2048, RANKS_OF_A_NAME = 12 * FARTHEST;

    /** Within a family upright before italic, the normal width first, then from thin to black. */
    private static final Comparator<FontEntry> BY_FAMILY_THEN_STYLE = new Comparator<FontEntry>() {
        @Override
        public int compare(FontEntry a, FontEntry b) {
            int order = a.family.compareToIgnoreCase(b.family);
            if (order == 0) order = Boolean.compare(a.italic, b.italic);
            if (order == 0) order = Integer.compare(Math.abs(a.width - StyleWords.NORMAL_WIDTH), Math.abs(b.width - StyleWords.NORMAL_WIDTH));
            if (order == 0) order = Integer.compare(a.width, b.width);
            if (order == 0) order = Integer.compare(a.weight, b.weight);
            return order != 0 ? order : a.face.compareToIgnoreCase(b.face);
        }
    };

    /** A font of a family, with the name by which a layer finds it. */
    public static final class Style {
        public final String name, layerFont;
        public final FontEntry entry;

        private Style(String name, String layerFont, FontEntry entry) {
            this.name = name;
            this.layerFont = layerFont;
            this.entry = entry;
        }

        @Override public boolean equals(Object o) { return o instanceof Style && ((Style) o).entry == entry; }

        @Override public int hashCode() { return System.identityHashCode(entry); }
    }

    private final List<FontEntry> entries;
    private final List<String> families, listed;
    private final Map<String, List<FontEntry>> facesByFamily = new HashMap<String, List<FontEntry>>();
    private final Map<String, String> rejected;
    private final Map<String, List<Style>> stylesByFamily = new ConcurrentHashMap<String, List<Style>>();

    public Catalog(List<FontEntry> entries) {
        this(entries, Collections.<String, String>emptyMap());
    }

    public Catalog(List<FontEntry> entries, Map<String, String> reasonByRejectedFileName) {
        List<FontEntry> sorted = new ArrayList<FontEntry>(entries);
        Collections.sort(sorted, BY_FAMILY_THEN_STYLE);
        this.entries = Collections.unmodifiableList(sorted);
        List<String> names = new ArrayList<String>(), shown = new ArrayList<String>();
        for (FontEntry e : sorted) {
            List<FontEntry> faces = facesByFamily.get(key(e.family));
            if (faces == null) {
                facesByFamily.put(key(e.family), faces = new ArrayList<FontEntry>());
                names.add(e.family);
            }
            faces.add(e);
        }
        final Map<String, Integer> places = new HashMap<String, Integer>();
        for (String family : names) {
            boolean own = false, madeForLatin = false;
            for (FontEntry e : faces(family)) {
                own |= e.own;
                madeForLatin |= e.madeForLatin;
            }
            int place = FamilyOrder.of(family, own, writes(family, Language.ENGLISH), madeForLatin);
            places.put(family, place);
            if (place < FamilyOrder.OF_A_SCRIPT) shown.add(family);
        }
        Comparator<String> byPlace = Comparator.comparingInt(places::get);
        Collections.sort(names, byPlace);
        Collections.sort(shown, byPlace);
        this.families = Collections.unmodifiableList(names);
        this.listed = Collections.unmodifiableList(shown);
        TreeMap<String, String> files = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
        files.putAll(reasonByRejectedFileName);
        this.rejected = Collections.unmodifiableMap(files);
    }

    public List<FontEntry> entries() { return entries; }

    /** The fonts of the player first, then the well-known ones for text, the others, and last those for other scripts. */
    public List<String> families() { return families; }

    public boolean writes(String family, Language language) {
        for (FontEntry e : faces(family)) if (e.languages.contains(language)) return true;
        return false;
    }

    private static String key(String family) { return family.toLowerCase(Locale.ROOT); }

    public Map<String, String> rejected() { return rejected; }

    public List<FontEntry> faces(String family) {
        List<FontEntry> faces = facesByFamily.get(key(family));
        return faces == null ? Collections.<FontEntry>emptyList() : Collections.unmodifiableList(faces);
    }

    /**
     * The families that write the language, with this text in their name or in an old one, as "Noto Sans Light" of Noto Sans.
     * The case and spaces around the text do not count.
     * For English without a text only the fonts of the player and those made for Latin text: of the others there can be hundreds.
     */
    public List<String> families(Language language, String text) {
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<String>();
        for (String family : language == Language.ENGLISH && wanted.isEmpty() ? listed : families) {
            if (writes(family, language) && isNamed(family, wanted)) out.add(family);
        }
        return out;
    }

    private boolean isNamed(String family, String wanted) {
        if (key(family).contains(wanted)) return true;
        for (FontEntry e : faces(family)) if (key(e.oldFamily).contains(wanted)) return true;
        return false;
    }

    /** Files of the fonts folder that are no font for this mod, with the reason. */
    public Map<String, String> rejectedWith(String text) {
        Map<String, String> out = new TreeMap<String, String>(rejected);
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        out.keySet().removeIf(file -> !file.toLowerCase(Locale.ROOT).contains(wanted));
        return out;
    }

    public boolean hasFile(String family) {
        for (FontEntry e : faces(family)) if (e.fromFile()) return true;
        return false;
    }

    /** The styles of a family that a layer can name. */
    public List<Style> styles(String family) {
        return stylesByFamily.computeIfAbsent(family.toLowerCase(Locale.ROOT), this::findStyles);
    }

    private List<Style> findStyles(String family) {
        List<Style> out = new ArrayList<Style>();
        Set<String> names = new HashSet<String>();
        for (FontEntry e : faces(family)) {
            // find gives one entry for a name, so of several fonts with one face name only the first has it.
            String layerFont = find(e.face) == e ? e.face : e.fromFile() && find(e.fileName) == e ? e.fileName : null;
            if (layerFont == null) continue;
            String name = e.styleName();
            out.add(new Style(names.add(name) ? name : name + ", " + (e.fromFile() ? e.fileName : e.face), layerFont, e));
        }
        return Collections.unmodifiableList(out);
    }

    /** The style that a layer with this font has, or null when the font is not there. */
    public Style styleOf(String layerFont) {
        FontEntry entry = find(layerFont);
        if (entry == null) return null;
        for (Style style : styles(entry.family)) if (style.entry == entry) return style;
        return null;
    }

    /** The style that a family has before the player chooses another one, or null when the family is not there. */
    public Style plainStyle(String family) {
        Style plain = null;
        for (Style style : styles(family)) {
            if (plain == null || distanceFromPlain(style.entry) < distanceFromPlain(plain.entry)) plain = style;
        }
        return plain;
    }

    /** What a layer with the font before names after the player chose another family: the same style if the family has it, else its plain one. */
    public String fontOfFamily(String family, String before) {
        Style old = styleOf(before), plain = plainStyle(family);
        if (old != null) for (Style style : styles(family)) if (style.name.equalsIgnoreCase(old.name)) return style.layerFont;
        return plain == null ? family : plain.layerFont;
    }

    public FontEntry find(String name) {
        FontEntry best = null;
        int bestRank = NO_MATCH;
        for (FontEntry e : entries) {
            int rank = rank(e, name);
            if (rank < bestRank) {
                best = e;
                bestRank = rank;
            }
        }
        return best;
    }

    private static int rank(FontEntry e, String name) {
        int byName;
        if (e.fromFile() && e.fileName.equalsIgnoreCase(name)) byName = 0;
        else if (e.face.equalsIgnoreCase(name)) byName = 1;
        // Before the whole family, so that a config of before keeps its font.
        else if (e.oldFamily.equalsIgnoreCase(name)) byName = 2;
        else if (e.family.equalsIgnoreCase(name)) return RANKS_OF_A_NAME * 3 + distanceFromPlain(e);
        else return NO_MATCH;
        int byStyle = byName < 2 ? 0 : styles(e), byStyleName = "Regular".equalsIgnoreCase(e.styleName()) ? 0 : 1;
        return RANKS_OF_A_NAME * byName + ((byStyle * 2 + source(e)) * 2 + byStyleName) * FARTHEST + distance(e);
    }

    /** The smaller, the more the font is the plain one of its family. A file of the folder comes first only before its equal. */
    private static int distanceFromPlain(FontEntry e) { return (styles(e) * FARTHEST + distance(e)) * 2 + source(e); }

    private static int styles(FontEntry e) { return (e.bold ? 1 : 0) + (e.italic ? 1 : 0); }

    private static int source(FontEntry e) { return e.fromFile() ? 0 : 1; }

    private static int distance(FontEntry e) { return Math.min(FARTHEST - 1, e.distanceFromPlain()); }
}
