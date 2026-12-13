package dev.letterpress.modern;

//? if <1.20.5 {
/*import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.GlyphSet;

*///?}
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class ModernFonts {
    public interface Refreshable {
        void letterpress$refresh();
    }

    private static final Set<Refreshable> FONT_SETS = Collections.newSetFromMap(new WeakHashMap<Refreshable, Boolean>());

    private ModernFonts() {}

    // A text that names the font "uniform" keeps it, such as the letters of the settings menu that are not Latin.
    public static boolean replaces(Object fontId) {
        //? if >=1.20.5 {
        return String.valueOf(fontId).equals("minecraft:default");
        //?} else {
        /*return String.valueOf(fontId).equals("minecraft:default") || isUniform(fontId);
        *///?}
    }

    //? if <1.20.5 {
    /*// With the option "Force Unicode Font" the game draws all text with "uniform", and then it is the player's font as well.
    private static boolean uniformForAll;

    public static boolean isUniform(Object fontId) {
        return String.valueOf(fontId).equals("minecraft:uniform");
    }

    public static GlyphSet glyphsOf(boolean uniform) {
        return uniform && !uniformForAll ? null : Letterpress.glyphs();
    }

    static boolean uniformChanged(boolean forAll) {
        boolean changed = uniformForAll != forAll;
        uniformForAll = forAll;
        return changed;
    }
    *///?}

    public static synchronized void track(Refreshable fontSet) {
        FONT_SETS.add(fontSet);
    }

    public static synchronized void refreshAll() {
        for (Refreshable fontSet : FONT_SETS.toArray(new Refreshable[0])) fontSet.letterpress$refresh();
    }
}
