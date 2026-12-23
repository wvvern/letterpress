# Changelog

## 0.1.2+mc26.4

Compatibility release for Minecraft 26.4 and 26.4.1 on Fabric and NeoForge. Older Minecraft versions are unchanged from `v0.1.2`.

- compat: Support Minecraft 26.4 and 26.4.1 on Fabric and NeoForge (Vulkan and OpenGL)

## 0.1.2

- fix: Replace JMX cross-mod menu sharing with Fabric `ObjectShare`, Mixin `IGlobalPropertyService`, and legacy `Launch.blackboard`, remove reflective `GuiGraphics` field lookup in favor of a Mixin accessor, store the bundled settings-ui font table uncompressed, and align `26.1+` mixin compatibility level to `JAVA_25`
- refactor: Simplify font worker, stem snapping, OpenType name parsing, catalog, and glyph selection helpers with zero behavior changes

## 0.1.1

- feat: Refresh the in-game settings menu with Frosted Studio Glass styling across all six themes, brighter top borders, and proportional slider knobs
- fix: Harden settings menu keyboard navigation, text selection/clipboard/undo editing, popup focus handling, and disabled control state

## 0.1.0

First release.

- feat: Render Minecraft text with system fonts or `.ttf`, `.otf`, `.ttc`, and `.otc` files in `config/letterpress/fonts` across menus, chat, signs, name tags, tooltips, and the HUD
- feat: Stack up to 8 fonts with automatic glyph fallback to Minecraft's default font
- feat: Configure size, weight, slant, width, spacing, baseline, shadow, color, and warmth per font with a live preview
- feat: Keep text crisp at any GUI scale, or render it pixelated like vanilla Minecraft
- feat: Use native bold and italic faces on 1.8.9, 1.12.2, and 1.21.9+
- feat: Preserve server and resource-pack icons or replace them with your chosen font
- feat: Open settings with `F9`, Mod Menu, or the mods list, with font search, color picker, Undo, and per-setting reset
- feat: Hot-reload edits to `config/letterpress/config.json` within a second
- compat: Supports all Minecraft versions and loaders listed in the README with no loader API required
