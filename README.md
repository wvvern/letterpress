# <img src="core/src/main/resources/letterpress-icon.png" alt="" width="40" height="40" align="absmiddle"> Letterpress

Use any font on your computer in Minecraft. Custom fonts apply to game chat, menus, signs, item descriptions, and more.

![Letterpress Fonts page with a Liberation Sans preview](modrinth/menu.png)

## Install

Download the jar for your Minecraft version and loader from [Modrinth](https://modrinth.com/mod/letterpress), [CurseForge](https://www.curseforge.com/minecraft/mc-mods/letterpress-custom-fonts), or [GitHub Releases](https://github.com/wvvern/letterpress/releases) and drop it in your `mods` folder.

| Loader | Minecraft |
|--------|-----------|
| Fabric | 1.16.5, 1.17.1, 1.18.2, 1.19.x, 1.20.x, 1.21.x, 26.1 to 26.4 |
| Quilt | 1.16.5 to 1.21.x (Fabric jar) |
| NeoForge | 1.20.4, 1.20.6, 1.21.x, 26.1 to 26.4 |
| Forge | 1.8.9, 1.12.2, 1.16.5, 1.17.1, 1.18.2, 1.19.x, 1.20.1, 1.20.4 |

## Usage

Press `F9` in-game and select Letterpress, or open it from Mod Menu or the mods list, then click **Add font**. You can stack up to 8 fonts. The first font that supports a character renders it, and anything missing uses Minecraft's default font. Each layer has its own size, weight, color, and spacing controls.

To use a font that isn't installed system-wide, drop `.ttf`, `.otf`, `.ttc`, or `.otc` files into `config/letterpress/fonts`. Letterpress checks that folder first and only loads local fonts, ignoring servers and resource packs.

Settings are stored in `config/letterpress/config.json`.

## Limits

- Scaled-up text like titles still looks pixelated.
- Color emoji, ligatures, and kerning are not supported.
- Variable fonts load at their default weight. Use the Weight slider to thicken them.
- On 1.16.5 to 1.21.8, bold and italic are simulated from the regular face.

## License

[Apache 2.0](LICENSE). The settings UI uses the [Geist](core/src/main/resources/dev/letterpress/settingsui/internal/draw/LICENSE-Geist.txt) font (OFL 1.1) and [Lucide](core/src/main/resources/dev/letterpress/settingsui/internal/draw/LICENSE-Lucide.txt) icons (ISC and MIT).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

For build instructions and internals, see [ARCHITECTURE.md](ARCHITECTURE.md) and [RULES.md](RULES.md).
