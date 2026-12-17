# Architecture

Letterpress rasterizes local fonts into glyph bitmaps and feeds them into Minecraft's text renderer.

| Folder | Contents |
|--------|----------|
| `core/` | All core logic in plain Java 8, with no Minecraft, loader, or Mixin imports |
| `modern/` | Fabric, Forge, and NeoForge adapters for 1.16.5 to 26.3, built with Stonecutter |
| `legacy/` | Forge adapter for 1.8.9 and 1.12.2 |
| `tools/` | Build, lint, and in-game test harness (`python -m tools`) |

`modern/` and `legacy/` are separate Gradle builds because no single toolchain supports both 1.8.9 and 26.x. Both compile `core/` directly into their jars. Each adapter intercepts game calls with mixins, delegates decisions to `core/`, and implements `Platform`.

## Rendering pipeline

```mermaid
flowchart LR
    A[Config] --> B[Fonts: background loader] --> C[Stack] --> D[GlyphSet per GUI scale]
    D --> E[modern: custom GlyphProvider ahead of vanilla]
    D --> F[legacy: LegacyText replacing FontRenderer]
```

`Letterpress.clientTick` is the only place that swaps the active `GlyphSet`, never mid-frame. If no configured font has a glyph for a character, Minecraft renders it with the default font.

## Where to look

| Area | Location |
|------|----------|
| Config and file codec | `core/config`, `ConfigCodec` |
| Font discovery and loading | `core/font`: `Catalog`, `FontLoader`, `FontFileCheck` |
| Glyph metrics and snapping | `Geometry`, `Cell`, `Rows`, `Snap` |
| 1.8.9 / 1.12.2 text rendering | `core/text/LegacyText`, `FontRendererMixin` |
| Modern text rendering | `ModernFonts`, plus `RawProvider`, `SheetProvider`, or `UnbakedProvider` |
| Settings pages | `core/menu`, starting at `FontPages` |
| Shared settings UI | `settingsui/`, synced from [settings-ui](https://github.com/wvvern/settings-ui) |
| In-game harness tests | `core/src/harness`, `tools/harness/suites` |

## Good to know

- Only `core/font/awt` may import AWT (used to read font files).
- Adapters work in GUI pixels; only glyph bitmap width and height are in font pixels.
- `CrashGuard` records a font's name to disk before loading it; if the JVM crashes mid-load, that font is skipped on the next launch.
- Fonts are loaded only from system font directories or `config/letterpress/fonts`; the config accepts font names, never arbitrary paths.
- Harness code in `core/src/harness` is excluded from release jars; release builds compile the no-op `DevMode` in `core/src/release` instead.
