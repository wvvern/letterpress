# Changelog

## 0.1.0

First release.

- feat: Draw the text of the game with the fonts of your computer, or with `.ttf`, `.otf`, `.ttc` and `.otc` files in `config/letterpress/fonts`: menus, chat, signs, name tags, tooltips and the HUD
- feat: Stack up to 8 fonts; the first one that has a character draws it, and the game's own font draws the rest
- feat: Set size, weight, slant, width, spacing, baseline, shadow, color and more for each font, with a live preview
- feat: Keep text of the normal size sharp at any GUI scale, or pixelated like the game's own font
- feat: Use the real bold and italic faces of a font on 1.8.9, 1.12.2 and 1.21.9 and later
- feat: Keep the icons that servers and resource packs put in text, or draw those characters with your font
- feat: Open the settings with `F9`, Mod Menu or the mods list, with a font search, a color picker, Undo and a reset for each setting
- feat: Load edits of `config/letterpress/config.json` within a second
- compat: Supports the Minecraft versions and loaders in the table of the README, with no loader API required
