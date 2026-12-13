package dev.letterpress.core.font;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class TestFont {
    static final float BOX_LEFT = 0.1f, BOX_RIGHT = 0.5f, BOX_TOP = -0.7f, BOX_BOTTOM = 0f;
    private static final int UNITS_PER_EM = 1000, FIRST = ' ';
    private static final int PUSH_ONE_BYTE = 0xB0, POP = 0x21, CALL = 0x2B, FUNCTION = 0x2C, END_FUNCTION = 0x2D;
    private static final int WINDOWS = 3, UNICODE_BMP = 1, ENGLISH_US = 0x409;
    private static final int FAMILY = 1, STYLE = 2, FULL_NAME = 4, POSTSCRIPT_NAME = 6, TYPOGRAPHIC_FAMILY = 16, TYPOGRAPHIC_STYLE = 17;

    private final String family, style;
    private String typographicFamily, typographicStyle;
    private int weight, width = 5;
    private int[] weights;
    private int last = '~';
    private int advance = 600;
    private byte[] fontProgram = new byte[0], glyphProgram = new byte[0];

    TestFont(String family, String style) {
        this.family = family;
        this.style = style;
    }

    /** The names for a family with more than the four styles that each program knows. */
    TestFont typographic(String family, String style) {
        typographicFamily = family;
        typographicStyle = style;
        return this;
    }

    TestFont weight(int value) {
        weight = value;
        return this;
    }

    /** A variable font: the least weight, the one with which it starts and the most. */
    TestFont weights(int... leastFirstMost) {
        weights = leastFirstMost;
        return this;
    }

    TestFont width(int value) {
        width = value;
        return this;
    }

    TestFont lastCodePoint(int value) {
        last = value;
        return this;
    }

    TestFont advance(int unitsOfAThousandInAnEm) {
        advance = unitsOfAThousandInAnEm;
        return this;
    }

    // FreeType stops a hinting program after a million instructions, which this one reaches for every glyph.
    TestFont slowHintingProgram() {
        int pushAndPops = 400_000;
        ByteArrayOutputStream function = new ByteArrayOutputStream();
        function.write(PUSH_ONE_BYTE);
        function.write(0);
        function.write(FUNCTION);
        for (int i = 0; i < pushAndPops; i++) {
            function.write(PUSH_ONE_BYTE);
            function.write(1);
            function.write(POP);
        }
        function.write(END_FUNCTION);
        fontProgram = function.toByteArray();
        glyphProgram = new byte[] {(byte) PUSH_ONE_BYTE, 0, CALL, (byte) PUSH_ONE_BYTE, 0, CALL, (byte) PUSH_ONE_BYTE, 0, CALL};
        return this;
    }

    Sfnt sfnt() {
        boolean bold = style.contains("Bold"), italic = style.contains("Italic");
        int macStyle = (bold ? 1 : 0) | (italic ? 2 : 0), selection = macStyle == 0 ? 0x40 : (bold ? 0x20 : 0) | (italic ? 1 : 0);
        int glyphs = last - FIRST + 2;
        byte[] box = box();
        ByteArrayOutputStream glyf = new ByteArrayOutputStream(), loca = new ByteArrayOutputStream(), hmtx = new ByteArrayOutputStream();
        for (int glyph = 0; glyph < glyphs; glyph++) {
            write(loca, glyf.size());
            boolean space = glyph == 1;
            if (!space) write(glyf, box);
            write(hmtx, (short) advance, (short) (space ? 0 : 100));
        }
        write(loca, glyf.size());
        byte[] os2 = new byte[78];
        Sfnt.put16(os2, 4, weight != 0 ? weight : bold ? 700 : 400);
        Sfnt.put16(os2, 6, width);
        Sfnt.put16(os2, 62, selection);
        Sfnt font = Sfnt.withoutTables().padTo(0)
                .table("OS/2", os2)
                .table("cmap", bytes((short) 0, (short) 1, (short) WINDOWS, (short) UNICODE_BMP, 12,
                        (short) 4, (short) 32, (short) 0, (short) 4, (short) 4, (short) 1, (short) 0,
                        (short) last, (short) 0xFFFF, (short) 0, (short) FIRST, (short) 0xFFFF, (short) (1 - FIRST), (short) 1, (short) 0, (short) 0))
                .table("glyf", glyf.toByteArray())
                .table("head", bytes(0x00010000, 0x00010000, 0, 0x5F0F3CF5, (short) 0x000B, (short) UNITS_PER_EM, 0, 0, 0, 0,
                        (short) 100, (short) 0, (short) 500, (short) 700, (short) macStyle, (short) 8, (short) 2, (short) 1, (short) 0))
                .table("hhea", bytes(0x00010000, (short) 800, (short) -200, (short) 0, (short) advance, (short) 0, (short) 0, (short) 500,
                        (short) 1, (short) 0, (short) 0, (short) 0, (short) 0, (short) 0, (short) 0, (short) 0, (short) glyphs))
                .table("hmtx", hmtx.toByteArray())
                .table("loca", loca.toByteArray())
                .table("maxp", bytes(0x00010000, (short) glyphs, (short) 4, (short) 1, (short) 0, (short) 0, (short) 2, (short) 0, (short) 0,
                        (short) 1, (short) 0, (short) 64, (short) glyphProgram.length, (short) 0, (short) 0))
                .table("name", names())
                .table("post", bytes(0x00030000, 0, (short) -100, (short) 50, 0, 0, 0, 0, 0));
        if (weights != null) {
            font.table("fvar", bytes(0x00010000, (short) 16, (short) 2, (short) 1, (short) 20, (short) 0, (short) 8,
                    0x77676874, weights[0] << 16, weights[1] << 16, weights[2] << 16, (short) 0, (short) 256));
        }
        return fontProgram.length == 0 ? font : font.table("fpgm", fontProgram);
    }

    byte[] bytes() {
        return sfnt().build();
    }

    private byte[] box() {
        byte onCurve = 1;
        byte[] glyph = bytes((short) 1, (short) 100, (short) 0, (short) 500, (short) 700, (short) 3, (short) glyphProgram.length, glyphProgram,
                new byte[] {onCurve, onCurve, onCurve, onCurve},
                (short) 100, (short) 400, (short) 0, (short) -400, (short) 0, (short) 0, (short) 700, (short) 0);
        return Arrays.copyOf(glyph, glyph.length + 3 & ~3);
    }

    private byte[] names() {
        String full = style.equals("Regular") ? family : family + ' ' + style;
        String[] texts = {family, style, full, full.replace(' ', '-'), typographicFamily, typographicStyle};
        int[] ids = {FAMILY, STYLE, FULL_NAME, POSTSCRIPT_NAME, TYPOGRAPHIC_FAMILY, TYPOGRAPHIC_STYLE};
        int count = typographicFamily == null ? 4 : ids.length;
        ByteArrayOutputStream records = new ByteArrayOutputStream(), strings = new ByteArrayOutputStream();
        for (int i = 0; i < count; i++) {
            byte[] text = texts[i].getBytes(StandardCharsets.UTF_16BE);
            write(records, (short) WINDOWS, (short) UNICODE_BMP, (short) ENGLISH_US, (short) ids[i], (short) text.length, (short) strings.size());
            write(strings, text);
        }
        return bytes((short) 0, (short) count, (short) (6 + records.size()), records.toByteArray(), strings.toByteArray());
    }

    private static byte[] bytes(Object... shortsIntsAndArrays) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, shortsIntsAndArrays);
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, Object... shortsIntsAndArrays) {
        try {
            DataOutputStream data = new DataOutputStream(out);
            for (Object part : shortsIntsAndArrays) {
                if (part instanceof Short) data.writeShort((Short) part);
                else if (part instanceof Integer) data.writeInt((Integer) part);
                else data.write((byte[]) part);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
