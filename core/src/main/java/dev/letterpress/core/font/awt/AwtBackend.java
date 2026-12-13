package dev.letterpress.core.font.awt;

import dev.letterpress.core.Platform;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.Face;
import dev.letterpress.core.font.FontBackend;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.FontFileCheck;
import dev.letterpress.core.font.FontNames;
import dev.letterpress.core.font.GlyphSet;
import dev.letterpress.core.font.LatinText;
import dev.letterpress.core.font.RaisedFace;
import dev.letterpress.core.font.StyleWords;
import dev.letterpress.core.font.SystemFontFiles;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class AwtBackend implements FontBackend {
    private static final List<String> EXTENSIONS = Arrays.asList(".ttf", ".otf", ".ttc", ".otc");
    private static final List<String> JVM_COMPOSITES = Arrays.asList("dialog", "dialoginput", "sansserif", "serif", "monospaced");
    private static final int MAX_FILES = 512;
    private static final Method CREATE_FONTS_SINCE_JAVA_9 = createFontsMethod();

    /** The text of the game is mostly made of these. */
    private static final String LATIN = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    /** A font of which the family is not known yet, because that can depend on the other fonts. */
    private static final class Named {
        final Font font;
        final String face, family, fileName;
        final FontNames names;
        final boolean latin, madeForLatin, own;

        Named(Font font, String fileName, FontNames names, boolean own) {
            this.font = font;
            this.face = FontNames.singleLine(font.getFontName(Locale.ENGLISH));
            this.family = FontNames.singleLine(font.getFamily(Locale.ENGLISH));
            this.fileName = fileName;
            this.names = names;
            this.latin = font.canDisplayUpTo(LATIN) < 0;
            this.madeForLatin = latin && LatinText.isMadeForIt(font::canDisplay);
            this.own = own;
        }

        boolean hasName() { return !face.isEmpty() && !family.isEmpty(); }

        /** The family of the file, or the one of Java, which then can still have the weight in it. */
        String statedFamily() { return names != null && names.family != null ? names.family : family; }

        boolean isStated() { return names != null && names.family != null; }
    }

    private static final class Scan {
        final List<Named> named = new ArrayList<Named>();
        final Map<Font, FontEntry> before = new IdentityHashMap<Font, FontEntry>();
        final Map<Font, Named> namedByFont = new IdentityHashMap<Font, Named>();
        final Map<FontEntry, Font> fonts = new IdentityHashMap<FontEntry, Font>();
        final List<FontEntry> entries = new ArrayList<FontEntry>();
        final Map<String, String> rejected = new TreeMap<String, String>();

        /** Opens every file of the fonts of the system, so only when there is a font that no scan saw before. */
        SystemFontFiles files;

        SystemFontFiles files() {
            if (files == null) files = SystemFontFiles.read();
            return files;
        }

        void add(Named font) {
            named.add(font);
            namedByFont.put(font.font, font);
        }

        void add(FontEntry entry, Font font) {
            entries.add(entry);
            fonts.put(entry, font);
        }
    }

    private final Platform platform;
    private final File fontsDir;
    private Map<FontEntry, Font> fonts = Collections.emptyMap();
    private Map<String, Font[]> fontsByFileStamp = new HashMap<String, Font[]>();
    /** Of the last scan: the JVM gives the same font each time. */
    private Map<Font, Named> namedByFont = Collections.emptyMap();
    private Set<String> scannedStamps;

    public AwtBackend(Platform platform, File fontsDir) {
        this.platform = platform;
        this.fontsDir = fontsDir;
    }

    private static Method createFontsMethod() {
        try {
            return Font.class.getMethod("createFonts", File.class);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    @Override
    public Catalog scan() {
        Scan scan = new Scan();
        for (Map.Entry<FontEntry, Font> known : fonts.entrySet()) scan.before.put(known.getValue(), known.getKey());
        scannedStamps = stamps();
        try {
            scanFolder(scan);
        } catch (Throwable e) {
            platform.warn("Cannot read the fonts folder " + fontsDir, e);
        }
        try {
            scanSystem(scan);
        } catch (Throwable e) {
            platform.warn("Cannot list the fonts of the system", e);
        }
        addFamilies(scan);
        fonts = scan.fonts;
        namedByFont = scan.namedByFont;
        return new Catalog(scan.entries, scan.rejected);
    }

    @Override
    public boolean filesChanged() {
        return !stamps().equals(scannedStamps);
    }

    private Set<String> stamps() {
        Set<String> stamps = new HashSet<String>();
        File[] files = fontsDir.listFiles();
        if (files != null) for (File file : files) if (isFontFile(file)) stamps.add(stamp(file));
        return stamps;
    }

    private static String stamp(File file) {
        return file.getName() + '|' + file.length() + '|' + file.lastModified();
    }

    private void scanSystem(Scan scan) {
        Set<String> seen = new HashSet<String>();
        for (Font font : GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts()) {
            if (JVM_COMPOSITES.contains(font.getFamily(Locale.ENGLISH).toLowerCase(Locale.ROOT))) continue;
            Named named = namedByFont.get(font);
            if (named == null) {
                SystemFontFiles.Found file = scan.files().find(font.getFontName(Locale.ENGLISH), font.getPSName());
                named = new Named(font, null, file == null ? null : file.names, file != null && file.own);
            }
            if (named.hasName() && seen.add(named.face.toLowerCase(Locale.ROOT))) scan.add(named);
        }
    }

    /**
     * A font without a typographic family can have its weight in the name of its family. It goes to the family without the weight if that one is
     * there or if another weight wants to go there too. So "Archivo Black" stays what it is when there is no "Archivo".
     */
    private static void addFamilies(Scan scan) {
        Set<String> stated = new HashSet<String>();
        Map<String, Set<String>> weights = new HashMap<String, Set<String>>();
        for (Named named : scan.named) {
            String family = named.statedFamily().toLowerCase(Locale.ROOT);
            stated.add(family);
            weights.computeIfAbsent(StyleWords.familyOf(family), each -> new HashSet<String>()).add(family);
        }
        for (Named named : scan.named) {
            String family = named.statedFamily(), shorter = StyleWords.familyOf(family), key = shorter.toLowerCase(Locale.ROOT);
            if (!named.isStated() && (stated.contains(key) || weights.get(key).size() > 1)) family = shorter;
            // With the same entry the loader keeps the font open. One of the folder opens again, because a bold file can have come to it.
            FontEntry known = named.fileName == null ? scan.before.get(named.font) : null;
            scan.add(known != null && known.family.equals(family) ? known
                : new FontEntry(named.face, family, named.family, named.fileName, named.names, named.latin, named.madeForLatin,
                    named.own), named.font);
        }
    }

    private void scanFolder(Scan scan) {
        fontsDir.mkdirs();
        File[] files = fontsDir.listFiles();
        if (files == null) return;
        Arrays.sort(files);
        Map<String, Font[]> kept = new HashMap<String, Font[]>();
        int count = 0;
        for (File file : files) {
            if (!isFontFile(file)) continue;
            if (++count > MAX_FILES) {
                platform.warn("The fonts folder has more than " + MAX_FILES + " font files; the rest is left out", null);
                break;
            }
            String name = FontNames.singleLine(file.getName());
            String rejection = addFile(file, name, scan, kept);
            if (rejection != null) scan.rejected.put(name, rejection);
        }
        fontsByFileStamp = kept;
    }

    private String addFile(File file, String name, Scan scan, Map<String, Font[]> kept) {
        String stamp = stamp(file);
        Font[] created = fontsByFileStamp.get(stamp);
        if (created == null) {
            String unsound = FontFileCheck.check(file);
            if (unsound != null) return unsound;
            try {
                created = create(file);
            } catch (Throwable e) {
                platform.warn("The font file " + name + " did not load", e);
                return "not a font that Java can read";
            }
        }
        kept.put(stamp, created);
        boolean hasName = false;
        List<FontNames> names = null;
        for (Font font : created) {
            Named named = namedByFont.get(font);
            if (named == null) {
                if (names == null) names = FontNames.read(file);
                named = new Named(font, name, namesOf(font, names), true);
            }
            if (!named.hasName()) continue;
            scan.add(named);
            hasName = true;
        }
        return hasName ? null : "a font with no name";
    }

    private static boolean isFontFile(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot >= 0 && EXTENSIONS.contains(name.substring(dot).toLowerCase(Locale.ROOT)) && Files.isRegularFile(file.toPath());
    }

    private static Font[] create(File file) throws IOException, FontFormatException, ReflectiveOperationException {
        if (CREATE_FONTS_SINCE_JAVA_9 == null) return new Font[] {Font.createFont(Font.TRUETYPE_FONT, file)};
        try {
            return (Font[]) CREATE_FONTS_SINCE_JAVA_9.invoke(null, file);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof IOException) throw (IOException) cause;
            if (cause instanceof FontFormatException) throw (FontFormatException) cause;
            throw e;
        }
    }

    private static FontNames namesOf(Font font, List<FontNames> names) {
        for (FontNames each : names) if (each.isOf(font.getFontName(Locale.ENGLISH), font.getPSName())) return each;
        return null;
    }

    @Override
    public Face open(FontEntry entry) throws IOException {
        Font regular = fonts.get(entry);
        if (regular == null) throw new IOException("The font " + entry.face + " is not in the catalog");
        Font[] byStyle = new Font[GlyphSet.STYLES];
        for (int style = 0; style < GlyphSet.STYLES; style++) {
            Font fromFile = entry.fromFile() ? fileOfFamily(entry, style) : null;
            byStyle[style] = fromFile != null ? fromFile : style == GlyphSet.REGULAR ? regular : regular.deriveFont(awtStyle(style));
        }
        Face face = new AwtFace(byStyle);
        return entry.startsThin ? RaisedFace.of(face) : face;
    }

    private static int awtStyle(int style) {
        return ((style & GlyphSet.BOLD) != 0 ? Font.BOLD : 0) | ((style & GlyphSet.ITALIC) != 0 ? Font.ITALIC : 0);
    }

    private Font fileOfFamily(FontEntry entry, int style) {
        boolean bold = entry.bold || (style & GlyphSet.BOLD) != 0, italic = entry.italic || (style & GlyphSet.ITALIC) != 0;
        if (bold == entry.bold && italic == entry.italic) return fonts.get(entry);
        FontEntry first = null;
        for (FontEntry e : fonts.keySet()) {
            if (!e.fromFile() || !e.family.equalsIgnoreCase(entry.family) || e.bold != bold || e.italic != italic) continue;
            if (first == null || comesBefore(e, first, entry)) first = e;
        }
        return first == null ? null : fonts.get(first);
    }

    /** The width of the font comes first, then the weight that is nearest to a plain or a bold one. */
    private static boolean comesBefore(FontEntry a, FontEntry b, FontEntry font) {
        int order = Integer.compare(a.distanceFromStyleOf(font), b.distanceFromStyleOf(font));
        return order != 0 ? order < 0 : fileAndFace(a).compareToIgnoreCase(fileAndFace(b)) < 0;
    }

    private static String fileAndFace(FontEntry entry) {
        return entry.fileName + '/' + entry.face;
    }
}
