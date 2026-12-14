# Changelog

## 0.1.0

First release.

- feat: Draw the text of the game with the fonts of your system and with `.ttf`, `.otf`, `.ttc` and `.otc` files from `config/letterpress/fonts`, in menus, chat, signs, name tags, tooltips and the HUD
- feat: Stack up to 8 fonts, each with its own settings and an optional list of code point ranges; the first font that has a character draws it, and the game's own fonts and resource packs draw the rest
- feat: Set size, weight, slant, width, spacing, baseline, shadow, pixelate, smoothing, color and warmth for each font, with a live preview
- feat: Keep the pixel grid of the screen at any GUI scale, so that text of the normal size is sharp, with Pixelate for the look of the game's own font
- feat: Use the real bold and italic faces of a font on 1.8.9, 1.12.2 and 1.21.9 and later, and keep colors, underline, strikethrough and obfuscated text working on every version
- feat: Keep the private-use icons of servers and resource packs with the game
- feat: Settings menu in the game (`F9`, also in Mod Menu and the Forge and NeoForge mods list) with a sample of each font, a font list with a search and a choice of language, a color picker, Undo and Reset of each setting, and an optional key to toggle the mod. Mods with the same menu share one key and one home page
- feat: Apply changes at the next client tick, save `config/letterpress/config.json` atomically, reload edits of the file within a second, and keep a copy of a file that cannot be read in `config.invalid.json`
- feat: Reject font files that are not sound TrueType or OpenType fonts before the font parser reads them, and block a font that was loading when the game stopped
- compat: Supports the Minecraft versions and loaders in the table of the README, with no loader API required
