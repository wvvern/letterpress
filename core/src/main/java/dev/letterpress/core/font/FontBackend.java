package dev.letterpress.core.font;

import java.io.IOException;

public interface FontBackend {
    Catalog scan();

    /** Whether the fonts folder has other files than at the last scan. */
    boolean filesChanged();

    Face open(FontEntry entry) throws IOException;
}
