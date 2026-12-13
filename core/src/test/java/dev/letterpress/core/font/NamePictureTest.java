package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class NamePictureTest {
    private static final int ROOM = 330;

    private final FakeFace face = new FakeFace(' ', '~');

    private static NamePicture draw(Face face, String name) { return NamePicture.draw(face, name, 3, ROOM); }

    private static int firstRowWithInk(NamePicture picture) {
        for (int i = 0; i < picture.argb.length; i++) if (picture.argb[i] >>> 24 > 128) return i / picture.width;
        return -1;
    }

    @Test
    void everyNameIsAsHighAndItsCapitalsToo() throws java.io.IOException {
        RealFonts real = RealFonts.orNull();
        assumeTrue(real != null, "this machine has no font with Latin letters");
        int drawn = 0;
        for (String family : real.catalog.families()) {
            if (drawn == 20) break;
            NamePicture picture = draw(real.backend.open(real.catalog.plainStyle(family).entry), "HI");
            if (picture == null) continue;
            drawn++;
            assertEquals(14 * 3, picture.height);
            // The middle of capitals that are 21 pixels high.
            assertEquals(11, firstRowWithInk(picture), 3, family);
        }
        assertTrue(drawn > 0);
    }

    @Test
    void theLettersStandOneAfterTheOther() {
        // A capital is 0.7 of the em square, so this one has 10 GUI pixels, and a letter half of it.
        NamePicture one = draw(face, "A"), two = draw(face, "AB");
        assertEquals(15, two.width - one.width, 1);
        assertEquals(0xFFFFFF, two.argb[0] & 0xFFFFFF);
    }

    @Test
    void aLongNameEndsWithDotsInItsRoom() {
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < 60; i++) name.append(i % 7 == 6 ? ' ' : 'x');
        NamePicture picture = draw(face, name.toString());
        assertTrue(picture.width <= ROOM && picture.width > ROOM - 60, "" + picture.width);
    }

    @Test
    void aFontThatCannotWriteItsNameHasNone() {
        assertNotNull(draw(face, "Plain Name"));
        assertNull(draw(face, "\u4f60\u597d"));
        assertNull(draw(new FakeFace(0x590, 0x6FF), "\u0627\u0628"), "letters that join");
        face.blank.add((int) 'N');
        assertNull(draw(face, "Plain Name"), "a letter without a shape");
    }

    @Test
    void aRoomOfNothingGivesNothing() {
        assertNull(NamePicture.draw(face, "Name", 3, 0));
    }
}
