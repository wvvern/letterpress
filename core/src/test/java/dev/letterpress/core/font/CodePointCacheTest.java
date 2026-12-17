package dev.letterpress.core.font;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CodePointCacheTest {
    private final AtomicInteger made = new AtomicInteger();

    @Test
    void aValueIsMadeOnceForACodePointAndAStyle() {
        CodePointCache<int[]> cache = new CodePointCache<int[]>((codePoint, style) -> {
            made.incrementAndGet();
            return new int[] {codePoint, style};
        });
        int[] first = cache.get('A', GlyphSet.BOLD);
        assertSame(first, cache.get('A', GlyphSet.BOLD));
        assertEquals(1, made.get());
        assertNotSame(first, cache.get('A', GlyphSet.REGULAR));
        assertNotSame(first, cache.get('B', GlyphSet.BOLD));
        assertEquals('A', first[0]);
        assertEquals(GlyphSet.BOLD, first[1]);
        assertSame(cache.get(Character.MAX_CODE_POINT, 3), cache.get(Character.MAX_CODE_POINT, 3));
        assertSame(first, cache.get('A', GlyphSet.BOLD | 4), "only the bits of bold and italic are a style");
    }

    @Test
    void thatNothingCouldBeMadeIsKeptToo() {
        CodePointCache<String> cache = new CodePointCache<String>((codePoint, style) -> {
            made.incrementAndGet();
            return null;
        });
        assertNull(cache.get('A', GlyphSet.REGULAR));
        assertNull(cache.get('A', GlyphSet.REGULAR));
        assertEquals(1, made.get());
    }

    @Test
    void aMakerThatThrowsIsAskedAgain() {
        CodePointCache<String> cache = new CodePointCache<String>((codePoint, style) -> {
            if (made.incrementAndGet() == 1) throw new IllegalStateException("not now");
            return "made";
        });
        assertThrows(IllegalStateException.class, () -> cache.get('A', GlyphSet.REGULAR));
        assertEquals("made", cache.get('A', GlyphSet.REGULAR));
    }

    @Test
    void threadsThatAskAtTheSameTimeGetTheSameValue() throws Exception {
        CodePointCache<Object> cache = new CodePointCache<Object>((codePoint, style) -> {
            made.incrementAndGet();
            return new Object();
        });
        int threads = 8, codePoints = 2000;
        CyclicBarrier start = new CyclicBarrier(threads);
        Set<Object> seen = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>()));
        List<Thread> running = new ArrayList<Thread>();
        List<Throwable> failures = Collections.synchronizedList(new ArrayList<Throwable>());
        for (int t = 0; t < threads; t++) {
            Thread thread = new Thread(() -> {
                try {
                    start.await();
                    for (int cp = 0; cp < codePoints; cp++) seen.add(cache.get(0x4E00 + cp, GlyphSet.REGULAR));
                } catch (Throwable e) {
                    failures.add(e);
                }
            });
            running.add(thread);
            thread.start();
        }
        for (Thread thread : running) thread.join();
        assertEquals(Collections.emptyList(), failures);
        assertEquals(codePoints, seen.size());
        assertEquals(codePoints, made.get());
    }
}
