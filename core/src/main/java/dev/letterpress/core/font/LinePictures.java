package dev.letterpress.core.font;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

final class LinePictures {
    static final int MOST_KEPT = 160;
    static final int TICKS_KEPT = 20;
    private static final int TICKS_WANTED = 2;

    static final class Wanted {
        final FontEntry entry;
        final Language language;
        final int em, room;

        Wanted(FontEntry entry, Language language, int em, int room) {
            this.entry = entry;
            this.language = language;
            this.em = em;
            this.room = room;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Wanted)) return false;
            Wanted other = (Wanted) o;
            return other.entry == entry && other.language == language && other.em == em && other.room == room;
        }

        @Override
        public int hashCode() {
            return 31 * (31 * (31 * System.identityHashCode(entry) + Objects.hashCode(language)) + em) + room;
        }
    }

    private final Map<Wanted, Long> waiting = new LinkedHashMap<Wanted, Long>();
    private final Map<Wanted, LinePicture> kept = new LinkedHashMap<Wanted, LinePicture>(16, 0.75f, true);
    private long now, lastAsked;

    LinePicture ask(Wanted wanted) {
        lastAsked = now;
        LinePicture picture = kept.get(wanted);
        if (picture == null && !kept.containsKey(wanted)) waiting.put(wanted, now);
        return picture;
    }

    boolean someWait() { return !waiting.isEmpty(); }

    Wanted next() {
        Iterator<Map.Entry<Wanted, Long>> all = waiting.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<Wanted, Long> each = all.next();
            all.remove();
            if (now - each.getValue() <= TICKS_WANTED) return each.getKey();
        }
        return null;
    }

    void keep(Wanted wanted, LinePicture picture) {
        waiting.remove(wanted);
        kept.put(wanted, picture);
        if (kept.size() > MOST_KEPT) kept.remove(kept.keySet().iterator().next());
    }

    void tick() {
        if (++now - lastAsked <= TICKS_KEPT) return;
        kept.clear();
        waiting.clear();
    }

    int size() { return kept.size(); }
}
