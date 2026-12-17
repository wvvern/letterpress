package dev.letterpress.core.config;

import java.util.Locale;

public final class Range {
    public static final int MAX_CODE_POINT = 0x10FFFF;

    public final int first, last;

    public Range(int first, int last) {
        this.first = codePoint(Math.min(first, last));
        this.last = codePoint(Math.max(first, last));
    }

    private static int codePoint(int value) {
        return Math.max(0, Math.min(MAX_CODE_POINT, value));
    }

    public boolean contains(int codePoint) {
        return codePoint >= first && codePoint <= last;
    }

    /** "U+0000-024F", or "U+0041" for a range of one character. */
    @Override
    public String toString() {
        return "U+" + hex(first) + (last == first ? "" : "-" + hex(last));
    }

    private static String hex(int codePoint) {
        return String.format(Locale.ROOT, "%04X", codePoint);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Range && ((Range) o).first == first && ((Range) o).last == last;
    }

    @Override
    public int hashCode() {
        return first * 31 + last;
    }
}
