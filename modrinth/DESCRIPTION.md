# Letterpress

Use any font on your computer in Minecraft. Custom fonts apply to game chat, menus, signs, item descriptions, and more.

![Letterpress Fonts page with a Liberation Sans preview](https://raw.githubusercontent.com/wvvern/letterpress/master/modrinth/menu.png)

## Usage

Press `F9` in-game and select Letterpress, or open it from Mod Menu or the mods list, then click **Add font**. You can stack up to 8 fonts as fallbacks: the first font that supports a character renders it, falling back to Minecraft's default font for anything left. Each layer has its own size, weight, color, and spacing controls.

To use a font that isn't installed system-wide, drop `.ttf`, `.otf`, `.ttc`, or `.otc` files into `config/letterpress/fonts`. Letterpress checks that folder first and only loads local fonts, never fonts from servers or resource packs.

Settings are stored in `config/letterpress/config.json`.

## Limits

- Scaled-up text (such as titles) still looks pixelated.
- Color emoji, ligatures, and kerning are not supported.
- Variable fonts load at their default weight (use the Weight slider to thicken them).
- On 1.16.5 through 1.21.8, bold and italic are synthesized from the regular face.

## Versions

| Loader | Minecraft |
|--------|-----------|
| Fabric | 1.16.5, 1.17.1, 1.18.2, 1.19 to 1.20.1, 1.20.3 to 1.21.11, 26.1 to 26.4.1 |
| Quilt | Fabric jar, 1.16.5 to 1.21.11 |
| NeoForge | 1.20.4, 1.20.6, 1.21.1, 1.21.3 to 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2 to 26.4.1 |
| Forge | 1.8.9, 1.12.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.19.4, 1.20.1, 1.20.4 |

Fabric API is not required.

## Source

Source code and issue tracker are on [GitHub](https://github.com/wvvern/letterpress) under Apache 2.0.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
