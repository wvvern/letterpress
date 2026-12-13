package dev.letterpress.core.dev;

import dev.letterpress.core.font.Glyph;
import dev.letterpress.core.font.GlyphSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GlyphReport {
    private static final Pattern ESCAPE = Pattern.compile("\\\\u([0-9A-Fa-f]{4})");

    private GlyphReport() {}

    static String unescaped(String asciiText) {
        Matcher escape = ESCAPE.matcher(asciiText);
        StringBuffer text = new StringBuffer();
        while (escape.find()) {
            char escaped = (char) Integer.parseInt(escape.group(1), 16);
            escape.appendReplacement(text, Matcher.quoteReplacement(String.valueOf(escaped)));
        }
        escape.appendTail(text);
        return text.toString();
    }

    static int codePoints(String text) {
        return text.codePointCount(0, text.length());
    }

    static int codePointsWithGlyph(GlyphSet glyphs, String text) {
        int found = 0;
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
            if (glyphs != null && glyphs.glyph(text.codePointAt(i), GlyphSet.REGULAR) != null) found++;
        }
        return found;
    }

    static List<String> lines(GlyphSet glyphs, String text) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
            int codePoint = text.codePointAt(i);
            Glyph glyph = glyphs == null ? null : glyphs.glyph(codePoint, GlyphSet.REGULAR);
            String name = String.format(Locale.ROOT, "glyph U+%04X", codePoint);
            if (glyph == null) lines.add(name + ": none");
            else lines.add(name + ": advance " + HarnessLog.number(glyph.advance) + ", picture " + glyph.width + " x " + glyph.height);
        }
        lines.add("glyphs: " + codePointsWithGlyph(glyphs, text) + " of " + codePoints(text) + " code points have a glyph"
                + (glyphs == null ? "; the game's own fonts draw everything" : ""));
        return lines;
    }
}
