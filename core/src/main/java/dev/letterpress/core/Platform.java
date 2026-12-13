package dev.letterpress.core;

import java.io.File;

// info and warn come from any thread, every other call from the client thread.
public interface Platform {
    String describe();

    File configDir();

    void info(String message);

    void warn(String message, Throwable error);

    void showMessage(String message);

    boolean isKeyDown(Keys.Key key);

    void openSettings();

    String clipboard();

    // False when the game makes bold and italic text itself, from the regular glyphs.
    boolean takesStyledGlyphs();

    // Device pixels in one GUI pixel.
    float guiScale();

    // Called only from Letterpress.clientTick, never while a frame is drawn: the game may close the textures of the glyphs it forgets.
    void refreshFonts();
}
