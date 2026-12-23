# <img src="core/src/main/resources/letterpress-icon.png" alt="" width="40" height="40" align="absmiddle"> Letterpress

Use any font on your computer in Minecraft. Custom fonts apply to game chat, menus, signs, item descriptions, and more.

![Letterpress Fonts page with a Liberation Sans preview](modrinth/menu.png)

## Install

Download the jar for your Minecraft version and loader from [Modrinth](https://modrinth.com/mod/letterpress), [CurseForge](https://www.curseforge.com/minecraft/mc-mods/letterpress-custom-fonts), or [GitHub Releases](https://github.com/wvvern/letterpress/releases) and drop it in your `mods` folder. Fabric API is not required.

| Loader | Minecraft |
|--------|-----------|
| Fabric | 1.16.5, 1.17.1, 1.18.2, 1.19 to 1.20.1, 1.20.3 to 1.21.11, 26.1 to 26.4.1 |
| Quilt | Fabric jar, 1.16.5 to 1.21.11 |
| NeoForge | 1.20.4, 1.20.6, 1.21.1, 1.21.3 to 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2 to 26.4.1 |
| Forge | 1.8.9, 1.12.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.19.4, 1.20.1, 1.20.4 |

## Usage

Press `F9` in-game and select Letterpress, or open it from Mod Menu or the mods list, then click **Add font**. You can stack up to 8 fonts as fallbacks: the first font that supports a character renders it, falling back to Minecraft's default font for anything left. Each layer has its own size, weight, color, and spacing controls.

To use a font that isn't installed system-wide, drop `.ttf`, `.otf`, `.ttc`, or `.otc` files into `config/letterpress/fonts`. Letterpress checks that folder first and only loads local fonts, never fonts from servers or resource packs.

Settings are stored in `config/letterpress/config.json`.

## Limits

- Scaled-up text (such as titles) still looks pixelated.
- Color emoji, ligatures, and kerning are not supported.
- Variable fonts load at their default weight (use the Weight slider to thicken them).
- On 1.16.5 through 1.21.8, bold and italic are synthesized from the regular face.

## License

[Apache 2.0](LICENSE). The settings UI uses the [Geist](core/src/main/resources/dev/letterpress/settingsui/internal/draw/LICENSE-Geist.txt) font (OFL 1.1) and [Lucide](core/src/main/resources/dev/letterpress/settingsui/internal/draw/LICENSE-Lucide.txt) icons (ISC and MIT).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

For build instructions and internals, see [ARCHITECTURE.md](ARCHITECTURE.md) and [RULES.md](RULES.md).
