package dev.letterpress.core.font;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** The drawn names of the fonts in view, and which of them are still to draw. Its user keeps two threads apart. */
final class NamePictures {
    /** Some pages of the list at its largest. */
    static final int MOST_KEPT = 160;
    static final int TICKS_KEPT = 20;
    private static final int TICKS_WANTED = 2;

    /** An entry is the same object as long as its font is the same. */
    static final class Wanted {
        final FontEntry entry;
        final int scale, room;

        Wanted(FontEntry entry, int scale, int room) {
            this.entry = entry;
            this.scale = scale;
            this.room = room;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Wanted && ((Wanted) o).entry == entry && ((Wanted) o).scale == scale && ((Wanted) o).room == room;
        }

        @Override
        public int hashCode() {
            return 31 * (31 * System.identityHashCode(entry) + scale) + room;
        }
    }

    private final Map<Wanted, Long> waiting = new LinkedHashMap<Wanted, Long>();
    /** The one asked for last is at the end. The value is null for a font that cannot write its name. */
    private final Map<Wanted, NamePicture> kept = new LinkedHashMap<Wanted, NamePicture>(16, 0.75f, true);
    private long now, lastAsked;

    /** Null for a name that is not drawn yet, or never. */
    NamePicture ask(Wanted wanted) {
        lastAsked = now;
        NamePicture picture = kept.get(wanted);
        if (picture == null && !kept.containsKey(wanted)) waiting.put(wanted, now);
        return picture;
    }

    boolean someWait() { return !waiting.isEmpty(); }

    /** The next one that is still in view, or null. */
    Wanted next() {
        Iterator<Map.Entry<Wanted, Long>> all = waiting.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<Wanted, Long> each = all.next();
            all.remove();
            if (now - each.getValue() <= TICKS_WANTED) return each.getKey();
        }
        return null;
    }

    void keep(Wanted wanted, NamePicture picture) {
        waiting.remove(wanted);
        kept.put(wanted, picture);
        if (kept.size() > MOST_KEPT) kept.remove(kept.keySet().iterator().next());
    }

    /** In each client tick. Without a question for a second, the list is closed. */
    void tick() {
        if (++now - lastAsked <= TICKS_KEPT) return;
        kept.clear();
        waiting.clear();
    }

    int size() { return kept.size(); }
}
