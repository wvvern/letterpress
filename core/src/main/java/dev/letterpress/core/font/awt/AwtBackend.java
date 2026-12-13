package dev.letterpress.core.font.awt;

import dev.letterpress.core.Platform;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.Face;
import dev.letterpress.core.font.FontBackend;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.FontFileCheck;
import dev.letterpress.core.font.GlyphSet;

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

    private static final class Scan {
        final Map<Font, FontEntry> before = new IdentityHashMap<Font, FontEntry>();
        final Map<FontEntry, Font> fonts = new IdentityHashMap<FontEntry, Font>();
        final List<FontEntry> entries = new ArrayList<FontEntry>();
        final Map<String, String> rejected = new TreeMap<String, String>();

        void add(FontEntry entry, Font font) {
            entries.add(entry);
            fonts.put(entry, font);
        }
    }

    private final Platform platform;
    private final File fontsDir;
    private Map<FontEntry, Font> fonts = Collections.emptyMap();
    private Map<String, Font[]> fontsByFileStamp = new HashMap<String, Font[]>();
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
        fonts = scan.fonts;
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

    private static void scanSystem(Scan scan) {
        Set<String> seen = new HashSet<String>();
        for (Font font : GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts()) {
            // The JVM gives the same font each time, and with the same entry the loader keeps it open.
            FontEntry known = scan.before.get(font), entry = known != null ? known : entry(font, null);
            if (entry == null || JVM_COMPOSITES.contains(entry.family.toLowerCase(Locale.ROOT))) continue;
            if (seen.add(entry.face.toLowerCase(Locale.ROOT))) scan.add(entry, font);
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
            String name = singleLine(file.getName());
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
        boolean named = false;
        for (Font font : created) {
            FontEntry entry = entry(font, name);
            if (entry == null) continue;
            scan.add(entry, font);
            named = true;
        }
        return named ? null : "a font with no name";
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

    private static FontEntry entry(Font font, String fileName) {
        String face = singleLine(font.getFontName(Locale.ENGLISH)), family = singleLine(font.getFamily(Locale.ENGLISH));
        if (face.isEmpty() || family.isEmpty()) return null;
        // AWT does not tell whether a face is bold or italic, so the words of its name do.
        String style = new FontEntry(face, family, fileName, false, false).styleName().toLowerCase(Locale.ROOT);
        boolean bold = style.contains("bold") || style.contains("black") || style.contains("heavy");
        boolean italic = style.contains("italic") || style.contains("oblique");
        return new FontEntry(face, family, fileName, bold, italic);
    }

    private static String singleLine(String name) {
        if (name == null) return "";
        StringBuilder out = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) out.append(Character.isISOControl(name.charAt(i)) ? ' ' : name.charAt(i));
        return out.toString().trim();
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
        return new AwtFace(byStyle);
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
            if (first == null || fileAndFace(e).compareToIgnoreCase(fileAndFace(first)) < 0) first = e;
        }
        return first == null ? null : fonts.get(first);
    }

    private static String fileAndFace(FontEntry entry) {
        return entry.fileName + '/' + entry.face;
    }
}
