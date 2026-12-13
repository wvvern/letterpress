package dev.letterpress.core.font;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Which families a player most likely looks for. */
final class FamilyOrder {
    static final int OWN = 0, KNOWN = 1, OTHER = 2, OF_A_SCRIPT = 3, WITHOUT_LATIN = 4;

    private static final Set<String> TEXT_FONTS = new HashSet<String>(Arrays.asList(
        "adwaita mono", "adwaita sans", "arial", "avenir", "avenir next", "bahnschrift", "calibri", "cambria", "candara", "cantarell",
        "cascadia code", "cascadia mono", "century gothic", "comic sans ms", "consolas", "constantia", "corbel", "courier new",
        "dejavu sans", "dejavu sans mono", "dejavu serif", "fira code", "fira mono", "fira sans", "franklin gothic", "futura", "garamond",
        "georgia", "gill sans", "hack", "helvetica", "helvetica neue", "ibm plex mono", "ibm plex sans", "impact", "inter",
        "jetbrains mono", "jetbrainsmono nerd font", "lato", "liberation mono", "liberation sans", "liberation serif", "lucida console",
        "lucida sans unicode", "menlo", "monaco", "montserrat", "noto sans", "noto sans mono", "noto serif", "open sans", "optima",
        "palatino", "palatino linotype", "poppins", "roboto", "roboto mono", "segoe print", "segoe script", "segoe ui", "source code pro",
        "source sans 3", "source sans pro", "source serif 4", "tahoma", "times", "times new roman", "trebuchet ms", "ubuntu",
        "ubuntu mono", "verdana"));

    private FamilyOrder() {}

    static int of(String family, boolean own, boolean latin) {
        String name = family.toLowerCase(Locale.ROOT);
        if (!latin) return WITHOUT_LATIN;
        if (own) return OWN;
        if (TEXT_FONTS.contains(name)) return KNOWN;
        // Noto has a family for each script of the world, and some of them have Latin letters too.
        return name.startsWith("noto ") ? OF_A_SCRIPT : OTHER;
    }
}
