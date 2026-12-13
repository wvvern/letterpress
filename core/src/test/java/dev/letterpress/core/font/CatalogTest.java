package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogTest {
    private final FontEntry systemRegular = new FontEntry("Inter Regular", "Inter", null, false, false);
    private final FontEntry systemLight = new FontEntry("Inter Light", "Inter", null, false, false);
    private final FontEntry systemBold = new FontEntry("Inter Bold", "Inter", null, true, false);
    private final FontEntry systemItalic = new FontEntry("Inter Italic", "Inter", null, false, true);
    private final FontEntry systemBoldItalic = new FontEntry("Inter Bold Italic", "Inter", null, true, true);
    private final FontEntry fileBold = new FontEntry("Inter Bold", "Inter", "Inter-Bold.ttf", true, false);
    private final FontEntry fileRegular = new FontEntry("Inter Regular", "Inter", "Inter-Regular.ttf", false, false);
    private final FontEntry other = new FontEntry("Inter-Bold.ttf", "Odd", null, false, false);

    @Test
    void aFileNameComesBeforeAFaceName() {
        Catalog catalog = new Catalog(Arrays.asList(other, fileBold, systemBold));
        assertSame(fileBold, catalog.find("inter-bold.ttf"), "the file of that name, not the face that has the name of a file");
        assertSame(other, new Catalog(Arrays.asList(other, systemBold)).find("Inter-Bold.ttf"));
    }

    @Test
    void aFaceNameComesBeforeAFamilyName() {
        FontEntry family = new FontEntry("Other", "Inter Bold", null, false, false);
        Catalog catalog = new Catalog(Arrays.asList(family, systemBold, systemRegular));
        assertSame(systemBold, catalog.find("INTER BOLD"));
    }

    @Test
    void aFamilyNameGivesItsPlainFace() {
        Catalog catalog = new Catalog(Arrays.asList(systemBoldItalic, systemItalic, systemBold, systemLight, systemRegular));
        assertSame(systemRegular, catalog.find("Inter"), "'Regular' before another plain face that sorts first");
        assertSame(systemLight, new Catalog(Arrays.asList(systemBoldItalic, systemBold, systemLight)).find("inter"));
        assertSame(systemBold, new Catalog(Arrays.asList(systemBoldItalic, systemBold)).find("Inter"), "one style before two");
        assertSame(systemItalic, new Catalog(Arrays.asList(systemBoldItalic, systemItalic)).find("Inter"));
        assertSame(systemBoldItalic, new Catalog(Collections.singletonList(systemBoldItalic)).find("Inter"));
    }

    @Test
    void aFontFileComesBeforeASystemFontOfTheSameName() {
        Catalog catalog = new Catalog(Arrays.asList(systemRegular, systemBold, fileBold, fileRegular));
        assertSame(fileBold, catalog.find("Inter Bold"));
        assertSame(fileRegular, catalog.find("Inter"));
        assertSame(systemRegular, new Catalog(Arrays.asList(systemRegular, fileBold)).find("Inter"), "the plain system face before a bold file");
    }

    @Test
    void anUnknownNameGivesNull() {
        Catalog catalog = new Catalog(Arrays.asList(systemRegular, fileBold));
        assertNull(catalog.find("Inte"));
        assertNull(catalog.find(""));
        assertNull(Catalog.EMPTY.find("Inter"));
    }

    @Test
    void aStyleHasTheNameWithWhichALayerFindsIt() {
        Catalog catalog = new Catalog(Arrays.asList(systemRegular, systemBold, fileBold, systemItalic, other));
        List<String> names = new ArrayList<String>(), fonts = new ArrayList<String>();
        for (Catalog.Style style : catalog.styles("inter")) {
            names.add(style.name);
            fonts.add(style.layerFont);
            assertEquals(style, catalog.styleOf(style.layerFont));
        }
        assertEquals(Arrays.asList("Bold", "Italic", "Regular"), names, "the system face that a file hides has no name of its own");
        assertEquals(Arrays.asList("Inter Bold", "Inter Italic", "Inter Regular"), fonts);
        assertEquals("Regular", catalog.styleOf("Inter").name, "a layer with the name of the family");
        assertNull(catalog.styleOf("Not Installed"));
        assertNull(catalog.styleOf(""));
    }

    @Test
    void twoFilesWithOneFaceNameAreTwoStyles() {
        FontEntry copy = new FontEntry("Inter Regular", "Inter", "Copy.ttf", false, false);
        Catalog catalog = new Catalog(Arrays.asList(copy, fileRegular));
        assertEquals("Regular", catalog.styles("Inter").get(0).name);
        assertEquals("Regular, Inter-Regular.ttf", catalog.styles("Inter").get(1).name);
        assertEquals("Inter-Regular.ttf", catalog.styles("Inter").get(1).layerFont);
    }

    @Test
    void anotherFamilyKeepsTheStyleIfItHasIt() {
        Catalog catalog = new Catalog(Arrays.asList(systemRegular, systemBold, new FontEntry("Sans Bold", "Sans", null, true, false),
                new FontEntry("Sans", "Sans", null, false, false), new FontEntry("Mono Light", "Mono", null, false, false)));
        assertEquals("Sans Bold", catalog.fontOfFamily("Sans", "Inter Bold"));
        assertEquals("Sans", catalog.fontOfFamily("Sans", "Inter"));
        assertEquals("Sans", catalog.fontOfFamily("Sans", ""));
        assertEquals("Mono Light", catalog.fontOfFamily("Mono", "Inter Bold"));
    }

    @Test
    void thePlainStyleIsOfTheFamilyAlsoWhenAFaceElsewhereHasItsName() {
        FontEntry elsewhere = new FontEntry("Odd", "Collection", null, false, false);
        Catalog catalog = new Catalog(Arrays.asList(elsewhere, new FontEntry("Odd Bold", "Odd", null, true, false),
                new FontEntry("Odd Regular", "Odd", null, false, false)));
        assertEquals("Odd Regular", catalog.plainStyle("odd").layerFont);
        assertEquals("Odd Regular", catalog.fontOfFamily("Odd", "Collection"));
        assertNull(catalog.plainStyle("Not Installed"));
    }

    @Test
    void familiesAreFoundByAPartOfTheirNameAndKnowTheirFiles() {
        Catalog catalog = new Catalog(Arrays.asList(systemRegular, fileBold, other));
        assertEquals(Collections.singletonList("Inter"), catalog.familiesWith(" nTe "));
        assertEquals(catalog.families(), catalog.familiesWith(""));
        assertTrue(catalog.hasFile("inter"));
        assertFalse(catalog.hasFile("Odd"));
    }

    @Test
    void listsFamiliesFacesAndRejectedFiles() {
        Catalog catalog = new Catalog(Arrays.asList(systemBold, other, systemRegular), Collections.singletonMap("Bad.TTF", "damaged"));
        assertEquals(Arrays.asList("Inter", "Odd"), catalog.families());
        assertEquals(Arrays.asList(systemBold, systemRegular), catalog.faces("inter"));
        assertEquals("damaged", catalog.rejected().get("bad.ttf"), "the case of a file name does not matter");
        assertTrue(Catalog.EMPTY.rejected().isEmpty());
        assertEquals("Bold", systemBold.styleName());
        assertEquals("Regular", new FontEntry("Inter", "Inter", null, false, false).styleName());
    }
}
