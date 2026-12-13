package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FontEntry {
    public final String face;
    /** The family with all its weights and widths. */
    public final String family;
    /** The family that Java gives, which can have the weight in it: "Noto Sans Arabic UI Lt". Configs name fonts by it too. */
    public final String oldFamily;
    public final String fileName;
    public final boolean bold, italic;
    /** 100 to 900, and 1 to 9 with 5 for the normal width, as font files count them. */
    final int weight, width;
    /** Has the letters A to Z and a to z and the digits, so that the text of the game changes with it. */
    public final boolean latin;
    /** Made for text with Latin letters, and not for another script with the plain Latin letters besides it. */
    final boolean madeForLatin;
    /** Draws lighter than it is meant to: see {@link FontNames#startsThin}. */
    public final boolean startsThin;
    /** The player put it there: in the fonts folder or in a font folder of their own. */
    final boolean own;
    private final String style;

    /** A font of which only the names are known. */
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
        this.latin = this.madeForLatin = true;
        this.startsThin = false;
        this.own = fileName != null;
    }

    /** names: what the file says, or null. */
    public FontEntry(String face, String family, String oldFamily, String fileName, FontNames names, boolean latin, boolean madeForLatin,
                     boolean own) {
        this.face = face;
        this.family = family;
        this.oldFamily = oldFamily;
        this.fileName = fileName;
        this.startsThin = names != null && names.startsThin;
        String stated = names != null && names.family != null && names.style != null ? names.style : styleIn(face, family, oldFamily);
        this.style = !startsThin ? stated : StyleWords.isItalic(stated) ? "Italic" : "Regular";
        this.italic = StyleWords.isItalic(style) || names != null && names.italic;
        this.weight = startsThin ? StyleWords.REGULAR : names != null && names.weight > 0 ? names.weight : StyleWords.weight(style);
        this.width = names != null && names.width > 0 ? names.width : StyleWords.width(style);
        String lower = style.toLowerCase(Locale.ROOT);
        this.bold = lower.contains("bold") || lower.contains("black") || lower.contains("heavy") || weight >= StyleWords.BOLD;
        this.latin = latin;
        this.madeForLatin = madeForLatin;
        this.own = own || fileName != null;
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

    public String styleName() { return style; }

    /** How far the weight and the width are from those of plain text. */
    int distanceFromPlain() { return Math.abs(weight - StyleWords.REGULAR) + 100 * Math.abs(width - StyleWords.NORMAL_WIDTH); }

    /** For the bold or the italic font that goes with another one: a bold one has the plain bold weight, and an italic one that of the font. */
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
