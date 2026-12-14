package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.text.Sample;
import dev.letterpress.settingsui.api.Canvas;
import dev.letterpress.settingsui.api.Drawing;
import dev.letterpress.settingsui.api.Image;

/** Text of the game in the font of one layer. */
final class SamplePicture implements Drawing {
    private final Letterpress mod;
    private int layerId;
    private Sample drawn;
    private Image image;

    SamplePicture(Letterpress mod) {
        this.mod = mod;
    }

    SamplePicture of(int layer) {
        layerId = layer;
        return this;
    }

    @Override
    public void draw(Canvas canvas, int width, int height) {
        Sample sample = mod.sample(layerId, width, height, canvas::gameTextWidth);
        if (sample == null) return;
        if (sample != drawn) image = new Image(sample.width, sample.height, sample.argb);
        drawn = sample;
        canvas.image(image, 0, 0, sample.width, sample.height);
        for (Sample.GameText text : sample.gameTexts) canvas.gameText(text.text, text.x, text.y, text.size, text.argb, false);
    }
}
