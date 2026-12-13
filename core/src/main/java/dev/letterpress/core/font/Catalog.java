package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

public final class Catalog {
    public static final Catalog EMPTY = new Catalog(Collections.<FontEntry>emptyList());
    private static final int NO_MATCH = Integer.MAX_VALUE;

    private static final Comparator<FontEntry> BY_FAMILY_THEN_FACE = new Comparator<FontEntry>() {
        @Override
        public int compare(FontEntry a, FontEntry b) {
            int byFamily = a.family.compareToIgnoreCase(b.family);
            return byFamily != 0 ? byFamily : a.face.compareToIgnoreCase(b.face);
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
    private final List<String> families;
    private final Map<String, String> rejected;
    private final Map<String, List<Style>> stylesByFamily = new ConcurrentHashMap<String, List<Style>>();

    public Catalog(List<FontEntry> entries) {
        this(entries, Collections.<String, String>emptyMap());
    }

    public Catalog(List<FontEntry> entries, Map<String, String> reasonByRejectedFileName) {
        List<FontEntry> sorted = new ArrayList<FontEntry>(entries);
        Collections.sort(sorted, BY_FAMILY_THEN_FACE);
        this.entries = Collections.unmodifiableList(sorted);
        TreeSet<String> names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        for (FontEntry e : sorted) names.add(e.family);
        this.families = Collections.unmodifiableList(new ArrayList<String>(names));
        TreeMap<String, String> files = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
        files.putAll(reasonByRejectedFileName);
        this.rejected = Collections.unmodifiableMap(files);
    }

    public List<FontEntry> entries() { return entries; }

    public List<String> families() { return families; }

    public Map<String, String> rejected() { return rejected; }

    public List<FontEntry> faces(String family) {
        List<FontEntry> out = new ArrayList<FontEntry>();
        for (FontEntry e : entries) if (e.family.equalsIgnoreCase(family)) out.add(e);
        return out;
    }

    /** The families with this text in their name. The case and spaces around the text do not count. */
    public List<String> familiesWith(String text) {
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<String>();
        for (String family : families) if (family.toLowerCase(Locale.ROOT).contains(wanted)) out.add(family);
        return out;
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
            out.add(new Style(names.add(name) ? name : name + ", " + e.fileName, layerFont, e));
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
        for (Style style : styles(family)) if (plain == null || rank(style.entry, family) < rank(plain.entry, family)) plain = style;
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
        else if (e.family.equalsIgnoreCase(name)) byName = 2 + (e.bold ? 1 : 0) + (e.italic ? 1 : 0);
        else return NO_MATCH;
        int bySource = e.fromFile() ? 0 : 1;
        int byStyleName = "Regular".equals(e.styleName()) ? 0 : 1;
        return (byName * 2 + bySource) * 2 + byStyleName;
    }
}
