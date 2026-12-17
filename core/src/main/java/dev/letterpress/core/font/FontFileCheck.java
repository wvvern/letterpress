package dev.letterpress.core.font;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FontFileCheck {
    static final long MIN_SIZE = 1024, MAX_SIZE = 64L << 20;
    static final int MAX_TABLES = 512, MAX_FONTS = 4096;

    private static final int TRUETYPE = 0x00010000, OPENTYPE = tag("OTTO"), APPLE = tag("true"), COLLECTION = tag("ttcf");
    private static final int WOFF = tag("wOFF"), WOFF2 = tag("wOF2"), TYPE1 = tag("typ1"), POSTSCRIPT = 0x2521, PFB = 0x8001;
    private static final int HEAD_MAGIC = 0x5F0F3CF5;
    private static final int HEADER = 12, RECORD = 16, COLLECTION_OFFSET = 4;
    private static final int HEAD_LENGTH = 54, MAXP_LENGTH = 6, HHEA_LENGTH = 36;
    private static final String[] REQUIRED = {"cmap", "head", "hhea", "hmtx", "maxp", "name"};
    private static final String[] OUTLINES = {"glyf", "CFF ", "CFF2"};
    private static final String[] BITMAPS = {"EBDT", "EBLC", "CBDT", "CBLC", "sbix", "bdat", "bloc"};

    static final String NOT_A_FONT = "not a TrueType or OpenType font";
    static final String TOO_SMALL = "too small to be a font";
    static final String TOO_LARGE = "larger than 64 MiB";
    static final String WEB_FONT = "a WOFF web font; use the TTF or OTF file of the font";
    static final String TYPE1_FONT = "a Type 1 font; use a TTF or OTF file";
    static final String BITMAP_ONLY = "a bitmap font with no outlines";
    static final String NO_OUTLINES = "no glyph outlines";
    static final String UNREADABLE = "cannot be read";
    static final String DAMAGED = "damaged: ";

    private static final class Span {
        final String name;
        final long start, length;

        Span(String name, long start, long length) {
            this.name = name;
            this.start = start;
            this.length = length;
        }

        long end() {
            return start + length;
        }

        boolean overlaps(Span other) {
            return length > 0 && other.length > 0 && start < other.end() && other.start < end();
        }

        boolean sameBytesAs(Span other) {
            return start == other.start && length == other.length;
        }
    }

    private static final Comparator<Span> BY_START = new Comparator<Span>() {
        @Override
        public int compare(Span a, Span b) {
            return a.start != b.start ? Long.compare(a.start, b.start) : Long.compare(a.length, b.length);
        }
    };

    private static final class Rejected extends Exception {
        Rejected(String reason) {
            super(reason, null, false, false);
        }

        Rejected inFont(int numberInCollection) {
            return new Rejected("font " + numberInCollection + " of the collection: " + getMessage());
        }
    }

    private final RandomAccessFile in;
    private final long size;
    private final List<Span> directories = new ArrayList<Span>();

    private FontFileCheck(RandomAccessFile in) throws IOException {
        this.in = in;
        this.size = in.length();
    }

    public static String check(File file) {
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            new FontFileCheck(in).check();
            return null;
        } catch (Rejected e) {
            return e.getMessage();
        } catch (IOException | RuntimeException e) {
            return UNREADABLE;
        }
    }

    public static LayerStatus.Reason reasonOf(String rejection) {
        if (rejection.contains(WEB_FONT)) return LayerStatus.Reason.WEB_FONT;
        if (rejection.contains(TYPE1_FONT)) return LayerStatus.Reason.OLD_FORMAT;
        if (rejection.contains(BITMAP_ONLY)) return LayerStatus.Reason.ONLY_PIXELS;
        if (rejection.contains(TOO_LARGE)) return LayerStatus.Reason.TOO_LARGE;
        return rejection.contains(UNREADABLE) ? LayerStatus.Reason.IN_LOG : LayerStatus.Reason.DAMAGED;
    }

    private void check() throws IOException, Rejected {
        if (size < MIN_SIZE) throw new Rejected(TOO_SMALL);
        if (size > MAX_SIZE) throw new Rejected(TOO_LARGE);
        byte[] header = read(0, HEADER);
        int magic = u32(header, 0);
        if (magic == WOFF || magic == WOFF2) throw new Rejected(WEB_FONT);
        if (magic == TYPE1 || u16(header, 0) == POSTSCRIPT || u16(header, 0) == PFB) throw new Rejected(TYPE1_FONT);
        if (magic == COLLECTION) checkCollection(header);
        else checkFont(directoryAt(0, "the table directory"));
    }

    private void checkCollection(byte[] header) throws IOException, Rejected {
        List<Span> directoryOfEachFont = new ArrayList<Span>();
        for (long start : fontsOfCollection(header)) {
            int font = directoryOfEachFont.size() + 1;
            try {
                directoryOfEachFont.add(directoryAt(start, "the table directory of font " + font));
            } catch (Rejected e) {
                throw e.inFont(font);
            }
        }
        Collections.sort(directories, BY_START);
        for (int i = 1; i < directories.size(); i++) {
            Span before = directories.get(i - 1), after = directories.get(i);
            if (after.overlaps(before)) throw new Rejected(DAMAGED + after.name + " overlaps " + before.name);
        }
        for (int i = 0; i < directoryOfEachFont.size(); i++) {
            try {
                checkFont(directoryOfEachFont.get(i));
            } catch (Rejected e) {
                throw e.inFont(i + 1);
            }
        }
    }

    private long[] fontsOfCollection(byte[] header) throws IOException, Rejected {
        long count = u32(header, 8) & 0xFFFFFFFFL;
        if (count < 1 || count > MAX_FONTS || HEADER + count * COLLECTION_OFFSET > size) {
            throw new Rejected(DAMAGED + "the list of fonts of the collection");
        }
        byte[] offsets = read(HEADER, (int) count * COLLECTION_OFFSET);
        directories.add(new Span("the list of fonts", 0, HEADER + offsets.length));
        long[] fonts = new long[(int) count];
        for (int i = 0; i < fonts.length; i++) fonts[i] = u32(offsets, i * COLLECTION_OFFSET) & 0xFFFFFFFFL;
        return fonts;
    }

    private Span directoryAt(long start, String name) throws IOException, Rejected {
        if (start + HEADER > size) throw new Rejected(DAMAGED + "it points outside the file");
        byte[] header = read(start, HEADER);
        if (!isFont(u32(header, 0))) throw new Rejected(NOT_A_FONT);
        int count = u16(header, 4);
        Span directory = new Span(name, start, HEADER + (long) count * RECORD);
        if (count < 1 || count > MAX_TABLES || directory.end() > size) throw new Rejected(DAMAGED + "the table directory");
        directories.add(directory);
        return directory;
    }

    private static boolean isFont(int magic) {
        return magic == TRUETYPE || magic == OPENTYPE || magic == APPLE;
    }

    private void checkFont(Span directory) throws IOException, Rejected {
        Map<String, Span> tables = tables(read(directory.start + HEADER, (int) directory.length - HEADER));
        for (String name : REQUIRED) {
            Span table = tables.get(name);
            if (table == null) throw new Rejected("no '" + name + "' table");
            if (table.length == 0) throw new Rejected(DAMAGED + "the table '" + name + "' is empty");
        }
        checkOutlines(tables);
        byte[] head = start(tables.get("head"), HEAD_LENGTH);
        if (u32(head, 12) != HEAD_MAGIC) throw new Rejected(DAMAGED + "the table 'head' has a wrong magic number");
        int unitsPerEm = u16(head, 18);
        if (unitsPerEm < 16 || unitsPerEm > 16384) throw new Rejected(DAMAGED + unitsPerEm + " units in an em");
        int glyphs = u16(start(tables.get("maxp"), MAXP_LENGTH), 4);
        if (glyphs < 1) throw new Rejected(DAMAGED + "it has no glyphs");
        int advances = u16(start(tables.get("hhea"), HHEA_LENGTH), 34);
        if (advances < 1 || advances > glyphs) throw new Rejected(DAMAGED + advances + " advances for " + glyphs + " glyphs");
        if (tables.get("hmtx").length < advances * 4L) throw new Rejected(DAMAGED + "the table 'hmtx' is too short");
    }

    private Map<String, Span> tables(byte[] records) throws Rejected {
        Map<String, Span> tables = new HashMap<String, Span>();
        for (int at = 0; at < records.length; at += RECORD) {
            String name = name(records, at);
            Span table = new Span("the table '" + name + "'", u32(records, at + 8) & 0xFFFFFFFFL, u32(records, at + 12) & 0xFFFFFFFFL);
            if (table.end() > size) throw new Rejected(DAMAGED + table.name + " points outside the file");
            Span directory = directoryOverlapping(table);
            if (directory != null) throw new Rejected(DAMAGED + table.name + " overlaps " + directory.name);
            if (tables.put(name, table) != null) throw new Rejected(DAMAGED + table.name + " is there twice");
        }
        List<Span> inFileOrder = new ArrayList<Span>(tables.values());
        Collections.sort(inFileOrder, BY_START);
        Span reaching = null;
        for (Span table : inFileOrder) {
            if (table.length == 0) continue;
            if (reaching != null && table.overlaps(reaching) && !table.sameBytesAs(reaching)) {
                throw new Rejected(DAMAGED + table.name + " overlaps " + reaching.name);
            }
            if (reaching == null || table.end() > reaching.end()) reaching = table;
        }
        return tables;
    }

    private Span directoryOverlapping(Span table) {
        int low = 0, high = directories.size() - 1;
        while (low <= high) {
            int middle = low + high >>> 1;
            if (directories.get(middle).start < table.end()) low = middle + 1;
            else high = middle - 1;
        }
        return high >= 0 && table.overlaps(directories.get(high)) ? directories.get(high) : null;
    }

    private void checkOutlines(Map<String, Span> tables) throws Rejected {
        boolean outlines = false;
        for (String name : OUTLINES) outlines |= tables.containsKey(name) && tables.get(name).length > 0;
        if (!outlines) {
            for (String name : BITMAPS) if (tables.containsKey(name)) throw new Rejected(BITMAP_ONLY);
            throw new Rejected(NO_OUTLINES);
        }
        if (!tables.containsKey("glyf")) return;
        Span loca = tables.get("loca");
        if (loca == null) throw new Rejected("no 'loca' table");
        if (loca.length == 0 || tables.get("glyf").length == 0) throw new Rejected(DAMAGED + "the table 'glyf' or 'loca' is empty");
    }

    private byte[] start(Span table, int length) throws IOException, Rejected {
        if (table.length < length) throw new Rejected(DAMAGED + table.name + " is too short");
        return read(table.start, length);
    }

    private byte[] read(long position, int length) throws IOException {
        byte[] out = new byte[length];
        in.seek(position);
        in.readFully(out);
        return out;
    }

    private static int tag(String name) {
        return name.charAt(0) << 24 | name.charAt(1) << 16 | name.charAt(2) << 8 | name.charAt(3);
    }

    private static String name(byte[] data, int at) {
        StringBuilder out = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            int byteValue = data[at + i] & 0xFF;
            out.append(byteValue >= 0x20 && byteValue < 0x7F ? (char) byteValue : '?');
        }
        return out.toString();
    }

    private static int u16(byte[] data, int at) {
        return (data[at] & 0xFF) << 8 | data[at + 1] & 0xFF;
    }

    private static int u32(byte[] data, int at) {
        return u16(data, at) << 16 | u16(data, at + 2);
    }
}
