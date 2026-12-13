package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.List;

public final class FontEntry {
    public final String face;
    public final String family;
    public final String fileName;
    public final boolean bold, italic;

    public FontEntry(String face, String family, String fileName, boolean bold, boolean italic) {
        this.face = face;
        this.family = family;
        this.fileName = fileName;
        this.bold = bold;
        this.italic = italic;
    }

    // The names in Config.blocked that keep a layer off: the one that the layer gives, and those of the font behind it. The family of
    // that font is none of them, because it would block every face of the family.
    public static List<String> namesThatBlock(String layerFont, FontEntry entry) {
        List<String> names = new ArrayList<String>();
        names.add(layerFont);
        if (entry != null) names.add(entry.face);
        if (entry != null && entry.fromFile()) names.add(entry.fileName);
        return names;
    }

    public boolean fromFile() {
        return fileName != null;
    }

    public String styleName() {
        String rest = face.regionMatches(true, 0, family, 0, family.length()) ? face.substring(family.length()).trim() : face;
        if (rest.startsWith("-")) rest = rest.substring(1).trim();
        return rest.isEmpty() ? "Regular" : rest;
    }
}
