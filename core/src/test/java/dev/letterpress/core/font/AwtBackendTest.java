package dev.letterpress.core.font;

import dev.letterpress.core.font.awt.AwtBackend;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AwtBackendTest {
    private static final String FAMILY = "Letterpress Test";
    private static final float EPS = 2e-3f;
    private static final Projection TO_40_PIXELS_WITH_THE_BASELINE_AT_30 = Projection.plain(40f, 0f, 30f);

    @TempDir File dir;
    private TestPlatform platform;
    private AwtBackend backend;

    @BeforeEach
    void start() {
        platform = new TestPlatform(dir);
        backend = new AwtBackend(platform, dir);
    }

    private void write(String fileName, byte[] content) throws IOException {
        Files.write(new File(dir, fileName).toPath(), content);
    }

    private static long sum(byte[] coverage) {
        long sum = 0;
        for (byte b : coverage) sum += b & 0xFF;
        return sum;
    }

    @Test
    void theFolderGivesItsFontFilesAndNamesTheRejectedOnes() throws IOException {
        write("zeros.ttf", new byte[4096]);
        byte[] woff = new byte[4096];
        System.arraycopy("wOFF".getBytes(StandardCharsets.US_ASCII), 0, woff, 0, 4);
        write("Web.OTF", woff);
        write("fake.ttf", Sfnt.valid().build());
        write("notes.txt", new byte[4096]);
        write("noextension", new TestFont("Not Seen", "Regular").bytes());
        assertTrue(new File(dir, "folder.ttf").mkdir());
        write("folder.ttf/inside.ttf", new TestFont("Not Seen Either", "Regular").bytes());
        write("A Font.TTF", new TestFont(FAMILY, "Regular").bytes());

        Catalog catalog = backend.scan();
        assertEquals(FontFileCheck.NOT_A_FONT, catalog.rejected().get("zeros.ttf"));
        assertEquals(FontFileCheck.WEB_FONT, catalog.rejected().get("Web.OTF"));
        assertNotNull(catalog.rejected().get("fake.ttf"), "the check accepts its structure, and the font library rejects its tables");
        assertEquals(3, catalog.rejected().size(), catalog.rejected().toString());
        assertEquals(1, platform.warnings.size(), platform.warnings.toString());
        assertTrue(platform.warnings.get(0).contains("fake.ttf"), platform.warnings.get(0));
        FontEntry entry = catalog.find("a font.ttf");
        assertNotNull(entry);
        assertEquals("A Font.TTF", entry.fileName);
        assertEquals(FAMILY, entry.face);
        assertEquals(FAMILY, entry.family);
        assertFalse(entry.bold || entry.italic);
        assertSame(entry, catalog.find(FAMILY));
        assertNull(catalog.find("Not Seen"));
        assertNull(catalog.find("Not Seen Either"));
    }

    @Test
    void aFolderThatIsNotThereIsMadeAndIsEmpty() {
        File folder = new File(dir, "letterpress/fonts");
        Catalog catalog = new AwtBackend(platform, folder).scan();
        assertTrue(folder.isDirectory());
        assertTrue(catalog.rejected().isEmpty());
        for (FontEntry entry : catalog.entries()) assertFalse(entry.fromFile());
    }

    @Test
    void aFaceMeasuresAndDrawsItsGlyphsInEmSquares() throws IOException {
        write("test.ttf", new TestFont(FAMILY, "Regular").bytes());
        Face face = backend.open(backend.scan().find("test.ttf"));
        assertTrue(face.has('A') && face.has(' ') && face.has('~'));
        assertFalse(face.has(0x7F) || face.has(0x4E2D) || face.has(0x1F600));
        Measures box = face.measure('A', GlyphSet.REGULAR);
        assertEquals(0.6f, box.advance, EPS);
        assertEquals(TestFont.BOX_LEFT, box.left, EPS);
        assertEquals(TestFont.BOX_TOP, box.top, EPS);
        assertEquals(TestFont.BOX_RIGHT, box.right, EPS);
        assertEquals(TestFont.BOX_BOTTOM, box.bottom, EPS);
        Measures space = face.measure(' ', GlyphSet.REGULAR);
        assertEquals(0.6f, space.advance, EPS);
        assertFalse(space.hasOutline());
        assertNull(face.measure(0x4E2D, GlyphSet.REGULAR));

        int side = 40;
        Outline outline = face.outline('A', GlyphSet.REGULAR).projected(TO_40_PIXELS_WITH_THE_BASELINE_AT_30);
        byte[] coverage = face.cover(outline, 0f, side, side);
        assertEquals(side * side, coverage.length);
        assertEquals(16 * 28 * 255, sum(coverage), "the box of 0.4 x 0.7 em is 16 x 28 whole pixels");
        assertEquals(255, coverage[2 * side + 4] & 0xFF, "its upper left pixel: the baseline row 30 less 28, and 0.1 em");
        assertEquals(0, coverage[1 * side + 4] & 0xFF);
        assertEquals(0, coverage[2 * side + 3] & 0xFF);
        assertEquals(255, coverage[29 * side + 19] & 0xFF, "its lower right pixel");
        assertEquals(0, coverage[30 * side + 19] & 0xFF);
        assertEquals(0, coverage[29 * side + 20] & 0xFF);
        assertEquals(18 * 30 * 255, sum(face.cover(outline.grown(1f), 0f, side, side)), "one pixel more on every side, with square corners");
        assertEquals(14 * 26 * 255, sum(face.cover(outline, 1f, side, side)), "one pixel less on every side");
        assertNull(face.outline(' ', GlyphSet.REGULAR));
        assertNull(face.outline(0x4E2D, GlyphSet.REGULAR));
    }

    @Test
    void pointsThatFellTogetherOnThePixelGridLeaveNoNotchInAGrownOutline() {
        Outline square = new Outline(new float[] {2f, 12f, 12f, 12f, 2f}, new float[] {2f, 2f, 2f, 12f, 12f}, new int[] {5});
        Outline grown = square.grown(1f);
        for (int i = 0; i < grown.x.length; i++) assertFalse(Float.isNaN(grown.x[i]) || Float.isNaN(grown.y[i]), "point " + i);
    }

    @Test
    void aStyleComesFromTheFileOfTheFamilyThatHasItAndElseFromTheFontLibrary() throws IOException {
        write("Test-Regular.ttf", new TestFont(FAMILY, "Regular").advance(600).bytes());
        write("Test-Bold.ttf", new TestFont(FAMILY, "Bold").advance(700).lastCodePoint('Z').bytes());
        write("Other-Italic.ttf", new TestFont("Another Family", "Italic").advance(900).bytes());
        Catalog catalog = backend.scan();
        FontEntry regular = catalog.find(FAMILY), bold = catalog.find(FAMILY + " Bold");
        assertEquals("Test-Regular.ttf", regular.fileName);
        assertEquals("Test-Bold.ttf", bold.fileName);
        assertTrue(bold.bold && !bold.italic && !regular.bold);
        assertTrue(catalog.find("Another Family").italic);
        assertEquals("Bold", bold.styleName());

        Face face = backend.open(regular);
        assertEquals(0.6f, face.measure('A', GlyphSet.REGULAR).advance, EPS);
        assertEquals(0.7f, face.measure('A', GlyphSet.BOLD).advance, EPS, "the bold file");
        assertEquals(0.6f, face.measure('a', GlyphSet.BOLD).advance, EPS, "the bold file does not have it, so the regular one draws it");
        Measures upright = face.measure('A', GlyphSet.REGULAR), slanted = face.measure('A', GlyphSet.ITALIC);
        assertEquals(0.6f, slanted.advance, EPS, "no italic file of this family: the font library slants the regular one");
        assertTrue(slanted.right > upright.right + 0.05f, "the top leans right: " + slanted.right);
        assertNotNull(face.measure('A', GlyphSet.BOLD | GlyphSet.ITALIC));

        Face ofBold = backend.open(bold);
        for (int style = 0; style < 4; style++) assertEquals(0.7f, ofBold.measure('A', style).advance, EPS, "bold stays bold in style " + style);
    }

    @Test
    void namesFromAFontFileAreOneLine() throws IOException {
        write("evil.ttf", new TestFont("Evil\nFamily\u0007", "Regular").bytes());
        boolean fileNameWithALineBreak;
        try {
            write("line\nbreak.ttf", new byte[4096]);
            fileNameWithALineBreak = true;
        } catch (IOException | InvalidPathException e) {
            fileNameWithALineBreak = false;
        }
        Catalog catalog = backend.scan();
        FontEntry entry = catalog.find("evil.ttf");
        assertEquals("Evil Family", entry.family);
        assertEquals("Evil Family", entry.face);
        assertSame(entry, catalog.find("evil family"));
        assumeTrue(fileNameWithALineBreak, "this file system takes no line break in a file name");
        assertEquals(FontFileCheck.NOT_A_FONT, catalog.rejected().get("line break.ttf"), catalog.rejected().toString());
    }

    @Test
    void onlyFontFilesThatCameWentOrChangedCount() throws IOException {
        write("one.ttf", new TestFont(FAMILY, "Regular").bytes());
        assertTrue(backend.filesChanged(), "nothing was read yet");
        backend.scan();
        assertFalse(backend.filesChanged());
        write("notes.txt", new byte[1]);
        assertFalse(backend.filesChanged());
        write("half.ttf", new byte[2000]);
        assertTrue(backend.filesChanged());
        backend.scan();
        assertFalse(backend.filesChanged(), "a rejected file is known too");
        write("half.ttf", new TestFont(FAMILY + " Two", "Regular").bytes());
        assertTrue(backend.filesChanged(), "a file that was not copied to its end yet");
        backend.scan();
        Files.delete(new File(dir, "half.ttf").toPath());
        assertTrue(backend.filesChanged());
    }

    @Test
    void aNewScanKeepsTheEntriesOfTheSystemSoThatTheirFontsStayOpen() {
        Catalog first = backend.scan();
        assumeTrue(!first.entries().isEmpty(), "this machine has no fonts");
        assertEquals(first.entries(), backend.scan().entries());
    }

    @Test
    void aNewScanSeesWhatChangedInTheFolder() throws IOException {
        write("one.ttf", new TestFont("Family One", "Regular").bytes());
        FontEntry one = backend.scan().find("one.ttf");
        write("two.ttf", new TestFont("Family Two", "Regular").bytes());
        Catalog second = backend.scan();
        assertNotNull(second.find("two.ttf"));
        assertNotNull(second.find("Family One"));
        assertThrows(IOException.class, () -> backend.open(one), "an entry of an older scan");
        assertNotNull(backend.open(second.find("one.ttf")).measure('A', GlyphSet.REGULAR));
        Files.delete(new File(dir, "one.ttf").toPath());
        write("two.ttf", new TestFont("Family Three", "Regular").lastCodePoint('z').bytes());
        Catalog third = backend.scan();
        assertNull(third.find("one.ttf"));
        assertNull(third.find("Family One"));
        assertNull(third.find("Family Two"));
        assertEquals("two.ttf", third.find("Family Three").fileName, "the file has other content now");
    }

    @Test
    void theHintingProgramsOfAFontDoNotRun() throws IOException {
        assumeTrue(javaVersion() >= 16, "Java 8 runs the hinting programs of a font when it loads a glyph for its advance");
        int lastCodePoint = 0x2FF;
        write("plain.ttf", new TestFont("Plain", "Regular").lastCodePoint(lastCodePoint).bytes());
        write("slow.ttf", new TestFont("Slow", "Regular").lastCodePoint(lastCodePoint).slowHintingProgram().bytes());
        Catalog catalog = backend.scan();
        assertTrue(catalog.rejected().isEmpty(), catalog.rejected().toString());
        long plain = millisToMeasureAndDrawEveryGlyph(backend.open(catalog.find("plain.ttf")), lastCodePoint);
        long slow = millisToMeasureAndDrawEveryGlyph(backend.open(catalog.find("slow.ttf")), lastCodePoint);
        assertTrue(slow <= 10 * plain + 1000, "a font whose hinting program takes milliseconds for each glyph took " + slow
                + " ms, and the same font with no program took " + plain + " ms");
    }

    private static long millisToMeasureAndDrawEveryGlyph(Face face, int lastCodePoint) {
        long start = System.nanoTime();
        for (int style = 0; style < 4; style++) {
            for (int cp = '!'; cp <= lastCodePoint; cp++) {
                if (!face.has(cp)) continue;
                assertEquals(0.6f, face.measure(cp, style).advance, 0.1f);
                assertTrue(sum(face.cover(face.outline(cp, style).projected(TO_40_PIXELS_WITH_THE_BASELINE_AT_30), 0.5f, 40, 40)) > 0);
            }
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static int javaVersion() {
        String version = System.getProperty("java.specification.version");
        return version.startsWith("1.") ? Integer.parseInt(version.substring(2)) : Integer.parseInt(version);
    }

    @Test
    void theWeightsOfAFamilyAreOneFamily() throws IOException {
        write("a.ttf", new TestFont(FAMILY, "Regular").bytes());
        write("b.ttf", new TestFont(FAMILY + " Lt", "Regular").typographic(FAMILY, "Light").weight(300).bytes());
        write("c.ttf", new TestFont(FAMILY + " Blk", "Regular").typographic(FAMILY, "Black").weight(900).bytes());
        write("d.ttf", new TestFont(FAMILY + " Cond", "Regular").typographic(FAMILY, "Condensed").width(3).bytes());
        Catalog catalog = backend.scan();
        StringBuilder styles = new StringBuilder();
        for (Catalog.Style style : catalog.styles(FAMILY)) styles.append(style.name).append(' ');
        assertEquals("Light Regular Black Condensed ", styles.toString());
        assertEquals("a.ttf", catalog.find(FAMILY).fileName);
        assertEquals("b.ttf", catalog.find(FAMILY + " Lt").fileName);
        assertTrue(catalog.find("c.ttf").bold);
    }

    @Test
    void aFontWithOnlyTheOldNamesGoesToTheFamilyThatIsThere() throws IOException {
        write("a.ttf", new TestFont(FAMILY, "Regular").bytes());
        write("b.ttf", new TestFont(FAMILY + " Thin", "Regular").weight(100).bytes());
        write("c.ttf", new TestFont("Alone Letterpress Black", "Regular").weight(900).bytes());
        write("d.ttf", new TestFont("Two Letterpress Light", "Regular").weight(300).bytes());
        write("e.ttf", new TestFont("Two Letterpress Medium", "Regular").weight(500).bytes());
        Catalog catalog = backend.scan();
        assertEquals(FAMILY, catalog.find("b.ttf").family);
        assertEquals("Thin", catalog.find("b.ttf").styleName());
        assertEquals("Alone Letterpress Black", catalog.find("c.ttf").family, "there is no other font of that family");
        assertEquals("Two Letterpress", catalog.find("d.ttf").family);
        assertEquals("Two Letterpress", catalog.find("e.ttf").family);

        Files.delete(new File(dir, "a.ttf").toPath());
        assertEquals(FAMILY + " Thin", backend.scan().find("b.ttf").family, "the family that it went to is gone");
    }

    @Test
    void theBoldFontThatGoesWithAnotherIsThePlainBoldOneOfItsWidth() throws IOException {
        write("a.ttf", new TestFont(FAMILY, "Regular").bytes());
        write("b.ttf", new TestFont(FAMILY + " Black", "Regular").typographic(FAMILY, "Black").weight(900).advance(900).bytes());
        write("c.ttf", new TestFont(FAMILY + " Cond", "Bold").typographic(FAMILY, "Condensed Bold").width(3).advance(300).bytes());
        write("d.ttf", new TestFont(FAMILY, "Bold").advance(700).bytes());
        assertEquals(0.7f, backend.open(backend.scan().find("a.ttf")).measure('A', GlyphSet.BOLD).advance, EPS);
    }

    @Test
    void aFontWithoutTheLettersOrTheDigitsIsNoLatinOne() throws IOException {
        write("a.ttf", new TestFont(FAMILY, "Regular").bytes());
        write("b.ttf", new TestFont("Digits Letterpress", "Regular").lastCodePoint('9').bytes());
        Catalog catalog = backend.scan();
        assertEquals(Collections.singleton(Language.ENGLISH), catalog.find("a.ttf").languages);
        assertEquals(Collections.singleton(Language.OTHER), catalog.find("b.ttf").languages);
    }

    @Test
    void aCutTakesNothingWhereThePartsOfALetterLieOverEachOther() throws IOException {
        write("a.ttf", new TestFont(FAMILY, "Regular").bytes());
        Face face = backend.open(backend.scan().find("a.ttf"));
        Outline whole = new Outline(new float[] {2f, 18f, 18f, 2f}, new float[] {2f, 2f, 18f, 18f}, new int[] {4});
        Outline parts = new Outline(new float[] {2f, 12f, 12f, 2f, 8f, 18f, 18f, 8f}, new float[] {2f, 2f, 18f, 18f, 2f, 2f, 18f, 18f},
                new int[] {4, 8});
        assertEquals(sum(face.cover(whole, 1f, 20, 20)), sum(face.cover(parts, 1f, 20, 20)));
    }

    @Test
    void anOutlineWithTooManySidesIsNotCut() throws IOException {
        write("a.ttf", new TestFont(FAMILY, "Regular").bytes());
        Face face = backend.open(backend.scan().find("a.ttf"));
        assertNull(face.cover(OuterEdgesTest.comb(4000), 1f, 40, 40));
        assertNotNull(face.cover(OuterEdgesTest.comb(4000), 0f, 40, 40));
    }
}
