package dev.letterpress.core.font;

public interface Face {
    boolean has(int codePoint);

    Measures measure(int codePoint, int style);

    Outline outline(int codePoint, int style);

    Outline line(String text);

    byte[] cover(Outline outline, float cut, int width, int height);
}
