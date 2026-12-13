# Letterpress

Letterpress is a client-side mod that draws the game's text with the fonts of your computer: menus, chat, signs, name tags, tooltips and the HUD, at the size, weight and sharpness that you set.

Resource packs and servers keep working. The game's own fonts draw every character that your fonts do not have, and the icons that packs draw stay as they are.

## Features

- **Font stack:** Up to 8 fonts in a list. Each character is drawn by the first font from the top that has it.
- **Any installed font:** The fonts of your system, and the `.ttf`, `.otf`, `.ttc` and `.otc` files that you put in `config/letterpress/fonts/`.
- **Settings for each font:** Style, size, weight, color, slant, width, spacing, shadow and more, with a live sample.
- **Sharp text:** Glyphs are drawn from outlines at the pixel size of your screen and snapped to the pixel grid, so text of the normal size is crisp at any GUI scale. Pixelated brings back the chunky look of the game's font.
- **Bold, italic, colors and obfuscated text:** Format codes work as in the game.
- **Changes and Undo:** A list of everything that you changed, with a reset for each setting and for all. Undo takes back each step.
- **Config reload:** Changes in the settings apply at once. An edit of `config/letterpress/config.json` loads within a second.

## Usage

Press `F9` to open the settings of your mods, and click Letterpress, or open it from Mod Menu or the mods list of Forge and NeoForge. Choose a font from the list, and move the sliders. The key is "Mod settings" in the controls of the game.

Letterpress ships no fonts. You are responsible for the license of the font files that you add.

## Supported Versions

| Loader   | Minecraft |
|----------|-----------|
| Fabric   | 1.16.5, 1.17.1, 1.18.2, 1.19-1.20.1, 1.20.3-1.21.11, 26.1-26.3 |
| Quilt    | 1.16.5, 1.17.1, 1.18.2, 1.19-1.20.1, 1.20.3-1.21.11 |
| NeoForge | 1.20.4, 1.20.6, 1.21.1, 1.21.3-1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2, 26.3 |
| Forge    | 1.8.9, 1.12.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.19.4, 1.20.1, 1.20.4 |

Fabric API is not required. On Quilt, use the Fabric jar.

## Known Limitations

- Text that the game itself enlarges, such as titles and name tags close by, shows the pixels of the glyphs.
- Kerning, ligatures, complex shaping, the axes of variable fonts and color emoji are not supported.
- From 1.16.5 to 1.21.8, the game makes bold and italic text from the regular face of the font.

## Source & License

Source code, the full documentation and the issue tracker are on [GitHub](https://github.com/wvvern/letterpress). Licensed under Apache 2.0.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
