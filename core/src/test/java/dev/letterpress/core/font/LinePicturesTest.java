package dev.letterpress.core.font;

import dev.letterpress.core.font.LinePictures.Wanted;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinePicturesTest {
    private final LinePictures names = new LinePictures();
    private final LinePicture picture = LinePicture.draw(new FakeFace(' ', '~'), "Name", 10, 100);

    private static Wanted wanted(String font) { return new Wanted(new FontEntry(font, font, null, false, false), null, 30, 100); }

    @Test
    void aNameIsDrawnOnceAndKept() {
        Wanted name = wanted("A");
        assertNull(names.ask(name));
        assertSame(name, names.next());
        names.keep(name, picture);
        assertSame(picture, names.ask(new Wanted(name.entry, null, 30, 100)));
        assertFalse(names.someWait());
        assertNull(names.ask(new Wanted(name.entry, null, 20, 100)), "at another size it is another picture");
        assertNull(names.ask(new Wanted(name.entry, Language.ENGLISH, 30, 100)), "the sample is another one than the name");
    }

    @Test
    void aFontThatCannotWriteItsNameIsNotTriedAgain() {
        Wanted name = wanted("A");
        names.ask(name);
        names.keep(names.next(), null);
        assertNull(names.ask(name));
        assertFalse(names.someWait());
    }

    @Test
    void namesThatScrolledAwayAreNotDrawn() {
        for (int i = 0; i < 1000; i++) names.ask(wanted("Font " + i));
        for (int i = 0; i < 3; i++) names.tick();
        Wanted inView = wanted("In view");
        names.ask(inView);
        assertSame(inView, names.next());
        assertFalse(names.someWait());
    }

    @Test
    void onlySomeAreKeptAndNoneAfterTheListIsClosed() {
        for (int i = 0; i < 1000; i++) {
            names.ask(wanted("Font " + i));
            names.keep(names.next(), picture);
        }
        assertEquals(LinePictures.MOST_KEPT, names.size());
        for (int i = 0; i < LinePictures.TICKS_KEPT; i++) names.tick();
        assertEquals(LinePictures.MOST_KEPT, names.size());
        names.tick();
        assertEquals(0, names.size());
        assertTrue(!names.someWait());
    }
}
