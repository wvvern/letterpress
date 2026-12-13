package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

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

    private final List<FontEntry> entries;
    private final List<String> families;
    private final Map<String, String> rejected;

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
