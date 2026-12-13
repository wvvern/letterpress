package dev.letterpress.core.font;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a font file says about its family, which Java does not give: it knows only the old family name, under which each weight besides the
 * regular and the bold one is a family of its own.
 */
public final class FontNames {
    private static final int COLLECTION = 0x74746366, NAME = 0x6E616D65, OS2 = 0x4F532F32, VARIATIONS = 0x66766172, WEIGHT_AXIS = 0x77676874;
    private static final int MAX_FONTS = 64, MAX_TABLES = 512, MAX_NAMES = 4096, MAX_TABLE = 4 << 20;
    private static final int HEADER = 12, RECORD = 16, NAME_HEADER = 6, NAME_RECORD = 12;
    private static final int OLD_FAMILY = 1, FULL_NAME = 4, POSTSCRIPT_NAME = 6, FAMILY = 16, STYLE = 17;
    private static final int UNICODE = 0, MACINTOSH = 1, WINDOWS = 3, ENGLISH = 9, ENGLISH_US = 0x409, LANGUAGE = 0x3FF;
    private static final int LIGHTEST_PLAIN = 350, ITALIC = 1, OBLIQUE = 1 << 9, SELECTION_AT = 62;

    /** family, style: the typographic names, null when the file has only the old ones. weight: 0 when the file does not tell it. */
    public final String family, style, oldFamily;
    public final int weight, width;
    public final boolean italic;
    /** A variable font with a regular weight, but Java draws only the one with which it starts, and that is a light one. */
    public final boolean startsThin;
    /** The full names and the PostScript names, by which Java gives the font. Lower case. */
    final List<String> faces;

    private FontNames(Map<Integer, String> best, List<String> faces, int weight, int width, boolean italic, boolean startsThin) {
        this.family = best.get(FAMILY);
        this.style = best.get(STYLE);
        this.oldFamily = best.get(OLD_FAMILY);
        this.faces = Collections.unmodifiableList(faces);
        this.weight = weight;
        this.width = width;
        this.italic = italic;
        this.startsThin = startsThin;
    }

    public boolean isOf(String face, String postScriptName) {
        return faces.contains(face.toLowerCase(Locale.ROOT)) || postScriptName != null && faces.contains(postScriptName.toLowerCase(Locale.ROOT));
    }

    /** One for each font of the file that has names. Empty for a file that is no TrueType or OpenType font or that is damaged. */
    public static List<FontNames> read(File file) {
        List<FontNames> out = new ArrayList<FontNames>();
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            byte[] header = read(in, 0, HEADER);
            if (u32(header, 0) != COLLECTION) {
                add(out, in, 0);
                return out;
            }
            int fonts = Math.min(MAX_FONTS, Math.max(0, u32(header, 8)));
            byte[] offsets = read(in, HEADER, fonts * 4);
            for (int i = 0; i < fonts; i++) add(out, in, u32(offsets, i * 4) & 0xFFFFFFFFL);
        } catch (IOException | RuntimeException e) {
            // A file that cannot be read has no names here. Java decides whether it is a font.
        }
        return out;
    }

    private static void add(List<FontNames> out, RandomAccessFile in, long start) throws IOException {
        int count = Math.min(MAX_TABLES, u16(read(in, start, HEADER), 4));
        byte[] records = read(in, start + HEADER, count * RECORD), names = null, os2 = null, variations = null;
        for (int at = 0; at < records.length; at += RECORD) {
            int tag = u32(records, at);
            if (tag == NAME) names = read(in, u32(records, at + 8) & 0xFFFFFFFFL, u32(records, at + 12));
            else if (tag == OS2) os2 = read(in, u32(records, at + 8) & 0xFFFFFFFFL, u32(records, at + 12));
            else if (tag == VARIATIONS) variations = read(in, u32(records, at + 8) & 0xFFFFFFFFL, u32(records, at + 12));
        }
        if (names != null) out.add(of(names, os2, variations != null && startsThin(variations)));
    }

    private static FontNames of(byte[] names, byte[] os2, boolean startsThin) {
        Map<Integer, String> best = new HashMap<Integer, String>();
        Map<Integer, Integer> rankOfBest = new HashMap<Integer, Integer>();
        List<String> faces = new ArrayList<String>();
        int count = Math.min(MAX_NAMES, u16(names, 2)), strings = u16(names, 4);
        for (int i = 0; i < count && NAME_HEADER + (i + 1) * NAME_RECORD <= names.length; i++) {
            int at = NAME_HEADER + i * NAME_RECORD, platform = u16(names, at), language = u16(names, at + 4), id = u16(names, at + 6);
            int length = u16(names, at + 8), from = strings + u16(names, at + 10);
            if (id > STYLE || from + length > names.length) continue;
            String text = singleLine(new String(names, from, length,
                platform == MACINTOSH ? StandardCharsets.ISO_8859_1 : StandardCharsets.UTF_16BE));
            if (text.isEmpty()) continue;
            if (id == FULL_NAME || id == POSTSCRIPT_NAME) faces.add(text.toLowerCase(Locale.ROOT));
            int rank = rank(platform, language);
            Integer before = rankOfBest.get(id);
            if (before != null && before <= rank) continue;
            best.put(id, text);
            rankOfBest.put(id, rank);
        }
        boolean hasStyle = os2 != null && os2.length >= SELECTION_AT + 2;
        int weight = hasStyle ? u16(os2, 4) : 0, width = hasStyle ? u16(os2, 6) : 0, selection = hasStyle ? u16(os2, SELECTION_AT) : 0;
        // Old fonts count from 1 to 9.
        if (weight > 0 && weight < 10) weight *= 100;
        return new FontNames(best, faces, weight > 1000 ? 0 : weight, width > 9 ? 0 : width, (selection & (ITALIC | OBLIQUE)) != 0, startsThin);
    }

    private static boolean startsThin(byte[] variations) {
        int axes = u16(variations, 4), count = u16(variations, 8), size = u16(variations, 10);
        for (int at = axes, i = 0; i < count && at + 16 <= variations.length; at += size, i++) {
            // The least, the first and the most weight have 16 bits after the point.
            if (u32(variations, at) == WEIGHT_AXIS) return u16(variations, at + 8) < LIGHTEST_PLAIN && u16(variations, at + 12) >= StyleWords.REGULAR;
        }
        return false;
    }

    private static int rank(int platform, int language) {
        if (platform == WINDOWS && language == ENGLISH_US) return 0;
        if (platform == WINDOWS && (language & LANGUAGE) == ENGLISH) return 1;
        if (platform == UNICODE) return 2;
        return platform == MACINTOSH && language == 0 ? 3 : 4;
    }

    /** A name from a font file goes into the log and the menu, so it is one line. */
    public static String singleLine(String name) {
        if (name == null) return "";
        StringBuilder out = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) out.append(Character.isISOControl(name.charAt(i)) ? ' ' : name.charAt(i));
        return out.toString().trim();
    }

    private static byte[] read(RandomAccessFile in, long position, int length) throws IOException {
        if (length < 0 || length > MAX_TABLE || position + length > in.length()) throw new IOException("outside the file");
        byte[] out = new byte[length];
        in.seek(position);
        in.readFully(out);
        return out;
    }

    private static int u16(byte[] data, int at) { return (data[at] & 0xFF) << 8 | data[at + 1] & 0xFF; }

    private static int u32(byte[] data, int at) { return u16(data, at) << 16 | u16(data, at + 2); }
}
