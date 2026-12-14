# Architecture

Letterpress turns fonts into glyph pictures, and the game places them as it does its own.

| Folder | What is in it |
|--------|---------------|
| `core/` | Nearly all of the logic, in Java 8, without a class of the game |
| `modern/` | The adapter for 1.16.5 to 26.3. Stonecutter builds all versions from one source |
| `legacy/` | The adapter for Forge 1.8.9 and 1.12.2 |
| `tools/` | Build, checks and tests in the game, as `python -m tools` |

`modern/` and `legacy/` are two Gradle builds, because no toolchain can build both. Each compiles `core/` into its jars. An adapter catches calls of the game with mixins, asks `core/` what to do, and implements `Platform`, through which `core/` reaches the game.

## From a font to the screen

```mermaid
flowchart LR
    A[Config] --> B[Fonts: loads on its own thread] --> C[Stack] --> D[GlyphSet for the GUI scale]
    D --> E[modern: a GlyphProvider before those of the game]
    D --> F[legacy: LegacyText in place of FontRenderer]
```

`Letterpress.clientTick` is the only place that swaps the `GlyphSet`, never in the middle of a frame. Without a glyph from any of your fonts, the game draws the character.

## Where to look

| For | Open |
|-----|------|
| Settings and the file format | `core/config`, `ConfigCodec` |
| Finding and loading fonts | `core/font`: `Catalog`, `FontLoader`, `FontFileCheck` |
| Shape and size of a glyph | `Geometry`, `Cell`, `Rows`, `Snap` |
| Text on 1.8.9 and 1.12.2 | `core/text/LegacyText`, `FontRendererMixin` |
| Text on newer versions | `ModernFonts`, and `RawProvider`, `SheetProvider` or `UnbakedProvider` by version |
| Pages of the menu | `core/menu`, from `FontPages` |
| The menu itself | `settingsui/`, a copy of [settings-ui](https://github.com/wvvern/settings-ui) |
| Tests in the game | `core/src/harness`, `tools/harness/suites` |

## Good to know

- Only `core/font/awt` may use AWT, which reads the fonts.
- All lengths that an adapter gets are GUI pixels; only the width and height of a glyph picture are font pixels.
- Before a font loads, `CrashGuard` writes its name to a file. If the game dies there, the font is blocked at the next start.
- A font comes from the system or the fonts folder. The config can name a font, but not a path.
- The test code in `core/src/harness` is never in a release jar; `core/src/release` has an empty `DevMode` in its place.
