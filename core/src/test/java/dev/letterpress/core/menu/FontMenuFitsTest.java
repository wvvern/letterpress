package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.RecordingPlatform;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.config.Range;
import dev.letterpress.core.config.Tuning;
import dev.letterpress.core.font.LayerStatus;
import dev.letterpress.core.font.TestFonts;
import dev.letterpress.settingsui.testing.TestMenu;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Draws every page at several sizes of the window, with fonts that load and fonts that do not, into build/pictures. */
class FontMenuFitsTest {
    private static final int SCROLLS = 12, MILLIS_TO_DRAW = 200;

    @TempDir Path folder;
    private Letterpress mod;
    private TestMenu menu;

    @ParameterizedTest
    @CsvSource({"640,480", "854,480", "1280,720", "1920,1080", "2560,1440", "3840,2160"})
    void allFits(int width, int height) throws IOException, InterruptedException {
        Config config = Config.defaults().withLayers(Arrays.asList(
            new Layer("Inter", Tuning.DEFAULT.withWeight(20), null), new Layer("Noto Sans CJK JP", Tuning.DEFAULT, Collections.singletonList(
                new Range(0x3040, 0x30FF))), new Layer("Noto Sans Bold"), new Layer("Pixel Operator"), new Layer("Cantarell"),
            new Layer("Old Standard"), new Layer("web.woff"))).withBlocked(Collections.singletonList("Cantarell"));
        TestFonts fonts = TestFonts.real();
        mod = new Letterpress(new RecordingPlatform(folder.toFile()), files -> fonts.backend());
        mod.apply(config);
        menu = new TestMenu(folder, width, height, 2, new FontMenu(mod));
        menu.open(Letterpress.MOD_ID, "fonts");
        Set<String> problems = new TreeSet<String>();
        for (int i = 0; i < config.layers.size(); i++) {
            menu.click(String.valueOf(mod.config().layers.get(i).id));
            check("font" + i, width, problems);
        }
        for (String page : Arrays.asList("fonts/add", "icons", "keys")) {
            menu.open(Letterpress.MOD_ID, page.split("/"));
            check(page.replace('/', '-'), width, problems);
        }
        assertEquals(Collections.emptySet(), problems);
        assertEquals(Collections.emptyList(), menu.log);
        mod.fonts().close();
    }

    private void rest() throws InterruptedException {
        while (loads()) Thread.sleep(2);
        mod.clientTick(true);
        menu.tick();
        // The samples are drawn on other threads.
        Thread.sleep(MILLIS_TO_DRAW);
        menu.tick();
    }

    private boolean loads() {
        if (mod.fonts().scanning()) return true;
        for (LayerStatus status : mod.fonts().status()) if (status.state == LayerStatus.State.LOADING) return true;
        return false;
    }

    private void check(String name, int width, Set<String> problems) throws IOException, InterruptedException {
        rest();
        menu.time += MILLIS_TO_DRAW;
        menu.move(-1, -1).save(name + "-" + width);
        for (int i = 0; i < SCROLLS; i++) {
            for (String overlap : menu.menu().overlaps()) problems.add(name + ": " + overlap);
            for (String cut : menu.menu().cuts()) problems.add(name + ": cut: " + cut);
            menu.wheel(3);
        }
        menu.wheel(-9999);
    }
}
