package dev.letterpress.core.font;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The names in the font files of the system. Java lists the fonts of the system, but does not tell their files or their whole names. */
public final class SystemFontFiles {
    public static final class Found {
        public final FontNames names;
        /** In a folder of the player, not of the system. */
        public final boolean own;

        Found(FontNames names, boolean own) {
            this.names = names;
            this.own = own;
        }
    }

    private static final int MAX_DEPTH = 8, MAX_FILES = 20_000;

    private final Map<String, Found> byFace = new HashMap<String, Found>();
    private int files;

    /** Reads only the names, which takes some milliseconds for hundreds of fonts. */
    public static SystemFontFiles read() {
        SystemFontFiles found = new SystemFontFiles();
        for (File folder : foldersOfThePlayer()) found.add(folder, true);
        for (File folder : foldersOfTheSystem()) found.add(folder, false);
        return found;
    }

    /** Null for a font that is in none of the folders. */
    public Found find(String face, String postScriptName) {
        Found found = byFace.get(face.toLowerCase(Locale.ROOT));
        return found != null || postScriptName == null ? found : byFace.get(postScriptName.toLowerCase(Locale.ROOT));
    }

    void add(File folder, final boolean own) {
        if (!folder.isDirectory()) return;
        try {
            Files.walkFileTree(folder.toPath(), EnumSet.of(FileVisitOption.FOLLOW_LINKS), MAX_DEPTH, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    if (!attributes.isRegularFile() || !isFontName(file.getFileName().toString())) return FileVisitResult.CONTINUE;
                    if (++files > MAX_FILES) return FileVisitResult.TERMINATE;
                    for (FontNames names : FontNames.read(file.toFile())) {
                        Found found = new Found(names, own);
                        for (String face : names.faces) if (!byFace.containsKey(face)) byFace.put(face, found);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override public FileVisitResult visitFileFailed(Path file, IOException e) { return FileVisitResult.CONTINUE; }

                @Override public FileVisitResult postVisitDirectory(Path folder, IOException e) { return FileVisitResult.CONTINUE; }
            });
        } catch (IOException | RuntimeException e) {
            // Without its names a font keeps the family that Java gives.
        }
    }

    /** Whether the name is the one of a file of fonts that Java reads. */
    public static boolean isFontName(String fileName) {
        String name = fileName.toLowerCase(Locale.ROOT);
        return name.endsWith(".ttf") || name.endsWith(".otf") || name.endsWith(".ttc") || name.endsWith(".otc");
    }

    private static List<File> foldersOfThePlayer() {
        List<File> out = new ArrayList<File>();
        String home = System.getProperty("user.home", "");
        add(out, System.getenv("LOCALAPPDATA"), "Microsoft/Windows/Fonts");
        add(out, System.getenv("XDG_DATA_HOME"), "fonts");
        add(out, home, ".local/share/fonts");
        add(out, home, ".fonts");
        add(out, home, "Library/Fonts");
        add(out, "/run/host", "user-fonts");
        return out;
    }

    private static List<File> foldersOfTheSystem() {
        List<File> out = new ArrayList<File>();
        add(out, System.getenv("WINDIR"), "Fonts");
        add(out, "/System/Library", "Fonts");
        add(out, "/Library", "Fonts");
        add(out, "/usr/share", "fonts");
        add(out, "/usr/local/share", "fonts");
        add(out, "/run/host", "fonts");
        add(out, "/run/host", "local-fonts");
        add(out, "/run/current-system/sw/share/X11", "fonts");
        return out;
    }

    private static void add(List<File> out, String parent, String child) {
        if (parent != null && !parent.isEmpty()) out.add(new File(parent, child));
    }
}
