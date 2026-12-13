package dev.letterpress.modern;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class ModernFonts {
    public interface Refreshable {
        void letterpress$refresh();
    }

    private static final Set<Refreshable> FONT_SETS = Collections.newSetFromMap(new WeakHashMap<Refreshable, Boolean>());

    private ModernFonts() {}

    public static boolean replaces(Object fontId) {
        String id = String.valueOf(fontId);
        return id.equals("minecraft:default") || id.equals("minecraft:uniform");
    }

    public static synchronized void track(Refreshable fontSet) {
        FONT_SETS.add(fontSet);
    }

    public static synchronized void refreshAll() {
        for (Refreshable fontSet : FONT_SETS.toArray(new Refreshable[0])) fontSet.letterpress$refresh();
    }
}
