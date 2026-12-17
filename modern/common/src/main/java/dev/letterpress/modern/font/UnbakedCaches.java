package dev.letterpress.modern.font;

//? if unbaked_glyph {
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class UnbakedCaches {
    public interface Cache {
        void letterpress$invalidate();
    }

    private static final Set<Cache> CACHES = Collections.newSetFromMap(new WeakHashMap<Cache, Boolean>());

    private UnbakedCaches() {}

    public static synchronized void track(Cache cache) {
        CACHES.add(cache);
    }

    public static synchronized void invalidate() {
        for (Cache cache : CACHES.toArray(new Cache[0])) cache.letterpress$invalidate();
    }
}
//?}
