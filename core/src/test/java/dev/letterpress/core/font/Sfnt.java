package dev.letterpress.core.font;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

final class Sfnt {
    static final int TRUETYPE = 0x00010000, OPENTYPE = 0x4F54544F;
    static final int HEADER = 12, RECORD = 16, RECORD_OFFSET = 8, RECORD_LENGTH = 12;
    private static final int HEAD_MAGIC = 0x5F0F3CF5, COLLECTION = 0x74746366;

    private final Map<String, byte[]> tables = new TreeMap<String, byte[]>();
    private int version = TRUETYPE;
    private int padTo = 2048;

    static Sfnt withoutTables() {
        return new Sfnt();
    }

    static Sfnt valid() {
        return new Sfnt()
                .table("cmap", new byte[16])
                .table("glyf", new byte[32])
                .table("head", head(HEAD_MAGIC, 1000))
                .table("hhea", hhea(3))
                .table("hmtx", new byte[12])
                .table("loca", new byte[8])
                .table("maxp", maxp(3))
                .table("name", new byte[16]);
    }

    static byte[] head(int magic, int unitsPerEm) {
        byte[] head = new byte[54];
        put32(head, 12, magic);
        put16(head, 18, unitsPerEm);
        return head;
    }

    static byte[] hhea(int advances) {
        byte[] hhea = new byte[36];
        put16(hhea, 34, advances);
        return hhea;
    }

    static byte[] maxp(int glyphs) {
        byte[] maxp = new byte[6];
        put16(maxp, 4, glyphs);
        return maxp;
    }

    Sfnt version(int value) {
        version = value;
        return this;
    }

    Sfnt table(String tag, byte[] data) {
        tables.put(tag, data);
        return this;
    }

    Sfnt without(String tag) {
        tables.remove(tag);
        return this;
    }

    Sfnt padTo(int size) {
        padTo = size;
        return this;
    }

    byte[] build() {
        return build(0);
    }

    private byte[] build(int offsetInFile) {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        byte[] directory = new byte[HEADER + RECORD * tables.size()];
        put32(directory, 0, version);
        put16(directory, 4, tables.size());
        int at = HEADER;
        for (Map.Entry<String, byte[]> table : tables.entrySet()) {
            System.arraycopy(table.getKey().getBytes(StandardCharsets.US_ASCII), 0, directory, at, 4);
            put32(directory, at + RECORD_OFFSET, offsetInFile + directory.length + body.size());
            put32(directory, at + RECORD_LENGTH, table.getValue().length);
            body.write(table.getValue(), 0, table.getValue().length);
            while (body.size() % 4 != 0) body.write(0);
            at += RECORD;
        }
        byte[] out = new byte[Math.max(padTo, directory.length + body.size())];
        System.arraycopy(directory, 0, out, 0, directory.length);
        System.arraycopy(body.toByteArray(), 0, out, directory.length, body.size());
        return out;
    }

    static byte[] collection(Sfnt... fonts) {
        byte[] header = new byte[HEADER + 4 * fonts.length];
        put32(header, 0, COLLECTION);
        put16(header, 4, 1);
        put32(header, 8, fonts.length);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(header, 0, header.length);
        for (int i = 0; i < fonts.length; i++) {
            put32(header, HEADER + 4 * i, out.size());
            byte[] font = fonts[i].build(out.size());
            out.write(font, 0, font.length);
        }
        byte[] file = out.toByteArray();
        System.arraycopy(header, 0, file, 0, header.length);
        return file;
    }

    static int record(byte[] font, String tag) {
        return record(font, 0, tag);
    }

    static int record(byte[] file, int directory, String tag) {
        int count = (file[directory + 4] & 0xFF) << 8 | file[directory + 5] & 0xFF;
        for (int at = directory + HEADER; at < directory + HEADER + RECORD * count; at += RECORD) {
            if (new String(file, at, 4, StandardCharsets.US_ASCII).equals(tag)) return at;
        }
        throw new IllegalArgumentException("no table " + tag);
    }

    static int get32(byte[] data, int at) {
        return (data[at] & 0xFF) << 24 | (data[at + 1] & 0xFF) << 16 | (data[at + 2] & 0xFF) << 8 | data[at + 3] & 0xFF;
    }

    static void put16(byte[] data, int at, int value) {
        data[at] = (byte) (value >> 8);
        data[at + 1] = (byte) value;
    }

    static void put32(byte[] data, int at, int value) {
        put16(data, at, value >>> 16);
        put16(data, at + 2, value);
    }
}
