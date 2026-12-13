package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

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
        assertEquals(Arrays.asList("Regular", "Bold", "Italic"), names, "the system face that a file hides has no name of its own");
        assertEquals(Arrays.asList("Inter Regular", "Inter Bold", "Inter Italic"), fonts);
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
        assertEquals(Collections.singletonList("Inter"), catalog.families(Language.ENGLISH, " nTe "));
        assertEquals(catalog.families(), catalog.families(Language.ENGLISH, ""));
        assertTrue(catalog.hasFile("inter"));
        assertFalse(catalog.hasFile("Odd"));
    }

    @Test
    void listsFamiliesFacesAndRejectedFiles() {
        Catalog catalog = new Catalog(Arrays.asList(systemBold, other, systemRegular), Collections.singletonMap("Bad.TTF", "damaged"));
        assertEquals(Arrays.asList("Inter", "Odd"), catalog.families());
        assertEquals(Arrays.asList(systemRegular, systemBold), catalog.faces("inter"));
        assertEquals("damaged", catalog.rejected().get("bad.ttf"), "the case of a file name does not matter");
        assertTrue(Catalog.EMPTY.rejected().isEmpty());
        assertEquals("Bold", systemBold.styleName());
        assertEquals("Regular", new FontEntry("Inter", "Inter", null, false, false).styleName());
    }

    private static Set<Language> languages(boolean latin) { return Collections.singleton(latin ? Language.ENGLISH : Language.OTHER); }

    private static FontEntry of(String family, String oldFamily, String style, boolean latin, boolean own) {
        return new FontEntry(family + ' ' + style, family, oldFamily, null, null, languages(latin), latin, own);
    }

    @Test
    void theStylesGoFromThinToBlackWithTheItalicAndTheNarrowOnesAfter() {
        List<FontEntry> entries = new ArrayList<FontEntry>();
        for (String style : new String[] {"Black", "Bold", "Condensed Thin", "Extra Light", "Italic", "Light", "Medium",
            "Regular", "SemiBold", "Thin"}) {
            entries.add(of("Sans", "Sans", style, true, false));
        }
        Catalog catalog = new Catalog(entries);
        List<String> names = new ArrayList<String>();
        for (Catalog.Style style : catalog.styles("Sans")) names.add(style.name);
        assertEquals(Arrays.asList("Thin", "Extra Light", "Light", "Regular", "Medium", "SemiBold", "Bold", "Black", "Condensed Thin",
            "Italic"), names);
        assertEquals("Regular", catalog.plainStyle("Sans").name);
    }

    @Test
    void withoutARegularOneThePlainStyleIsTheNearestToIt() {
        Catalog catalog = new Catalog(Arrays.asList(of("Sans", "Sans Thin", "Thin", true, false), of("Sans", "Sans Medium", "Medium", true, false),
                of("Sans", "Sans", "Condensed", true, false), of("Sans", "Sans", "Bold", true, false)));
        assertEquals("Medium", catalog.plainStyle("Sans").name);
    }

    @Test
    void theOldNameOfAFamilyStillFindsItsFont() {
        FontEntry light = new FontEntry("Noto Sans Arabic UI Light", "Noto Sans Arabic UI", "Noto Sans Arabic UI Lt", null, null, languages(false),
            false, false);
        FontEntry regular = of("Noto Sans Arabic UI", "Noto Sans Arabic UI", "Regular", false, false);
        Catalog catalog = new Catalog(Arrays.asList(light, regular));
        assertSame(light, catalog.find("Noto Sans Arabic UI Lt"), "in a config of before");
        assertSame(light, catalog.find("Noto Sans Arabic UI Light"));
        assertSame(regular, catalog.find("Noto Sans Arabic UI"));
        assertEquals("Light", light.styleName());
        assertEquals(Collections.singletonList("Noto Sans Arabic UI"), catalog.families(Language.OTHER, "ui lt"));
    }

    @Test
    void eachFamilyIsListedForTheLanguagesThatItWrites() {
        Catalog catalog = new Catalog(Arrays.asList(of("Noto Sans Avestan", "Noto Sans Avestan", "Regular", false, false),
                of("Noto Sans", "Noto Sans", "Regular", true, false)));
        assertEquals(Collections.singletonList("Noto Sans"), catalog.families(Language.ENGLISH, " "));
        assertEquals(Collections.singletonList("Noto Sans"), catalog.families(Language.ENGLISH, "noto"));
        assertEquals(Collections.singletonList("Noto Sans Avestan"), catalog.families(Language.OTHER, ""));
        assertEquals(Collections.emptyList(), catalog.families(Language.GREEK, ""));
    }

    @Test
    void theFontsOfThePlayerComeFirstAndThoseOfOtherScriptsLast() {
        Catalog catalog = new Catalog(Arrays.asList(of("Alpha", "Alpha", "Regular", true, false),
                new FontEntry("Noto Sans Sinhala", "Noto Sans Sinhala", "Noto Sans Sinhala", null, null, languages(true), false, false),
                new FontEntry("My Kana", "My Kana", "My Kana", null, null, languages(true), false, true),
                of("Noto Sans", "Noto Sans", "Regular", true, false), of("Arial", "Arial", "Regular", true, false),
                of("Zeta", "Zeta", "Regular", true, true), of("Abc Icons", "Abc Icons", "Regular", false, true)));
        assertEquals(Arrays.asList("My Kana", "Zeta", "Arial", "Noto Sans", "Alpha", "Noto Sans Sinhala", "Abc Icons"), catalog.families());
        assertEquals(Arrays.asList("My Kana", "Zeta", "Arial", "Noto Sans", "Alpha"), catalog.families(Language.ENGLISH, ""));
        assertEquals(Collections.singletonList("Noto Sans Sinhala"), catalog.families(Language.ENGLISH, "sinhala"));
    }

    @Test
    void aLightFileDoesNotTakeThePlaceOfTheRegularFontOfTheSystem() {
        FontEntry light = new FontEntry("Noto Sans Light", "Noto Sans", "Noto Sans Light", "Light.ttf", null, languages(true), true, true);
        FontEntry regular = of("Noto Sans", "Noto Sans", "Regular", true, false);
        Catalog catalog = new Catalog(Arrays.asList(light, regular));
        assertSame(regular, catalog.find("Noto Sans"));
        assertSame(regular, catalog.plainStyle("Noto Sans").entry);
        assertEquals("Noto Sans Regular", catalog.fontOfFamily("Noto Sans", ""));
    }

    @Test
    void aSavedOldFamilyKeepsItsFontWhenTheFamilyHasAPlainerOne() {
        FontEntry bold = of("Sans", "Sans", "Bold", true, false), condensed = of("Sans", "Sans Condensed", "Condensed", true, false);
        Catalog catalog = new Catalog(Arrays.asList(bold, condensed));
        assertSame(bold, catalog.find("Sans"), "before, only the bold one had this family");
        assertSame(condensed, catalog.plainStyle("Sans").entry);
    }

    @Test
    void twoFontsOfTheSystemWithOneStyleNameAreToldApartByTheirFace() {
        FontEntry text = new FontEntry("Foo Text", "Foo", "Foo Text", null, null, languages(true), true, false);
        FontEntry other = new FontEntry("Foo - Text", "Foo", "Foo Other", null, null, languages(true), true, false);
        List<String> names = new ArrayList<String>();
        for (Catalog.Style style : new Catalog(Arrays.asList(text, other)).styles("Foo")) names.add(style.name);
        assertEquals(Arrays.asList("Text", "Text, Foo Text"), names);
    }
}
