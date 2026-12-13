package dev.letterpress.core.ui;

import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class PickerLists {
    static final class Face {
        final FontEntry entry;
        final String layerFont;

        Face(FontEntry entry, String layerFont) {
            this.entry = entry;
            this.layerFont = layerFont;
        }
    }

    final Catalog catalog;
    private final Set<String> familiesWithFile = new HashSet<String>();
    private String query;
    private List<String> matches;
    private String facesFamily;
    private List<Face> faces;

    PickerLists(Catalog catalog) {
        this.catalog = catalog;
        for (FontEntry entry : catalog.entries()) if (entry.fromFile()) familiesWithFile.add(lower(entry.family));
    }

    List<String> familiesContaining(String text) {
        String wanted = lower(text.trim());
        if (wanted.equals(query)) return matches;
        query = wanted;
        matches = new ArrayList<String>();
        for (String family : catalog.families()) if (lower(family).contains(wanted)) matches.add(family);
        return matches;
    }

    boolean hasFile(String family) {
        return familiesWithFile.contains(lower(family));
    }

    List<Face> faces(String family) {
        if (family == null) return Collections.emptyList();
        if (family.equals(facesFamily)) return faces;
        facesFamily = family;
        faces = new ArrayList<Face>();
        for (FontEntry entry : catalog.faces(family)) {
            String layerFont = layerFont(entry);
            if (layerFont != null) faces.add(new Face(entry, layerFont));
        }
        return faces;
    }

    // Catalog.find gives one entry for a name, so of several fonts with one face name only the first answers to it.
    private String layerFont(FontEntry entry) {
        if (catalog.find(entry.face) == entry) return entry.face;
        return entry.fromFile() && catalog.find(entry.fileName) == entry ? entry.fileName : null;
    }

    private static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
