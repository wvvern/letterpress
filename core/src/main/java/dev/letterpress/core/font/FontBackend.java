package dev.letterpress.core.font;

import java.io.IOException;

public interface FontBackend {
    Catalog scan();

    Face open(FontEntry entry) throws IOException;
}
