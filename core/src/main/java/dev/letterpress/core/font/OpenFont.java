package dev.letterpress.core.font;

import dev.letterpress.core.Platform;

import java.util.Arrays;
import java.util.BitSet;
import java.util.concurrent.atomic.AtomicBoolean;

final class OpenFont {
    private static final String PROBE = "Ag0", STROKE_SAMPLES = "HEnoel";
    // The Hangul fillers and the Braille cell without dots.
    private static final String BLANK_IN_EVERY_FONT = "\u115f\u1160\u3164\uffa0\u2800";
    private static final int PROBE_SIDE = 8, MOST_OTHER_SAMPLES_TRIED = 64;
    private static final Projection PROBE_PROJECTION = Projection.plain(PROBE_SIDE, 0f, PROBE_SIDE);
    private static final int MEASURES_BETWEEN_PROGRESS = 256;

    private final String name;
    private final Face face;
    private final Platform platform;
    private final BitSet codePoints;
    private final CodePointCache<Measures> measures;
    private final Proportions[] proportionsByStyle = new Proportions[GlyphSet.STYLES];
    private String sample;
    private final AtomicBoolean warned = new AtomicBoolean();

    private OpenFont(String name, Face face, Platform platform, BitSet codePoints) {
        this.name = name;
        this.face = face;
        this.platform = platform;
        this.codePoints = codePoints;
        this.measures = new CodePointCache<Measures>(face::measure);
    }

    // The loader thread calls this under the crash guard, so that no face first reaches the font library on a thread of the game.
    static OpenFont load(FontEntry entry, Face face, Platform platform, Runnable progress) {
        OpenFont font = new OpenFont(entry.face, face, platform, codePointsOf(face));
        font.drawProbeInEveryStyle();
        font.measureEveryCodePoint(progress);
        font.leaveOutWhatHasNoShape();
        font.findProportionsOfEveryStyle();
        font.sample = font.textInItsLanguage();
        return font;
    }

    private static BitSet codePointsOf(Face face) {
        BitSet found = new BitSet();
        for (int cp = ' '; cp <= Character.MAX_CODE_POINT; cp++) {
            boolean character = !Character.isISOControl(cp) && (cp < Character.MIN_SURROGATE || cp > Character.MAX_SURROGATE);
            if (character && face.has(cp)) found.set(cp);
        }
        return found;
    }

    private void drawProbeInEveryStyle() {
        for (int style = 0; style < GlyphSet.STYLES; style++) {
            for (int i = 0; i < PROBE.length(); i++) {
                if (!has(PROBE.charAt(i))) continue;
                measure(PROBE.charAt(i), style);
                Outline outline = outline(PROBE.charAt(i), style);
                if (outline != null) cover(outline.projected(PROBE_PROJECTION), 0.5f, PROBE_SIDE, PROBE_SIDE);
            }
        }
    }

    private void findProportionsOfEveryStyle() {
        int[] samples = strokeSamples();
        for (int style = 0; style < GlyphSet.STYLES; style++) proportionsByStyle[style] = Proportions.of(this, style, samples);
    }

    private int[] strokeSamples() {
        int[] samples = new int[STROKE_SAMPLES.length()];
        int count = 0;
        for (int i = 0; i < samples.length; i++) if (has(STROKE_SAMPLES.charAt(i))) samples[count++] = STROKE_SAMPLES.charAt(i);
        if (count > 0) return Arrays.copyOf(samples, count);
        int tried = 0;
        for (int cp = codePoints.nextSetBit(0); cp >= 0 && count < samples.length && tried++ < MOST_OTHER_SAMPLES_TRIED;
             cp = codePoints.nextSetBit(cp + 1)) {
            Measures measured = measure(cp, GlyphSet.REGULAR);
            if (measured != null && measured.hasOutline()) samples[count++] = cp;
        }
        return Arrays.copyOf(samples, count);
    }

    private void measureEveryCodePoint(Runnable progress) {
        int measured = 0;
        for (int cp = codePoints.nextSetBit(0); cp >= 0; cp = codePoints.nextSetBit(cp + 1)) {
            measure(cp, GlyphSet.REGULAR);
            if (++measured % MEASURES_BETWEEN_PROGRESS == 0) progress.run();
        }
    }

    // A font of color pictures, such as one of emoji, gives its glyphs without an outline, also those of digits and spaces. The fonts after it
    // draw these then. A space goes with the letters and digits of its font.
    private void leaveOutWhatHasNoShape() {
        boolean writes = false;
        BitSet spaces = new BitSet();
        for (int cp = codePoints.nextSetBit(0); cp >= 0; cp = codePoints.nextSetBit(cp + 1)) {
            Measures measured = measure(cp, GlyphSet.REGULAR);
            boolean drawn = measured != null && measured.hasOutline();
            if (Character.isSpaceChar(cp)) spaces.set(cp);
            else if (drawn) writes |= Character.isLetterOrDigit(cp);
            else if (needsAShape(cp)) codePoints.clear(cp);
        }
        if (!writes) codePoints.andNot(spaces);
    }

    private static boolean needsAShape(int codePoint) {
        if (BLANK_IN_EVERY_FONT.indexOf(codePoint) >= 0) return false;
        switch (Character.getType(codePoint)) {
            case Character.CONTROL:
            case Character.FORMAT:
            case Character.PRIVATE_USE:
            case Character.NON_SPACING_MARK:
            case Character.ENCLOSING_MARK:
            case Character.COMBINING_SPACING_MARK:
                return false;
            default:
                return true;
        }
    }

    boolean has(int codePoint) {
        return codePoints.get(codePoint);
    }

    Measures measure(int codePoint, int style) {
        return measures.get(codePoint, style);
    }

    /** Whether it draws the capitals or the small letters from A to Z. */
    boolean hasLetters() {
        return hasAll('A', 'Z') || hasAll('a', 'z');
    }

    private boolean hasAll(int first, int last) {
        return codePoints.nextClearBit(first) > last;
    }

    private boolean draws(int codePoint) {
        Measures measured = has(codePoint) ? measure(codePoint, GlyphSet.REGULAR) : null;
        return measured != null && measured.hasOutline();
    }

    private String textInItsLanguage() {
        Language first = Language.of(this::draws).iterator().next();
        return first == Language.ENGLISH ? null : first.sampleOnTheScreen(this::draws);
    }

    /** A text in a language that it writes, or null when that is English. */
    String sample() { return sample; }

    Proportions proportions(int style) {
        return proportionsByStyle[style];
    }

    Outline outline(int codePoint, int style) {
        return face.outline(codePoint, style);
    }

    byte[] cover(Outline outline, float cut, int width, int height) {
        return face.cover(outline, cut, width, height);
    }

    void warnOnce(Throwable error) {
        if (warned.compareAndSet(false, true)) platform.warn("The font " + name + " failed to draw a glyph", error);
    }
}
