package dev.letterpress.core.ui;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;

final class EditorDriver {
    final RecordingCanvas canvas;
    final SettingsEditor editor;

    private EditorDriver(SettingsEditor editor, RecordingCanvas canvas) {
        this.editor = editor;
        this.canvas = canvas;
        render();
    }

    static EditorDriver open(EditorHost host, int w, int h) {
        return open(host, new RecordingCanvas(w, h));
    }

    static EditorDriver open(EditorHost host, RecordingCanvas canvas) {
        return open(new SettingsEditor(host, ScreenInput.NONE), canvas);
    }

    static EditorDriver open(SettingsEditor editor, RecordingCanvas canvas) {
        return new EditorDriver(editor, canvas);
    }

    void render() {
        renderAt(-1, -1);
    }

    void renderAt(int x, int y) {
        canvas.clear();
        editor.render(canvas, x, y);
    }

    int[] find(String label) {
        return canvas.find(label);
    }

    Set<String> labels() {
        return canvas.centers.keySet();
    }

    void click(String label) {
        int[] at = find(label);
        assertNotNull(at, "label not drawn: " + label + " (drawn: " + labels() + ")");
        clickAt(at[0], at[1]);
    }

    void clickAt(int x, int y) {
        press(x, y);
        release();
    }

    void press(int x, int y) {
        editor.mousePressed();
        renderAt(x, y);
    }

    void release() {
        editor.mouseReleased();
        render();
    }

    boolean hasWidget(String id) {
        return editor.ui.widgets().containsKey(id);
    }

    Rect widget(String id) {
        Rect area = editor.ui.widgets().get(id);
        assertNotNull(area, "widget not drawn: " + id + " (drawn: " + editor.ui.widgets().keySet() + ")");
        return area;
    }

    void clickWidget(String id) {
        Rect area = widget(id);
        clickAt(area.x + area.w / 2, area.y + area.h / 2);
    }

    int along(String id, float fraction) {
        Rect track = widget(id);
        return track.x + Math.round(fraction * (track.w - 1));
    }

    void slide(String id, float fraction) {
        Rect track = widget(id);
        clickAt(along(id, fraction), track.y + track.h / 2);
    }

    void scrollDownAt(int x, int y) {
        editor.mouseScrolled(-1);
        renderAt(x, y);
    }

    void type(String text) {
        for (char ch : text.toCharArray()) editor.charTyped(ch);
        render();
    }

    void key(UiKey key) {
        editor.keyPressed(key);
        render();
    }
}
