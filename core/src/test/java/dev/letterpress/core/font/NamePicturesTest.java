package dev.letterpress.core.font;

import dev.letterpress.core.font.NamePictures.Wanted;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NamePicturesTest {
    private final NamePictures names = new NamePictures();
    private final NamePicture picture = NamePicture.draw(new FakeFace(' ', '~'), "Name", 1, 100);

    private static Wanted wanted(String font) { return new Wanted(new FontEntry(font, font, null, false, false), 3, 100); }

    @Test
    void aNameIsDrawnOnceAndKept() {
        Wanted name = wanted("A");
        assertNull(names.ask(name));
        assertSame(name, names.next());
        names.keep(name, picture);
        assertSame(picture, names.ask(new Wanted(name.entry, 3, 100)));
        assertFalse(names.someWait());
        assertNull(names.ask(new Wanted(name.entry, 2, 100)), "at another scale it is another picture");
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
        assertEquals(NamePictures.MOST_KEPT, names.size());
        for (int i = 0; i < NamePictures.TICKS_KEPT; i++) names.tick();
        assertEquals(NamePictures.MOST_KEPT, names.size());
        names.tick();
        assertEquals(0, names.size());
        assertTrue(!names.someWait());
    }
}
