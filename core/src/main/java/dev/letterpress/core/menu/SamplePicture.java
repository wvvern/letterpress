package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.text.Sample;
import dev.letterpress.settingsui.api.Canvas;
import dev.letterpress.settingsui.api.Drawing;
import dev.letterpress.settingsui.api.Image;

/** The sample text in the font of one layer. */
final class SamplePicture implements Drawing {
    private static final int LOW_MENU = 240, HIGH_MENU = 400;

    private final Letterpress mod;
    private final int layerId;
    private Sample drawn;
    private Image image;

    SamplePicture(Letterpress mod, int layerId) {
        this.mod = mod;
        this.layerId = layerId;
    }

    @Override
    public float height(float width, float menuHeight) {
        return menuHeight < LOW_MENU ? 52 : menuHeight < HIGH_MENU ? 60 : 76;
    }

    @Override
    public void draw(Canvas canvas, float width, float height) {
        canvas.fill(0, 0, width, height, canvas.color(Canvas.Role.RAISED));
        Sample sample = mod.sample(layerId, width, height, canvas.scale(), canvas::gameTextWidth);
        if (sample == null) return;
        if (sample != drawn) image = new Image(sample.width, sample.height, sample.argb);
        drawn = sample;
        float pixel = 1f / canvas.scale();
        canvas.image("sample", image, 0, 0, sample.width * pixel, sample.height * pixel);
        for (Sample.GameText text : sample.gameTexts) canvas.gameText(text.text, text.x, text.y, text.argb, false);
    }
}
