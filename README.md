# <img src="core/src/main/resources/letterpress-icon.png" alt="" width="40" height="40" align="absmiddle"> Letterpress

A client-side Minecraft mod that draws the text of the game with the fonts of your computer: menus, chat, signs, name tags and the HUD. Text of the normal size is sharp at any GUI scale.

![The page Fonts with a sample text in Liberation Sans](modrinth/menu.png)

## Install

Take the jar for your Minecraft version and loader from [Modrinth](https://modrinth.com/mod/letterpress) or [GitHub](https://github.com/wvvern/letterpress/releases) and put it in your `mods` folder. Fabric API is not needed.

| Loader | Minecraft |
|--------|-----------|
| Fabric | 1.16.5, 1.17.1, 1.18.2, 1.19 to 1.20.1, 1.20.3 to 1.21.11, 26.1 to 26.3 |
| Quilt | Fabric jar, up to 1.21.11 |
| NeoForge | 1.20.4, 1.20.6, 1.21.1, 1.21.3 to 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2, 26.3 |
| Forge | 1.8.9, 1.12.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.19.4, 1.20.1, 1.20.4 |

## Use

Press `F9` in a game and choose Letterpress, or open it from Mod Menu or the mods list. Then click **Add font**. You can stack up to 8 fonts: the first one that has a character draws it, and the game's own font draws the rest. Each font has its own size, weight, color, spacing and more.

For a font that is not installed, put its `.ttf`, `.otf`, `.ttc` or `.otc` file in `config/letterpress/fonts`. Letterpress loads fonts only from your computer, never from a server or a resource pack, and checks the files in this folder first.

Settings are in `config/letterpress/config.json`; an edit of the file loads within a second.

## Limits

- Text that the game enlarges, such as titles, shows its pixels.
- No color emoji, ligatures or kerning.
- A variable font shows only its default weight. The Weight slider can make it bolder.
- From 1.16.5 to 1.21.8, bold and italic are made from the regular face.

## License

[Apache 2.0](LICENSE). The menu uses the font [Geist](core/src/main/resources/dev/letterpress/settingsui/internal/draw/LICENSE-Geist.txt) (OFL 1.1) and icons from [Lucide](core/src/main/resources/dev/letterpress/settingsui/internal/draw/LICENSE-Lucide.txt) (ISC and MIT).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

To work on the code, read [ARCHITECTURE.md](ARCHITECTURE.md) and [RULES.md](RULES.md).
