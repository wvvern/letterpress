package dev.letterpress.core.dev;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.dev.HarnessQueue.Command;
import dev.letterpress.core.dev.HarnessQueue.Outcome;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.Fonts;
import dev.letterpress.core.font.LayerStatus;

import java.util.ArrayList;
import java.util.List;

final class HarnessFontCommands {
    static final String[] AUTO_FAMILIES = {"Liberation Sans", "DejaVu Sans", "Noto Sans", "Adwaita Sans", "Arial", "Helvetica"};
    static final int SCAN_TICKS = 600;
    static final int LOAD_TICKS = 600;
    // The harness ticks before the core takes a finished stack, so the first settled tick can still show the glyphs of the stack before.
    static final int SETTLED_TICKS = 2;

    private final Letterpress mod;
    private int settledTicks;

    HarnessFontCommands(Letterpress mod) {
        this.mod = mod;
    }

    void enable(boolean enabled) {
        mod.apply(mod.config().withEnabled(enabled));
    }

    Outcome font(Command command) {
        if (!command.arg.equals("auto")) {
            mod.apply(StackEdit.withFont(mod.config(), command.arg));
            return Outcome.DONE;
        }
        Fonts fonts = mod.fonts();
        boolean scanning = fonts.scanning();
        String family = scanning ? null : autoFamily(fonts.catalog());
        if (family != null) {
            HarnessLog.log("font auto: " + family);
            mod.apply(StackEdit.withFont(mod.config(), family));
        } else if (command.retries() < SCAN_TICKS) {
            return Outcome.RETRY;
        } else {
            HarnessLog.fail("font auto: the catalog has no font after " + SCAN_TICKS + " ticks" + (scanning ? ", and the scan still runs" : ""));
        }
        return Outcome.DONE;
    }

    void addLayer(String font) {
        mod.apply(StackEdit.withLayer(mod.config(), font));
    }

    void tune(String sliderAndValue) {
        mod.apply(StackEdit.withTuned(mod.config(), sliderAndValue));
    }

    Outcome waitFonts(Command command) {
        int ticks = command.arg.isEmpty() ? LOAD_TICKS : Integer.parseInt(command.arg);
        if (command.retries() == 0) settledTicks = 0;
        settledTicks = settled(mod.config(), mod.fonts().status(), Letterpress.glyphs() != null) ? settledTicks + 1 : 0;
        if (settledTicks >= SETTLED_TICKS) return Outcome.DONE;
        if (command.retries() < ticks) return Outcome.RETRY;
        HarnessLog.fail("waitfonts: the fonts did not load in " + ticks + " ticks");
        logStatus();
        return Outcome.DONE;
    }

    void logStatus() {
        Fonts fonts = mod.fonts();
        statusLines(mod.config(), fonts.catalog(), fonts.scanning(), fonts.status()).forEach(HarnessLog::log);
        HarnessLog.log("fonts: the game draws with " + (Letterpress.glyphs() == null ? "its own fonts" : "the glyphs of the stack"));
    }

    void logGlyphs(String asciiText) {
        GlyphReport.lines(Letterpress.glyphs(), GlyphReport.unescaped(asciiText)).forEach(HarnessLog::log);
    }

    void expectGlyphs(String asciiText, boolean wantAll) {
        String text = GlyphReport.unescaped(asciiText);
        int found = GlyphReport.codePointsWithGlyph(Letterpress.glyphs(), text), all = GlyphReport.codePoints(text);
        String result = found + " of " + all + " code points have a glyph";
        if (found == (wantAll ? all : 0)) HarnessLog.log("PASS " + result);
        else HarnessLog.fail(result + ", expected " + (wantAll ? "all" : "none"));
    }

    static String autoFamily(Catalog catalog) {
        for (String family : AUTO_FAMILIES) if (!catalog.faces(family).isEmpty()) return family;
        return catalog.families().isEmpty() ? null : catalog.families().get(0);
    }

    static boolean settled(Config config, List<LayerStatus> status, boolean gameHasGlyphs) {
        for (LayerStatus layer : status) if (layer.state == LayerStatus.State.LOADING) return false;
        if (!config.enabled || config.layers.isEmpty()) return !gameHasGlyphs;
        if (status.size() != config.layers.size()) return false;
        boolean anyLayerHasFont = false;
        for (LayerStatus layer : status) anyLayerHasFont |= layer.state == LayerStatus.State.OK;
        return anyLayerHasFont == gameHasGlyphs;
    }

    static List<String> statusLines(Config config, Catalog catalog, boolean scanning, List<LayerStatus> status) {
        List<String> lines = new ArrayList<>();
        lines.add("fonts: catalog " + catalog.entries().size() + " faces in " + catalog.families().size() + " families"
                + (scanning ? ", scanning" : "") + "; " + config.layers.size() + " layers, mod " + (config.enabled ? "on" : "off"));
        for (int i = 0; i < config.layers.size(); i++) {
            String became = i < status.size() ? described(status.get(i)) : "no status";
            lines.add("fonts: layer " + (i + 1) + " \"" + config.layers.get(i).font + "\": " + became);
        }
        return lines;
    }

    private static String described(LayerStatus status) {
        StringBuilder text = new StringBuilder().append(status.state);
        if (status.entry != null) text.append(' ').append(status.entry.face);
        if (status.message != null) text.append(" (").append(status.message).append(')');
        return text.toString();
    }
}
