# Architecture

Letterpress draws the game's text with fonts of the player's system. It uses a ports-and-adapters layout: almost all logic lives in `core/` with no Minecraft dependencies, and each Minecraft era provides a thin adapter. For build and test instructions, see [development.md](development.md).

| Module | Contents |
|--------|----------|
| `core/` | Plain Java 8. Config, the font stack and its loader, glyph drawing, the text layout of the old `FontRenderer`, the pages of the settings menu (`menu/`), unit tests (`test/`), and the test harness (`src/harness/`). Compiled into every jar, except `src/harness/` (replaced by the no-op `DevMode` stub in `src/release/`). |
| `modern/` | Minecraft 1.16.5 through 26.3 on Fabric, NeoForge, and Forge (up to 1.20.4), Mojang mappings, managed with Stonecutter. `common/` holds the adapter and mixins; loader subprojects contain only the entrypoint and config screen hook. |
| `legacy/` | Minecraft 1.8.9 and 1.12.2 on Forge with MCP mappings. Shared adapter code lives in `legacy/src`; per-version folders in `legacy/versions/<mc>/` hold what differs. |

No single toolchain builds both 1.8.9 Forge and 26.x, so `modern/` and `legacy/` are separate Gradle builds. Both compile `core/src`.

## Ports

- `Platform` is the port to the game: config directory, logging, messages, keys, whether the game takes bold and italic glyphs (`takesStyledGlyphs()`), `guiScale()` and `refreshFonts()`. `info` and `warn` may come from any thread, every other call from the client thread.
- `font/GlyphSet` is what an adapter draws with. `Letterpress.glyphs()` returns the current set, or null when the game's own fonts draw everything. A set is immutable; it is replaced only on the client thread, in `Letterpress.clientTick`, right before `Platform.refreshFonts()`.
- `core/menu` describes the pages of the shared settings menu: `FontMenu` is the mod on the home page, `FontPages` the places, `ChosenFonts` the fonts of the player with `FontSettings` for the one that is chosen, `NewFont` the fonts to add, `SamplePicture` the sample. `Fonts.name` and `Fonts.sample` give a `LinePicture` of words in a font for a row in view, drawn on the thread of the fonts under the crash guard, at most 160 at a time and none once the list is closed. The letters are joined as the font says, so right-to-left and Indic scripts are right too. `Language` says what a font can write, by the letters of a short text. The menu itself is in `settingsui/`, a copy of the library settings-ui that its `tools/sync.py` makes; `python -m tools lint` compares it with `settings-ui.lock`. Never edit the copy here.
- `DevHooks` is what a harness build plugs in (`tick`). `DevMode.hookRan` counts the runs of a mixin hook for the harness. In release jars `DevMode` is a stub that does nothing.
- Each modern jar's mixin list is generated at build time from the compiled classes in the `mixin` package whose names end in `Mixin`, `Accessor`, or `Invoker`; a file that is wrapped in a whole-file version condition gives no class on some nodes. Do not edit the list by hand or place other classes in that package. The legacy jars list the `*.java` files of `legacy/.../mixin/` the same way (`legacy/version.gradle.kts`).
- The icon is in the root of every jar, because the mod list of Forge 1.16.5 to 1.19.2 crashes on a `logoFile` with a folder; `check-jar` enforces it. NeoForge reads `iconFile` from 26.2.
- No loader API is required (including Fabric API). The client tick is a mixin at the end of `Minecraft.tick` (`runTick` on 1.8.9 and 1.12.2).

## Harness and mod

The harness calls the mod, and the mod never names the harness. A release jar has only what the release sources explain:

| Part | Where it lives | What keeps it out of a release jar |
|------|----------------|------------------------------------|
| Core harness | `core/src/harness/` | Release builds do not read the folder. They compile the no-op `DevMode` of `core/src/release/` in its place. |
| Adapter harness (the `harness` packages, `MouseGrabMixin`, the input invokers) | Beside the adapter code, because it needs the same Stonecutter conditions | Release builds exclude the patterns of `harness-sources.txt`. Mod code that names an excluded class does not compile in a release build. |
| Dev-run mixin of Forge 1.16.5 | `modern/forge/dev-1.16.5/` | Only a `runClient` with `-Pharness` reads the folder. |
| Output of harness builds (`-Pharness`) | `build-harness/` of each node, with the Gradle state in `.gradle-harness/` | Both settings files stop a harness build that shares the Gradle state of release builds, because Gradle then leaves deleted classes in `build/`. |

`python -m tools check-jar`, which CI runs on each jar before a release, is the guard behind all of these:

- Each entry must have its source in `core/src/main`, `core/src/release`, or `src/main` of the adapter, less `harness-sources.txt`. The only other entries are the few that the build makes and the shaded Mixin runtime of the legacy jars (`MADE` and `LEGACY_MADE` in `tools/jar_check.py`). Run it in the checkout that built the jar.
- Each name of mod code in the jar, also inside a string or a metadata file, must be in the jar, and nothing may contain the word `harness`.

No check can tell that code in a release source folder is dev code when it does not name the harness.

## Config

`config/letterpress/config.json` holds the `Config`: an `enabled` switch, up to 8 layers, `keepPackGlyphs`, a `blocked` list of font names, and the two key names (`ConfigCodec` is the format reference).

- A change reaches the game only at the end of the next client tick. `Letterpress.apply` and `Letterpress.store` (the settings menu, the toggle key, the harness) and an edit of the file only record the new config, save it, and ask `Fonts` for a new stack when the layers, the blocked list or `keepPackGlyphs` changed. `clientTick` then takes a finished stack, picks the `GlyphSet`, and calls `Platform.refreshFonts()`; no change swaps glyphs while a frame is drawn. A change that turns the mod on, or off and on, with other fonts keeps the game's own fonts on screen until every layer has left the `LOADING` state; a config with no layers shows no glyphs from the next tick.
- The menu and the toggle key change the config through `Letterpress.store()`, which has the steps of Undo. Each move of a slider is shown at once and saved when the player lets go.
- The mod looks at the modification time of the file every 20 client ticks and before each `apply` and toggle. An edit of the file wins over a change that arrives before the edit is loaded: `apply` drops that change, and `config()` then gives the config of the file.
- `config.json` is written to `config.json.part` and moved into place with an atomic move (symbolic links are followed, the permissions of the old file are kept). When no part file can be made or moved, the file is written in place. There is no fsync before the move.
- What this version does not understand (a key, a value, the name of a key) does not stop the file from loading. It takes its default, the log names its place once, and `kept` in the immutable config types carries it into the next save, until the player changes that setting or removes its object. `kept` counts in `equals`, so an edit of only such a setting loads too; an item of a list that is not understood moves behind the others, and a number out of range is moved into it for the game but not in the file.
- `format` is the number of the file format and is left out while it is 1 (`ConfigCodec.FORMAT`). Before the first save over a file with a higher number, the file is copied to `config.format-<number>.json`.
- A file that is not JSON, nests deeper than 64 levels or is over 1 MiB does not load: the settings in memory stay (defaults at start), and the next save first copies it to `config.invalid.json`. Copies never replace each other (`-2`, `-3`). Without its copy the file is not saved over, and the settings menu says "Not saved", as after every save that fails. The JSON reader accepts `//` comments and a byte order mark.
- The name of the key `toggle` comes from `Keys`; `NONE`, the default, turns it off. The key of the menu is the one that all mods with this menu share; a `settings` key of an older file that was not the default moves there once (`Letterpress.moveOldMenuKey`).

## The font stack

The config holds up to 8 layers. A layer is one font with its own `Tuning` (the sliders) and an optional list of code point ranges. A code point goes to the first layer, from the top, that takes it, whose font has it, and for which the layer can make a picture. What no layer draws, the game's own fonts draw: bitmap fonts, resource packs and server packs stay the bottom of every stack. With `keepPackGlyphs` (default on) the private-use code points always stay with the game, because packs draw icons there. Control characters and surrogate code points are never taken.

### Loading

`font/Fonts` is the facade. Nothing on the client thread waits for a font.

1. One daemon thread (the loader) scans the catalog: the system fonts and the files of `config/letterpress/fonts/`. Every 20 client ticks it compares the files of the folder (name, size, time) with those of the last scan, and scans and loads again only when they differ. A system font that is open stays open.
2. `Fonts.request(config)` queues a build; of several requests only the newest builds. A build resolves each layer in the catalog, opens its font, and produces an immutable `Stack`. A layer that fails is skipped and reported in `Fonts.status()`; the other layers load. A font that a layer names is looked up by file name, face name, the old family name that Java gives, then the name of the whole family.
3. `Letterpress.clientTick` takes a finished stack with `Fonts.takeReady()`, asks it for the `GlyphSet` of the current GUI scale, and calls `Platform.refreshFonts()`. A GUI scale change does the same with the stack it already has. See Config for what a config change does before that.
4. A `Glyph` carries its metrics at once. Its picture is drawn on the first `pixels()` call, on the render thread, when the game first shows the character.

`Platform.refreshFonts()` is called only from `Letterpress.clientTick`, never inside a frame, because the game may close the textures of the glyphs it forgets.

### The sample text

`Letterpress.sample` gives the sample of one layer as a picture in real pixels, so the settings show it sharp at any GUI scale, also while the mod is off and in a menu that has letters of its own. The glyphs come from `Stack.startingWith(layer)`: that layer first, then the others in their order.

- `text/Sample` lays the lines out with `LegacyText` and paints glyphs and shadows into the picture, at the largest scale with room for two lines. What no layer draws is in `gameTexts`, for the game to draw over the picture.
- `text/SampleView` paints on a thread of its own, because one sample takes 5 to 10 ms, and of several requests only the newest is painted. The widths of the game's font are asked on the client thread before. While fonts load, the last sample stays.

### Where fonts come from

- The system fonts (`GraphicsEnvironment.getAllFonts`, without the five logical JVM fonts) and the fonts folder. Never a resource pack, a server, a URL or a path from the config: a layer names a font, and a name resolves only in the catalog. The folder is read for `.ttf`, `.otf`, `.ttc` and `.otc` files, at most 512 of them.
- `font/FontFileCheck` reads a file of the fonts folder before the font library does and rejects what is not a sound, plain TrueType or OpenType font; [fonts.md](fonts.md#what-bad-font-means-and-what-the-mod-does-about-it) has the list. The settings show a short reason, and the log the whole one. System fonts are not checked. `SystemFontFiles` reads only their names, weight and width, from the usual font folders of the system.
- Glyph pictures and bounds come from unhinted outlines, which the mod fits to the pixel grid by its own rules (see Glyph geometry). For the advance of a glyph the JVM loads the glyph once more. The mod asks with antialiasing and fractional metrics, with which the JVM from Java 16 on runs no hinting program (`AwtBackendTest.theHintingProgramsOfAFontDoNotRun` loads a font whose hinting program is slow, on Java 16 and later). On Java 8 (Minecraft 1.8.9, 1.12.2 and 1.16.5) the JVM runs the hinting programs of the font there, and AWT has no way to turn that off.
- `font/CrashGuard` writes the name of one font (its file name in the fonts folder, else its face name) to `config/letterpress/loading.guard` before the loader opens it, and deletes the file when the font is open: its character map is read, a few glyphs are measured and drawn in all four styles, and every glyph of the regular style is measured. A guard file found at start means that the game died while that font loaded: the name goes to `Config.blocked` (and the config is saved), and no layer whose font has that name, face name or file name loads until the player unblocks it. If the game ends in the middle of a load, the file stays only when the font made no progress for 20 seconds.
- The guard covers the loading of a font, not the drawing of each glyph picture later, and not the scan of the fonts folder: `Font.createFonts` reads the names and the character map of a file in Java code (seen in the sources of Java 8 and 21), and the native font scaler starts only when a font is measured or drawn.
- The repository and the jars hold no font file (`python -m tools lint` and `check-jar` enforce this). A font that ships with the mod later must be under Apache-2.0, OFL-1.1 or CC0-1.0, unmodified, with its license in the jar; see [fonts.md](fonts.md).

### Glyph geometry

All lengths that an adapter sees are GUI pixels. The origin of a text line is the `y` that the game passes to its draw calls; the baseline of the game's own font is 7 below it.

- `D` is the GUI scale (device pixels in a GUI pixel) and `k = Tuning.pixelate`, limited to `round(D)`. A font pixel is `k` device pixels, so the picture has `R = D / k` font pixels in a GUI pixel (`Glyph.scale`). With `k = 1` text is as sharp as the screen; with `k = D` it has the pixel size of the game's own font.
- Size normalisation: the em square is `Tuning.size * R * 7 / (9 * c)` font pixels, where `c` is the cap height of the font's regular style in em (measured from H, I, E or Z, limited to 0.5 to 1; 1 when the font has none of them). So size 9 puts capital letters 7 GUI pixels high, the cap height of the game's own font, in any font, and one size means one look of capitals across layers.
- `width` scales the outline in x, `slant` shears it (the tangent of the angle). `weight` is a stroke change per side, in em: above 0 it grows the outline by `weight / 100 * g`, where `g` is `(0.22 - stem) / 2` limited to 0.015 to 0.05, so at most 5% of the em square and less for fonts with thick stems; below 0 it cuts `weight / 100 * 0.35 * hair`, where `hair` is the thin stroke of the face. The cut follows only the sides that have no ink beside them (`OuterEdges`), because the polygons of a letter can lie over each other. A glyph with so many sides that this would hold up a frame keeps its own weight. `stem` and `hair` are measured per style from the strokes of `H E n o e l` (or other letters when the font lacks them). With `smoothing` below 100, a stroke thinner than a font pixel is thickened so that it does not come and go with its place on the grid.
- `GlyphSet.BOLD` and `ITALIC` pick the bold and italic faces of the family. For a font of the fonts folder the mod uses the file of the family with that style when there is one; otherwise AWT derives the style, which it synthesizes when the family has none. Each style has its own geometry measures.
- The baseline sits on a font pixel row at `7 + Tuning.baseline`; the pen position and the advance are whole font pixels. The heights of the descenders, x-height, cap height and ascender round to whole pixel rows (`Rows`), and straight edges of the outline move onto the pixel grid (`Snap`). So every glyph lands on the pixel grid and stays sharp with the nearest-texel sampling of the game's font textures. Spacing rounds to whole font pixels by itself, and space that is added comes after the fitted letter, so a letter has the same shape at each spacing from 0 up, and at a high `pixelate` it moves in steps of `k` device pixels.
- `Cell` rounds across the line. The advance is rounded by itself, so characters with equal advances in the font (a monospaced font, the digits of most fonts) stay equally wide. The rooms left and right of the ink are rounded by themselves too, and the width of the ink takes up the difference, by at most a quarter. A single stroke (I, l, 1 without feet) keeps its own rounded width, so strokes do not differ by a pixel, and its two sides share the difference. Letters that do not overlap in the font keep a gap of at least one font pixel; only where that does not fit does the advance grow.
- `Glyph.left` and `Glyph.top` place the picture from the pen position and the line origin. `advance` includes `Tuning.spacing`. `shadowOffset` is `Tuning.shadow` percent of a GUI pixel, rounded to at least one font pixel (0 draws no shadow). `boldOffset` is for adapters where the game makes bold text by drawing a glyph twice.
- A glyph whose picture would be larger than 256 x 256 font pixels has no glyph: the next layer, then the game, draws that character.
- A letter, digit or sign that a font has without an outline counts as missing, and so do the spaces of a font that draws no letter and no digit (`OpenFont.leaveOutWhatHasNoShape`). A font of color pictures, such as one of emoji, has digits and a space of that kind, which would hide every number of the text.
- No setting takes a character away. When the size, a negative weight or the smoothing would leave a picture too faint to see, the glyph is drawn without the cut (and a little thicker, when it is thinner than the samples that Java takes of a pixel) and then dimmed as a whole to the weakest alpha that is still visible; `smoothing` 0 has no such alpha, so the glyph keeps its full strength (`SystemFontTest.noSizeWeightOrSmoothingTakesACharacterAway` tries this with the fonts of the machine).
- A glyph with the advance 0 in its font keeps the advance 0, without spacing. A combining mark stands on the character before it. A mark whose ink starts left of the pen is where its font put it, and keeps the advance of its font (vowel signs that take room have one). A mark that has a cell of its own, with its ink right of the pen, goes back by that cell and has no advance. The regular face decides which of the two a mark is, for every style, because a slant moves ink across the pen. The characters that Unicode calls default-ignorable (joiners, direction marks, the soft hyphen, variation selectors) draw nothing and take no room, whether the font has them or not; only the Hangul fillers stay as the font has them. The game's own font gives only the zero width non-joiner the width 0, and draws a box with a label for the others and a cell for each mark.
- The picture is ARGB, not premultiplied: alpha is the coverage after `smoothing` (100 keeps it, 0 cuts it at one half), and the color is `Tuning.color` moved by `warmth`. The game multiplies it with the text color.

AWT (`java.awt.Font`, `GlyphVector` outlines, `Graphics2D` fills into a `BufferedImage`) is the only font backend, because it is in every JVM from Java 8 to 25 and works headless. Only `core/font/awt` may import it (Checkstyle enforces this). Outlines are taken at 256 px and scaled down, because AWT gives lengths in 1/64 pixel.

## Hooks

### Modern (1.16.5 to 26.3)

The mod adds one `GlyphProvider` to the font set `minecraft:default`, ahead of the game's providers, and the game then lays out, wraps, shadows and draws the text as it does for its own TrueType fonts. The provider returns null when `Letterpress.glyphs()` is null or when the set has no glyph for the code point. `minecraft:uniform` keeps the glyphs of the game, because the settings menu draws its words with it. Before 1.20.5 the option Force Unicode Font makes the game draw all text with that set, so there the provider is in it too and draws only while the option is on (`ModernFonts.glyphsOf`).

`ModernHooks.clientTick` (from `MinecraftMixin`, end of `Minecraft.tick`) calls `Letterpress.clientTick`.

| Family constant | Versions | Glyph API | Provider goes in |
|-----------------|----------|-----------|------------------|
| `raw_glyph` | 1.16.5 to 1.18.2 | `GlyphProvider.getGlyph` returns a `RawGlyph`, which uploads itself to the bound texture | `RawFontSetMixin`: at the return of `FontSet.reload(List)`, at index 0 of the `providers` field |
| `sheet_glyph` | 1.19 to 1.21.4 | `GlyphInfo.bake(Function<SheetGlyphInfo, BakedGlyph>)`, `upload(x, y)` | `SheetFontSetMixin`: at the tail of `FontSet.reload`, in front of the selected providers (`reload(List)` to 1.20.4, `reload(Set<FontOption>)` and `activeProviders` from 1.20.5) |
| `sheet_glyph_gpu` | 1.21.5 to 1.21.8 | the same, with `upload(x, y, GpuTexture)` | as `sheet_glyph` |
| `unbaked_glyph` | 1.21.9 to 26.3 | `UnbakedGlyph.bake(Stitcher)` with a `GlyphBitmap` | `UnbakedFontManagerMixin`: first in the list that `FontManager.createFontSet` gets (a font set has no name from 1.21.9) |

- Raw and sheet put the provider in after the game's selection, not into its list, because the selection asks the first provider for every code point of the font (more than 50 000 with the game's Unifont). The provider takes no part in it (its `getSupportedGlyphs` is empty). The unbaked provider is in the list that the game selects from, so `UnbakedSelection` keeps the result of `FontSet.selectProviders` for the game's providers until the providers or the options of the font set change, and puts the stack's sample code points in its table of widths.
- Each font set that has the provider registers with `ModernFonts.track`. `Platform.refreshFonts` only marks the fonts stale. `ModernPlatform.refreshStaleFonts` runs at the end of that client tick, when no frame is in progress. It calls `ModernFonts.refreshAll`, which makes each font set bake its glyphs again, then `ChatComponent.rescaleChat()` and `Screen.resize` on the open screen (not on the settings menu, which lays out each frame), so that all of them measure with the new glyphs. A text display entity keeps its line breaks until its data changes, because the game caches them in the entity. A refresh inside a frame would close font textures that text of that frame still uses. A screen that loses state when the window is resized loses it at a refresh too; refreshes come only from config changes, the toggle key and a GUI scale change.
    - `raw_glyph`, `sheet_glyph`, `sheet_glyph_gpu`: `FontSet.reload` with no provider to select from, so that it only drops the baked glyphs and the font textures; then the hook puts the providers and the table of widths back.
    - `unbaked_glyph`: `FontSet.reload(Set)` at once; its result for the game's providers is the cached one. Afterwards `UnbakedCaches` invalidates the white glyph that `FontManager` caches for the closed font textures.
- The glyph picture is uploaded as a colored (RGBA) glyph on every version, so that one upload path carries the tint.
- Real bold and italic faces exist on `unbaked_glyph` only. A glyph (`UnbakedLetter`) has up to four pictures, made when the game bakes it. In `createGlyph` it picks the bold, italic or bold italic face from the `Style`, hands the game a style without bold and italic and a bold offset of 0, so that the game's double strike and shear are off, and centers the picture in the upright slot. Without a styled glyph (for example a picture over 256 pixels) the game synthesizes. Bold text is measured with the bold face (`getAdvance(boolean)`); italic text is measured with the regular face, because the game asks for the advance without the italic bit. Below 1.21.9 `BakedGlyph` never sees the style, so the game draws bold as a second draw at `boldOffset` and shears italic itself, with the regular face.
- The debug screen has a GUI scale of its own on 26.3, by default half of the automatic one. Its text is drawn smaller than the rest, and a glyph picture that the game draws smaller loses strokes, because the game samples it with the nearest texel. So `DebugScaleMixin` (`require = 0`) tells `DebugScaledGlyph` the scale of the screen while the game measures and lays out its text, and a glyph then takes its advance and its picture from `GlyphSet.at` of that scale.
- A shadow of 0: the game would draw the shadow behind the letter itself, where it darkens the smooth edges. On `unbaked_glyph` the glyph gets the shadow color 0. Below 1.21.9 `TextShadowMixin` (`require = 0`) skips the shadow: from 1.21.4 in `BakedGlyph.GlyphInstance.hasShadow`, before in the shadow pass of `Font.StringRenderOutput.accept`, which gets an empty glyph (`ShadowPass`).
- Before 1.19 the game hard-codes the advance of the space character; `RawFontSetMixin` gives it the advance of the stack (`getGlyphInfo` for `' '`).
- Obfuscated text: the game picks a random code point of exactly the same whole advance and draws the missing glyph when it has none; its table has the widths of its own fonts, which a glyph of the mod need not have. `raw_glyph`: a hook on `FontSet.getRandomGlyph` takes a random sample code point (digits and letters of the stack) of the width, widened to the nearest widths until there are at least 4 choices, or a code point of the nearest width of the game's table when the stack has no sample. `sheet_glyph`, `sheet_glyph_gpu`: a hook (`require = 0`) takes the game's random code point of that width and keeps it when the stack does not draw it or draws it with the same rounded advance; otherwise it takes a random sample code point with the widest advance that fits, and leaves the game's pick when none fits. `unbaked_glyph`: no hook; `UnbakedSelection` lists the sample code points under their width in the stack in the table that the game's own `getRandomGlyph` reads. Bold obfuscated text on `unbaked_glyph` can jitter where the bold advance differs, because the game picks by the regular width.
- A hook is required when the mod would draw no glyphs without it. Optional (`require = 0`) hooks call `DevMode.hookRan(name)`. The harness command `hooks` writes the counters to its log, and the verdict fails a run when a counter is missing that `REQUIRED_HOOKS` in `tools/harness/verdict.py`, the only list of them, asks for.

### Legacy (1.8.9 and 1.12.2)

`FontRenderer` has no provider list, and it measures in whole pixels. `FontRendererMixin` (priority 500, so that its callbacks run before those of other mods that cancel the same calls) takes over `renderStringAtPos`, `getStringWidth`, `getCharWidth`, `trimStringToWidth` and `sizeStringToWidth` while `Letterpress.glyphs()` is not null, and only for the game's own `FontRenderer` instance (not for a subclass, nor for another `FontRenderer` instance). `core/text/LegacyText` does the work (format codes, bold and italic faces, obfuscated text, underline and strikethrough, widths as fractions); the adapter keeps glyph textures in an atlas (`LegacyGlyphAtlas`, pages of 512 x 512) and draws quads. `Platform.refreshFonts()` drops the atlas. The chat splits its messages again (`GuiNewChat.refreshChat`) once the settings menu is closed, not in each step of a drag: the game has a bug there, and a second split drops the messages that were sent with an id (`deleteChatLine`).

- Characters that no layer has go to the game's own `renderChar`, and so does a character whose glyph is wider than 40 GUI pixels: the game's `GuiUtilRenderComponents.splitText` (chat, signs, books) never ends on a character that is wider than its line, and its narrowest line is the narrowest chat, 40.
- The layout reads format codes everywhere as drawing does, so the width of a text is exactly how far drawing moves the pen. Widths are fractions; `getStringWidth` and `getCharWidth` round up. Each call starts with no style. In the shadow pass the game's `posX`/`posY` already include its offset of 1; a glyph of the stack is moved back by that 1 and out by its own `shadowOffset` (0 draws no shadow), while characters of the game's font keep the game's offset. A reverse trim keeps the longest end that fits when it is drawn alone. A wrapped line always takes its first character, because the game's `wrapFormattedStringToWidth` otherwise calls itself without end.
- Obfuscated text takes a random sample code point of the same rounded-up advance in the same face, or draws the character itself when there is none.
- GL state: the mod batches the quads of a page, so it saves and restores what the game expects. `GlStateManagerMixin` records `enableBlend`, `disableBlend` and `alphaFunc` calls (`require = 0`, counted as `blend_on`, `blend_off` and `alpha_func`), because asking GL for each string costs more than drawing the text. When the caller has blending off, the mod pushes `GL_COLOR_BUFFER_BIT`, turns blending on with alpha factors and draws with opaque ink, then pops it. When blending is on and the text has an alpha under 255 and the game has an alpha test, it scales the alpha limit with the text alpha for the batch. `glIsEnabled` is asked only for a color with alpha that is not the scoreboard's. Afterwards the font texture and the GL color of the game are put back. Blending that a mod changes with raw GL calls, past `GlStateManager`, is not seen.

## Version conditions (modern)

Stonecutter `//? if` conditions are allowed only in `modern/`, never in `core/`. Files specific to one glyph API generation wrap the entire file in a family constant from `modern/stonecutter.gradle` (`raw_glyph`, `sheet_glyph`, `sheet_glyph_gpu`, `unbaked_glyph`; keep the lines in the form `constants.put('<family>', family('<range>'))` with only `>=` and `<` bounds, which `tools/project.py` reads, and keep the condition of such a file at column 0). Every version literal used in a Stonecutter condition must appear in the boundary table below (enforced by `python -m tools lint`).

| Boundary | Main API change |
|----------|-----------------|
| `1.17` | `InputConstants` key codes, `RenderSystem.setShaderTexture` |
| `1.18` | SLF4J logging; Forge `fmllegacy`/`fmlclient` packages renamed |
| `1.19` | `Component.literal`, `ConfigScreenHandler`, `GlyphInfo.bake` and `SheetGlyphInfo` |
| `1.19.3` | Harness only: `Registries`, `WorldOptions` and `WorldDataConfiguration` for a new world; the sound volume is an option object |
| `1.20` | `GuiGraphics` |
| `1.20.2` | `mouseScrolled` with 4 numbers; `Screen.render` draws the background |
| `1.20.3` | Harness only: `WorldOpenFlows.createFreshLevel` takes the screen; `checkForBackupAndLoad` |
| `1.20.5` | `GlyphProvider.Conditional` and `FontOption`; `getBearingLeft`/`getBearingTop` |
| `1.21.2` | GUI blits take a render type; `NativeImage.setPixel` takes ARGB (`setPixelRGBA` before) |
| `1.21.4` | `BakedGlyph.GlyphInstance` has the shadow of a glyph; before, text draws its shadow in a pass of its own |
| `1.21.5` | `GpuTexture`; glyph `upload(x, y, GpuTexture)` |
| `1.21.6` | GUI render state, render pipelines; another signature of `CommandEncoder.writeToTexture` |
| `1.21.9` | Input event objects; `isKeyDown` takes a `Window`; `UnbakedGlyph`, `GlyphBitmap`, `GlyphStitcher`, font sets without a name |
| `1.21.10` | Harness only: `grabOrReleaseMouse` takes a `Window` |
| `1.21.11` | `Identifier`; `Screen.resize(int, int)`; `TextRenderable.Styled` |
| `26.1` | `GuiGraphicsExtractor`, unobfuscated game |
| `26.2` | `Gui.hud` (chat); another signature of `CommandEncoder.writeToTexture` |
| `26.3` | `com.mojang.renderpearl.api`, SDL window and text input; the debug screen has a scale of its own |
