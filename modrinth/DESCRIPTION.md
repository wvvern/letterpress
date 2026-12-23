# Letterpress

Use any font on your computer in Minecraft. Custom fonts apply to game chat, menus, signs, item descriptions, and more.

![Letterpress Fonts page with a Liberation Sans preview](https://raw.githubusercontent.com/wvvern/letterpress/master/modrinth/menu.png)

## Usage

Press `F9` in-game and select Letterpress, or open it from Mod Menu or the mods list, then click **Add font**. You can stack up to 8 fonts. The first font that supports a character renders it, and anything missing uses Minecraft's default font. Each layer has its own size, weight, color, and spacing controls.

To use a font that isn't installed system-wide, drop `.ttf`, `.otf`, `.ttc`, or `.otc` files into `config/letterpress/fonts`. Letterpress checks that folder first and only loads local fonts, ignoring servers and resource packs.

Settings are stored in `config/letterpress/config.json`.

## Limits

- Scaled-up text like titles still looks pixelated.
- Color emoji, ligatures, and kerning are not supported.
- Variable fonts load at their default weight. Use the Weight slider to thicken them.
- On 1.16.5 to 1.21.8, bold and italic are simulated from the regular face.

## Versions

| Loader | Minecraft |
|--------|-----------|
| Fabric | 1.16.5, 1.17.1, 1.18.2, 1.19.x, 1.20.x, 1.21.x, 26.1 to 26.4 |
| Quilt | 1.16.5 to 1.21.x (Fabric jar) |
| NeoForge | 1.20.4, 1.20.6, 1.21.x, 26.1 to 26.4 |
| Forge | 1.8.9, 1.12.2, 1.16.5, 1.17.1, 1.18.2, 1.19.x, 1.20.1, 1.20.4 |

## Source

Source code and issue tracker are on [GitHub](https://github.com/wvvern/letterpress) under Apache 2.0.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
