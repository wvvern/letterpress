package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class LinePictureTest {
    private static final int ROOM = 330;

    private final FakeFace face = new FakeFace(' ', '~');

    private static LinePicture draw(Face face, String name) { return LinePicture.draw(face, name, 30f, ROOM); }

    private static int firstRowWithInk(LinePicture picture) {
        for (int i = 0; i < picture.argb.length; i++) if (picture.argb[i] >>> 24 > 128) return i / picture.width;
        return -1;
    }

    @Test
    void theMiddleOfTheCapitalsIsTheMiddleOfThePicture() throws java.io.IOException {
        RealFonts real = RealFonts.orNull();
        assumeTrue(real != null, "this machine has no font with Latin letters");
        int drawn = 0;
        for (String family : real.catalog.families(Language.ENGLISH, "")) {
            if (drawn++ == 20) break;
            LinePicture picture = draw(real.backend.open(real.catalog.plainStyle(family).entry), "HI");
            assertEquals(48, picture.height);
            assertEquals(24 - 0.35 * 30, firstRowWithInk(picture), 5, family);
        }
        assertTrue(drawn > 0);
    }

    @Test
    void theLettersStandOneAfterTheOther() {
        LinePicture one = draw(face, "A"), two = draw(face, "AB");
        assertEquals(15, two.width - one.width, 1);
        assertEquals(0xFFFFFF, two.argb[0] & 0xFFFFFF);
    }

    @Test
    void aLongNameEndsWithDotsInItsRoom() {
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < 60; i++) name.append(i % 7 == 6 ? ' ' : 'x');
        LinePicture picture = draw(face, name.toString());
        assertTrue(picture.width <= ROOM && picture.width > ROOM - 60, "" + picture.width);
    }

    @Test
    void aFontThatCannotWriteItsNameHasNone() {
        assertNotNull(draw(face, "Plain Name"));
        assertNull(draw(face, "\u4f60\u597d"));
        face.blank.add((int) 'N');
        assertNull(draw(face, "N N"), "letters without a shape");
    }

    @Test
    void aRoomOfNothingGivesNothing() {
        assertNull(LinePicture.draw(face, "Name", 30f, 0));
        assertNull(LinePicture.draw(new FakeFace('A', 'z'), "Name", 30f, 2), "no letter and no dots fit");
    }

    @Test
    void lettersThatReachFartherAreSmaller() {
        face.bottom = 1f;
        assertTrue(draw(face, "Name").width < draw(new FakeFace(' ', '~'), "Name").width);
    }
}
