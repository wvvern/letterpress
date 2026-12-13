package dev.letterpress.core.font;

import java.util.Arrays;
import java.util.List;

/** Fonts with known names for tests of other packages. */
public final class TestFonts {
    private static final List<String> MANY = Arrays.asList("Thin", "ExtraLight", "Light", "Medium", "SemiBold", "Bold", "Black", "Condensed Thin",
        "Condensed Light", "Condensed", "Condensed Medium", "Condensed Bold", "Italic", "Bold Italic");

    private final FakeBackend backend = new FakeBackend();
    private final Face face;

    private TestFonts(Face face) {
        this.face = face;
        family("Cantarell", "", "Bold");
        family("DejaVu Sans", "", "Bold");
        family("Inter", "", "Medium", "Bold", "Italic");
        family("Noto Sans CJK JP", "", "Bold");
        family("Noto Sans", "");
        for (String style : MANY) family("Noto Sans", style);
        backend.font("Pixel Operator", "Pixel Operator", "PixelOperator.ttf", face);
        backend.font("Broken", FakeBackend.BROKEN);
        backend.reject("web.woff", FontFileCheck.WEB_FONT);
    }

    /** Each letter is a box. */
    public static TestFonts boxes() { return new TestFonts(new FakeFace(32, 126)); }

    /** Letters of a font of this computer, else boxes. */
    public static TestFonts real() throws java.io.IOException {
        RealFonts real = RealFonts.orNull();
        return real == null ? boxes() : new TestFonts(real.backend.open(real.entry));
    }

    public TestFonts family(String name, String... styles) {
        for (String style : styles) backend.font((name + ' ' + style).trim(), name, null, face);
        return this;
    }

    public FontBackend backend() { return backend; }
}
