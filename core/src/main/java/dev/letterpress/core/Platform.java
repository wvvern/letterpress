package dev.letterpress.core;

import java.io.File;

// info and warn come from any thread, every other call from the client thread.
public interface Platform {
    String describe();

    File configDir();

    void info(String message);

    void warn(String message, Throwable error);

    void showMessage(String message);

    // id: of a key of the keyboard, such as "key.keyboard.f6".
    boolean isKeyDown(String id);

    // button: counted from 0, as GLFW does it.
    boolean isMouseButtonDown(int button);

    // Device pixels in one GUI pixel.
    float guiScale();

    // Called only from Letterpress.clientTick, never while a frame is drawn: the game may close the textures of the glyphs it forgets.
    void refreshFonts();
}
