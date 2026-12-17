package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.font.Language;
import dev.letterpress.core.font.LinePicture;
import dev.letterpress.settingsui.api.Image;
import dev.letterpress.settingsui.api.Row;

import java.util.Map;
import java.util.WeakHashMap;

/** Words in the letters of a font for the rows of the menu. One that is not drawn yet, or cannot be, is null. */
final class FontImages {
    private final Letterpress mod;
    /** The menu sends each new image to the game, so one stays with its picture, and goes when that does. */
    private final Map<LinePicture, Image> images = new WeakHashMap<LinePicture, Image>();

    FontImages(Letterpress mod) {
        this.mod = mod;
    }

    Row.Drawn name(String family) { return (size, room) -> image(mod.fonts().name(family, size, room)); }

    Row.Drawn sample(String family, Language language) { return (size, room) -> image(mod.fonts().sample(family, language, size, room)); }

    private Image image(LinePicture picture) {
        return picture == null ? null : images.computeIfAbsent(picture, each -> new Image(each.width, each.height, each.argb));
    }
}
