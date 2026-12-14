package dev.letterpress.core.menu;

import dev.letterpress.core.Letterpress;
import dev.letterpress.core.config.Config;
import dev.letterpress.core.config.Layer;
import dev.letterpress.core.font.Catalog;
import dev.letterpress.core.font.FontEntry;
import dev.letterpress.core.font.FontFileCheck;
import dev.letterpress.core.font.Language;
import dev.letterpress.settingsui.api.Block;
import dev.letterpress.settingsui.api.Button;
import dev.letterpress.settingsui.api.Control;
import dev.letterpress.settingsui.api.Icon;
import dev.letterpress.settingsui.api.Menu;
import dev.letterpress.settingsui.api.Page;
import dev.letterpress.settingsui.api.Row;
import dev.letterpress.settingsui.api.Text;
import dev.letterpress.settingsui.api.Value;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static dev.letterpress.core.menu.FontMenu.word;

/** The fonts that can be added, each with a text in its own letters. */
final class NewFont {
    private final Letterpress mod;
    private final Menu menu;
    private final FontImages images;
    private final ChosenFonts chosen;
    private final Value<String> search = Value.of("");
    private final Value<Language> language = Value.of(Language.ENGLISH);

    NewFont(Letterpress mod, Menu menu, FontImages images, ChosenFonts chosen) {
        this.mod = mod;
        this.menu = menu;
        this.images = images;
        this.chosen = chosen;
    }

    Page page() {
        Catalog catalog = mod.fonts().catalog();
        List<String> found = catalog.families(language.get(), search.get());
        Set<String> added = added(catalog);
        List<Block> blocks = new ArrayList<Block>();
        if (!found.isEmpty()) blocks.add(Block.rows(found.size(), i -> row(found.get(i), added.contains(found.get(i)))));
        Map<String, String> rejected = catalog.rejectedWith(search.get());
        if (!rejected.isEmpty()) blocks.add(Block.card(rejected(rejected)));
        if (blocks.isEmpty()) blocks.add(Block.empty(word(mod.fonts().scanning() ? "looking" : "nothing_found")));
        return Page.of(blocks).title(word("add")).top(Block.bar(
            Button.of(word("fonts"), () -> menu.go(FontPages.FONTS)).icon(Icon.LEFT), Control.search(word("search"), search),
            Control.picker(language, Arrays.asList(Language.values()), each -> word("language." + each.name().toLowerCase(Locale.ROOT))),
            Button.of(word("open_folder"), this::openFolder).icon(Icon.FOLDER))).bottom();
    }

    private Set<String> added(Catalog catalog) {
        Set<String> added = new HashSet<String>();
        for (Layer layer : mod.config().layers) {
            FontEntry entry = catalog.find(layer.font);
            if (entry != null) added.add(entry.family);
        }
        return added;
    }

    private Row row(String family, boolean added) {
        return Row.of(Text.data(family), added ? Control.note(Icon.CHECK, word("added"))
            : Button.of(word("add.one"), () -> add(family)).icon(Icon.PLUS)).sample(images.sample(family, language.get()));
    }

    private void add(String family) {
        Catalog.Style plain = mod.fonts().catalog().plainStyle(family);
        Layer layer = new Layer(plain == null ? family : plain.layerFont);
        mod.store().edit((Config config) -> config.withLayerAdded(0, layer));
        search.set("");
        chosen.choose(layer);
        menu.go(FontPages.FONTS);
        menu.sayWithUndo(word("added.one", family));
    }

    private static List<Row> rejected(Map<String, String> reasonByFile) {
        List<Row> rows = new ArrayList<Row>();
        for (Map.Entry<String, String> file : reasonByFile.entrySet()) {
            rows.add(Row.of(Text.data(file.getKey()), Control.note(null, ChosenFonts.reason(FontFileCheck.reasonOf(file.getValue())))));
        }
        return rows;
    }

    private void openFolder() {
        if (!mod.fonts().openFolder()) menu.say(Text.data(mod.fonts().folder().getPath()));
    }
}
