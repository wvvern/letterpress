package dev.letterpress.core.ui;

public interface ScriptPort {
    boolean waiting();

    UiCommand poll();

    void log(String line);

    void fail(String reason);

    void realClick(int[] guiPosition);
}
