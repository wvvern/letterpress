package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class FontEntry {
    public final String face;
    public final String family;
    public final String oldFamily;
    public final String fileName;
    public final boolean bold, italic;
    final int weight, width;
    final Set<Language> languages;
    final boolean madeForLatin;
    final boolean own;
    private final String style;

    public FontEntry(String face, String family, String fileName, boolean bold, boolean italic) {
        this.face = face;
        this.family = family;
        this.oldFamily = family;
        this.fileName = fileName;
        this.style = styleIn(face, family, family);
        this.bold = bold;
        this.italic = italic;
        int byName = StyleWords.weight(style);
        this.weight = bold && byName < StyleWords.BOLD ? StyleWords.BOLD : byName;
        this.width = StyleWords.width(style);
        this.languages = Collections.singleton(Language.ENGLISH);
        this.madeForLatin = true;
        this.own = fileName != null;
    }

    public FontEntry(String face, String family, String oldFamily, String fileName, FontNames names, Set<Language> languages,
                     boolean madeForLatin, boolean own) {
        this.face = face;
        this.family = family;
        this.oldFamily = oldFamily;
        this.fileName = fileName;
        this.style = names != null && names.family != null && names.style != null ? names.style : styleIn(face, family, oldFamily);
        this.italic = StyleWords.isItalic(style) || names != null && names.italic;
        this.weight = names != null && names.weight > 0 ? names.weight : StyleWords.weight(style);
        this.width = names != null && names.width > 0 ? names.width : StyleWords.width(style);
        String lower = style.toLowerCase(Locale.ROOT);
        this.bold = lower.contains("bold") || lower.contains("black") || lower.contains("heavy") || weight >= StyleWords.BOLD;
        this.languages = languages;
        this.madeForLatin = madeForLatin;
        this.own = own || fileName != null;
    }

    // Excludes family name so blocking one broken face does not block the whole family.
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

    public String styleName() { return style; }

    int distanceFromPlain() { return Math.abs(weight - StyleWords.REGULAR) + 100 * Math.abs(width - StyleWords.NORMAL_WIDTH); }

    public int distanceFromStyleOf(FontEntry font) {
        int wanted = bold && !font.bold ? StyleWords.BOLD : font.weight;
        return 1000 * Math.abs(width - font.width) + Math.abs(weight - wanted);
    }

    private static String styleIn(String face, String family, String oldFamily) {
        String before = startsWith(face, family) ? family : startsWith(face, oldFamily) ? oldFamily : "";
        String rest = face.substring(before.length()).trim();
        if (rest.startsWith("-")) rest = rest.substring(1).trim();
        return rest.isEmpty() ? "Regular" : rest;
    }

    private static boolean startsWith(String face, String family) { return face.regionMatches(true, 0, family, 0, family.length()); }
}
