package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FontFileCheckTest {
    private static final int HEAD_MAGIC = 0x5F0F3CF5, COLLECTION_MAGIC = 0x74746366, WOFF_MAGIC = 0x774F4646;
    private static final int LIST_OF_FONTS = Sfnt.HEADER;

    @TempDir File dir;
    private int files;

    private String check(byte[] data) {
        File file = new File(dir, "font" + files++ + ".ttf");
        try {
            Files.write(file.toPath(), data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return FontFileCheck.check(file);
    }

    private void assertReason(String part, byte[] data) {
        String reason = check(data);
        assertNotNull(reason, "the check accepts what it must reject for: " + part);
        assertTrue(reason.contains(part), reason);
    }

    private static byte[] startingWith(String magic) {
        byte[] data = new byte[4096];
        System.arraycopy(magic.getBytes(StandardCharsets.ISO_8859_1), 0, data, 0, magic.length());
        return data;
    }

    private static Sfnt withoutGlyf() {
        return Sfnt.valid().version(Sfnt.OPENTYPE).without("glyf").without("loca");
    }

    @Test
    void acceptsTrueTypeAndOpenTypeOutlines() {
        assertNull(check(Sfnt.valid().build()));
        assertNull(check(Sfnt.valid().version(0x74727565).build()), "the Apple magic 'true'");
        assertNull(check(withoutGlyf().table("CFF ", new byte[64]).build()));
        assertNull(check(withoutGlyf().table("CFF2", new byte[64]).build()));
        assertNull(check(Sfnt.valid().table("EBDT", new byte[8]).build()), "bitmaps next to outlines are fine");
        assertNull(check(new TestFont("Letterpress Test", "Regular").bytes()), "a font that the font library opens");
    }

    @Test
    void acceptsACollectionWhenEveryFontIsValid() {
        assertNull(check(Sfnt.collection(Sfnt.valid(), Sfnt.valid())));
        byte[] secondBroken = Sfnt.collection(Sfnt.valid(), Sfnt.valid().without("cmap"));
        assertEquals("font 2 of the collection: no 'cmap' table", check(secondBroken));
        byte[] outside = Sfnt.collection(Sfnt.valid());
        Sfnt.put32(outside, LIST_OF_FONTS, outside.length - 4);
        assertEquals("font 1 of the collection: damaged: it points outside the file", check(outside));
        byte[] count = Sfnt.collection(Sfnt.valid());
        Sfnt.put32(count, 8, 0x7FFFFFFF);
        assertReason("the list of fonts", count);
        byte[] none = Sfnt.collection(Sfnt.valid());
        Sfnt.put32(none, 8, 0);
        assertReason("the list of fonts", none);
        byte[] woffInside = Sfnt.collection(Sfnt.valid().version(WOFF_MAGIC));
        assertEquals("font 1 of the collection: " + FontFileCheck.NOT_A_FONT, check(woffInside));
    }

    @Test
    void theFontsOfACollectionShareTables() {
        byte[] file = Sfnt.collection(Sfnt.valid(), Sfnt.valid());
        int first = Sfnt.get32(file, LIST_OF_FONTS), second = Sfnt.get32(file, LIST_OF_FONTS + 4);
        for (String tag : new String[] {"glyf", "loca", "cmap"}) {
            System.arraycopy(file, Sfnt.record(file, first, tag), file, Sfnt.record(file, second, tag), Sfnt.RECORD);
        }
        assertNull(check(file));
    }

    @Test
    void rejectsAWrongMagicNumber() {
        assertEquals(FontFileCheck.NOT_A_FONT, check(new byte[4096]));
        assertEquals(FontFileCheck.NOT_A_FONT, check(startingWith("<html>")));
        assertEquals(FontFileCheck.NOT_A_FONT, check(Sfnt.valid().version(0x00020000).build()));
    }

    @Test
    void rejectsWebFonts() {
        assertEquals(FontFileCheck.WEB_FONT, check(startingWith("wOFF")));
        assertEquals(FontFileCheck.WEB_FONT, check(startingWith("wOF2")));
    }

    @Test
    void rejectsType1Fonts() {
        assertEquals(FontFileCheck.TYPE1_FONT, check(startingWith("%!PS-AdobeFont-1.0")));
        assertEquals(FontFileCheck.TYPE1_FONT, check(startingWith("\u0080\u0001")));
        assertEquals(FontFileCheck.TYPE1_FONT, check(Sfnt.valid().version(0x74797031).build()));
    }

    @Test
    void rejectsFilesThatAreTooSmallOrTooLarge() throws IOException {
        assertEquals(FontFileCheck.TOO_SMALL, check(new byte[0]));
        assertEquals(FontFileCheck.TOO_SMALL, check(Sfnt.valid().padTo(0).build()));
        assertEquals(FontFileCheck.TOO_SMALL, check(Sfnt.valid().padTo(1023).build()));
        assertNull(check(Sfnt.valid().padTo(1024).build()), "1 KiB is enough");
        File large = new File(dir, "large.ttf");
        try (RandomAccessFile out = new RandomAccessFile(large, "rw")) {
            out.write(Sfnt.valid().build());
            out.setLength(FontFileCheck.MAX_SIZE);
        }
        assertNull(FontFileCheck.check(large), "64 MiB is not too large");
        try (RandomAccessFile out = new RandomAccessFile(large, "rw")) {
            out.setLength(FontFileCheck.MAX_SIZE + 1);
        }
        assertEquals(FontFileCheck.TOO_LARGE, FontFileCheck.check(large), "the check does not read 64 MiB to find that out");
    }

    @Test
    void rejectsWhatCannotBeRead() {
        assertEquals(FontFileCheck.UNREADABLE, FontFileCheck.check(new File(dir, "missing.ttf")));
        assertEquals(FontFileCheck.UNREADABLE, FontFileCheck.check(dir));
    }

    @Test
    void rejectsATableDirectoryThatDoesNotFit() {
        byte[] noTables = Sfnt.valid().build();
        Sfnt.put16(noTables, 4, 0);
        assertReason("the table directory", noTables);
        byte[] tooMany = Sfnt.valid().build();
        Sfnt.put16(tooMany, 4, 0xFFFF);
        assertReason("the table directory", tooMany);
        byte[] cutOff = Arrays.copyOf(Sfnt.valid().padTo(0).build(), 1024);
        Sfnt.put16(cutOff, 4, 64);
        assertReason("the table directory", cutOff);
    }

    @Test
    void rejectsATableThatPointsOutsideTheFile() {
        byte[] font = Sfnt.valid().build();
        int cmap = Sfnt.record(font, "cmap");
        Sfnt.put32(font, cmap + Sfnt.RECORD_LENGTH, font.length);
        assertEquals("damaged: the table 'cmap' points outside the file", check(font));
        font = Sfnt.valid().build();
        Sfnt.put32(font, cmap + Sfnt.RECORD_OFFSET, 0xFFFFFFF0);
        assertReason("points outside the file", font);
        font = Sfnt.valid().build();
        Sfnt.put32(font, cmap + Sfnt.RECORD_LENGTH, 0xFFFFFFFF);
        assertReason("points outside the file", font);
        font = Sfnt.valid().build();
        Sfnt.put32(font, cmap + Sfnt.RECORD_OFFSET, font.length - 15);
        assertReason("points outside the file", font);
        Sfnt.put32(font, cmap + Sfnt.RECORD_OFFSET, font.length - 16);
        assertNull(check(font), "a table may end where the file ends");
    }

    @Test
    void rejectsATableThatLiesOnTheTableDirectory() {
        byte[] font = Sfnt.valid().build();
        int cmap = Sfnt.record(font, "cmap"), endOfTheDirectory = Sfnt.HEADER + 8 * Sfnt.RECORD;
        Sfnt.put32(font, cmap + Sfnt.RECORD_OFFSET, 4);
        assertEquals("damaged: the table 'cmap' overlaps the table directory", check(font));
        Sfnt.put32(font, cmap + Sfnt.RECORD_OFFSET, endOfTheDirectory - 1);
        Sfnt.put32(font, cmap + Sfnt.RECORD_LENGTH, 1);
        assertEquals("damaged: the table 'cmap' overlaps the table directory", check(font), "by one byte");
        Sfnt.put32(font, cmap + Sfnt.RECORD_OFFSET, 1500);
        assertNull(check(font));
    }

    @Test
    void rejectsATableOfACollectionThatLiesOnTheDirectoryOfAnotherFontOrOnTheListOfFonts() {
        byte[] file = Sfnt.collection(Sfnt.valid(), Sfnt.valid());
        int first = Sfnt.get32(file, LIST_OF_FONTS), second = Sfnt.get32(file, LIST_OF_FONTS + 4);
        Sfnt.put32(file, Sfnt.record(file, first, "name") + Sfnt.RECORD_OFFSET, second);
        assertEquals("font 1 of the collection: damaged: the table 'name' overlaps the table directory of font 2", check(file));
        file = Sfnt.collection(Sfnt.valid(), Sfnt.valid());
        Sfnt.put32(file, Sfnt.record(file, second, "name") + Sfnt.RECORD_OFFSET, first + 2);
        assertEquals("font 2 of the collection: damaged: the table 'name' overlaps the table directory of font 1", check(file));
        file = Sfnt.collection(Sfnt.valid(), Sfnt.valid());
        Sfnt.put32(file, Sfnt.record(file, second, "name") + Sfnt.RECORD_OFFSET, 4);
        assertEquals("font 2 of the collection: damaged: the table 'name' overlaps the list of fonts", check(file));
    }

    @Test
    void rejectsTableDirectoriesOfACollectionThatLieOnEachOtherOrOnTheListOfFonts() {
        byte[] file = Sfnt.collection(Sfnt.valid(), Sfnt.valid());
        int first = Sfnt.get32(file, LIST_OF_FONTS);
        Sfnt.put32(file, LIST_OF_FONTS + 4, first);
        assertEquals("damaged: the table directory of font 2 overlaps the table directory of font 1", check(file), "one font listed twice");
        int secondFont = Sfnt.TRUETYPE, fontsInTheList = 2, firstFont = LIST_OF_FONTS + 4;
        file = new byte[secondFont + 1024];
        Sfnt.put32(file, 0, COLLECTION_MAGIC);
        Sfnt.put32(file, 8, fontsInTheList);
        Sfnt.put32(file, LIST_OF_FONTS, firstFont);
        Sfnt.put32(file, LIST_OF_FONTS + 4, secondFont);
        Sfnt.put16(file, firstFont + 4, 1);
        Sfnt.put32(file, secondFont, Sfnt.TRUETYPE);
        Sfnt.put16(file, secondFont + 4, 1);
        assertEquals("damaged: the table directory of font 1 overlaps the list of fonts", check(file),
                "the place of the second font in the list is read as the magic number of the first");
    }

    @Test
    void rejectsTablesOfAFontThatShareSomeOfTheirBytes() {
        byte[] font = Sfnt.valid().build();
        int cmap = Sfnt.record(font, "cmap"), glyf = Sfnt.record(font, "glyf"), name = Sfnt.record(font, "name");
        Sfnt.put32(font, glyf + Sfnt.RECORD_OFFSET, Sfnt.get32(font, cmap + Sfnt.RECORD_OFFSET) + 8);
        assertEquals("damaged: the table 'glyf' overlaps the table 'cmap'", check(font));
        font = Sfnt.valid().build();
        Sfnt.put32(font, name + Sfnt.RECORD_OFFSET, Sfnt.get32(font, glyf + Sfnt.RECORD_OFFSET) + 4);
        Sfnt.put32(font, name + Sfnt.RECORD_LENGTH, 4);
        assertEquals("damaged: the table 'name' overlaps the table 'glyf'", check(font), "a table inside another");
        font = Sfnt.valid().build();
        Sfnt.put32(font, name + Sfnt.RECORD_OFFSET, Sfnt.get32(font, cmap + Sfnt.RECORD_OFFSET));
        assertNull(check(font), "two names for the same bytes are one table");
    }

    @Test
    void rejectsAMissingRequiredTable() {
        for (String tag : new String[] {"cmap", "head", "hhea", "hmtx", "maxp", "name"}) {
            assertEquals("no '" + tag + "' table", check(Sfnt.valid().without(tag).build()));
        }
        assertEquals("no 'loca' table", check(Sfnt.valid().without("loca").build()));
        assertReason("is empty", Sfnt.valid().table("cmap", new byte[0]).build());
    }

    @Test
    void rejectsATableListedTwice() {
        byte[] font = Sfnt.valid().build();
        System.arraycopy(font, Sfnt.record(font, "cmap"), font, Sfnt.record(font, "glyf"), 4);
        assertReason("is there twice", font);
    }

    @Test
    void rejectsFontsWithoutOutlines() {
        assertEquals(FontFileCheck.BITMAP_ONLY, check(withoutGlyf().table("EBDT", new byte[8]).table("EBLC", new byte[8]).build()));
        assertEquals(FontFileCheck.BITMAP_ONLY, check(withoutGlyf().table("sbix", new byte[8]).build()));
        assertEquals(FontFileCheck.NO_OUTLINES, check(withoutGlyf().build()));
    }

    @Test
    void rejectsOutlineTablesThatAreEmpty() {
        assertEquals(FontFileCheck.NO_OUTLINES, check(Sfnt.valid().table("glyf", new byte[0]).table("loca", new byte[0]).build()));
        byte[] emptyWhereTheFileEnds = Sfnt.valid().padTo(0).table("name", new byte[2048]).build();
        for (String tag : new String[] {"glyf", "loca"}) {
            Sfnt.put32(emptyWhereTheFileEnds, Sfnt.record(emptyWhereTheFileEnds, tag) + Sfnt.RECORD_OFFSET, emptyWhereTheFileEnds.length);
            Sfnt.put32(emptyWhereTheFileEnds, Sfnt.record(emptyWhereTheFileEnds, tag) + Sfnt.RECORD_LENGTH, 0);
        }
        assertEquals(FontFileCheck.NO_OUTLINES, check(emptyWhereTheFileEnds));
        assertEquals(FontFileCheck.NO_OUTLINES, check(withoutGlyf().table("CFF ", new byte[0]).build()));
        assertEquals(FontFileCheck.BITMAP_ONLY, check(withoutGlyf().table("CFF2", new byte[0]).table("EBDT", new byte[8]).build()));
        assertReason("the table 'glyf' or 'loca' is empty", Sfnt.valid().table("loca", new byte[0]).build());
        assertReason("the table 'glyf' or 'loca' is empty", Sfnt.valid().table("glyf", new byte[0]).table("CFF ", new byte[64]).build());
    }

    @Test
    void rejectsAWrongHead() {
        assertReason("wrong magic number", Sfnt.valid().table("head", Sfnt.head(HEAD_MAGIC - 1, 1000)).build());
        assertReason("15 units in an em", Sfnt.valid().table("head", Sfnt.head(HEAD_MAGIC, 15)).build());
        assertReason("16385 units in an em", Sfnt.valid().table("head", Sfnt.head(HEAD_MAGIC, 16385)).build());
        assertNull(check(Sfnt.valid().table("head", Sfnt.head(HEAD_MAGIC, 16)).build()));
        assertNull(check(Sfnt.valid().table("head", Sfnt.head(HEAD_MAGIC, 16384)).build()));
        assertReason("'head' is too short", Sfnt.valid().table("head", new byte[20]).build());
    }

    @Test
    void rejectsWrongGlyphCounts() {
        assertReason("no glyphs", Sfnt.valid().table("maxp", Sfnt.maxp(0)).build());
        assertReason("'maxp' is too short", Sfnt.valid().table("maxp", new byte[4]).build());
        assertReason("0 advances for 3 glyphs", Sfnt.valid().table("hhea", Sfnt.hhea(0)).build());
        assertReason("4 advances for 3 glyphs", Sfnt.valid().table("hhea", Sfnt.hhea(4)).build());
        assertNull(check(Sfnt.valid().table("hhea", Sfnt.hhea(1)).build()));
        assertReason("'hhea' is too short", Sfnt.valid().table("hhea", new byte[34]).build());
        assertReason("'hmtx' is too short", Sfnt.valid().table("hmtx", new byte[8]).build());
    }

    @Test
    void theMenuSaysAShortReason() {
        assertEquals(LayerStatus.Reason.WEB_FONT, FontFileCheck.reasonOf(FontFileCheck.WEB_FONT));
        assertEquals(LayerStatus.Reason.OLD_FORMAT, FontFileCheck.reasonOf(FontFileCheck.TYPE1_FONT));
        assertEquals(LayerStatus.Reason.ONLY_PIXELS, FontFileCheck.reasonOf("font 2 of the collection: " + FontFileCheck.BITMAP_ONLY));
        assertEquals(LayerStatus.Reason.TOO_LARGE, FontFileCheck.reasonOf(FontFileCheck.TOO_LARGE));
        assertEquals(LayerStatus.Reason.IN_LOG, FontFileCheck.reasonOf(FontFileCheck.UNREADABLE));
        assertEquals(LayerStatus.Reason.DAMAGED, FontFileCheck.reasonOf(FontFileCheck.DAMAGED + "it has no glyphs"));
        assertEquals(LayerStatus.Reason.DAMAGED, FontFileCheck.reasonOf(FontFileCheck.NOT_A_FONT));
    }
}
