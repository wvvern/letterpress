# <img src="core/src/main/resources/letterpress-icon.png" alt="" width="40" height="40" align="absmiddle"> Letterpress

[![CI](https://github.com/wvvern/letterpress/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/wvvern/letterpress/actions/workflows/ci.yml)
[![Modrinth version](https://img.shields.io/modrinth/v/letterpress?logo=modrinth&label=modrinth)](https://modrinth.com/mod/letterpress)
[![Modrinth downloads](https://img.shields.io/modrinth/dt/letterpress?logo=modrinth&label=downloads)](https://modrinth.com/mod/letterpress)

Letterpress is a client-side Minecraft mod that draws the game's text with the fonts of your computer. It replaces the text of menus, chat, signs, name tags, tooltips and the HUD with fonts of your choice, at the size, weight and sharpness that you set, and it keeps the game's own fonts for the characters that your fonts do not have.

Resource packs and servers keep working: the game's bitmap fonts and the fonts of packs stay the bottom of every stack, and the icons that packs draw in the private-use area stay with the game.

## Features

- **Font stack:** Up to 8 fonts in a list. Each character is drawn by the first font from the top that has it. The game's own font draws what no font has.
- **Any installed font:** The fonts of your system, and the `.ttf`, `.otf`, `.ttc` and `.otc` files that you put in `config/letterpress/fonts/`.
- **Settings for each font:** Style, size, weight, color, slant, width, spacing, shadow and more, with a live sample and Undo. See below.
- **Sharp at any GUI scale:** Glyphs are drawn from outlines at the pixel size of the screen, and snapped to the pixel grid, so text of the normal size is crisp at any GUI scale. Pixelated brings back the chunky look of the game's font.
- **Bold, italic, colors and obfuscated text:** Format codes work as in the game. On 1.8.9, 1.12.2 and 1.21.9 and later, bold and italic use the real bold and italic faces of the font when it has them.
- **Config reload:** Changes in the settings apply at once. An edit of `config.json` on disk loads within a second.
- **No loader API needed:** Fabric API is not required.

## Installation

Download the jar for your Minecraft version and loader from [Modrinth](https://modrinth.com/mod/letterpress) or the [GitHub releases](https://github.com/wvvern/letterpress/releases) and put it in your `mods/` folder. Fabric API is not required. On Quilt, use the Fabric jar.

| Minecraft | Fabric | Quilt | NeoForge | Forge | Fabric jar also supports |
|-----------|:------:|:-----:|:--------:|:-----:|--------------------------|
| 1.8.9     |        |       |          | Yes   |                          |
| 1.12.2    |        |       |          | Yes   |                          |
| 1.16.5    | Yes    | Yes   |          | Yes   |                          |
| 1.17.1    | Yes    | Yes   |          | Yes   |                          |
| 1.18.2    | Yes    | Yes   |          | Yes   |                          |
| 1.19.2    | Yes    | Yes   |          | Yes   | 1.19, 1.19.1             |
| 1.19.4    | Yes    | Yes   |          | Yes   | 1.19.3                   |
| 1.20.1    | Yes    | Yes   |          | Yes   | 1.20                     |
| 1.20.4    | Yes    | Yes   | Yes      | Yes   | 1.20.3                   |
| 1.20.6    | Yes    | Yes   | Yes      |       | 1.20.5                   |
| 1.21.1    | Yes    | Yes   | Yes      |       | 1.21                     |
| 1.21.3    | Yes    | Yes   | Yes      |       | 1.21.2                   |
| 1.21.4    | Yes    | Yes   | Yes      |       |                          |
| 1.21.5    | Yes    | Yes   | Yes      |       |                          |
| 1.21.8    | Yes    | Yes   | Yes      |       | 1.21.6, 1.21.7           |
| 1.21.10   | Yes    | Yes   | Yes      |       | 1.21.9                   |
| 1.21.11   | Yes    | Yes   | Yes      |       |                          |
| 26.1.2    | Yes    |       | Yes      |       | 26.1, 26.1.1             |
| 26.2      | Yes    |       | Yes      |       |                          |
| 26.3      | Yes    |       | Yes      |       |                          |

The 1.8.9 and 1.12.2 jars are for Forge and carry their own Mixin. In all there are 39 jars. The game and the mod need the Java version of the Minecraft version, as usual.

## Usage

Press `F9` to open the settings of your mods, and click Letterpress. The key is in the controls of the game as "Mod settings", and it is the same for all mods with this menu. You can also open the settings from the mods list: Mod Menu on Fabric, and the Config button of the mod on Forge and NeoForge.

The first page has a switch for each mod. With Letterpress off, the game uses its own fonts, and your settings stay. In the menu of Letterpress, the list at the left has:

- **Fonts:** Your fonts in their order. The font at the top is tried first, and the game draws what no font has. Click a font to change its settings, drag it to another place, or copy and delete it with the three dots. A font that could not load is red, and its page says why. **Add font** opens the list of the fonts of your computer. There can be 8.
- **Server icons:** Keep leaves the icons of servers and resource packs to the game, so that your fonts do not replace them.
- **Keys:** A key that turns the mod on and off (none at first).

Add font shows each font with a text in its own letters. For English these are your own fonts and those made for Latin letters; the search finds all that have them. The list beside the search shows the fonts for another language, and Other those for symbols and the remaining scripts. Open folder shows your fonts folder; a new file there is in the list about a second later, and a file that is no usable font is named at the end with the reason.

The sample at the top shows how text looks in the chosen font, with a line in its language when that is not English. A character that the font does not have comes from your other fonts, and at last from the game.

Changes apply at once. Undo takes them back, also with Ctrl+Z. The menu works with the keyboard alone: Tab, the arrow keys, Enter and Escape.

| Setting | In the file | Range | What it does |
|---------|-------------|-------|--------------|
| Style | `font` | the styles of the font | Regular, Bold, Light and so on, as far as the font has them. |
| Size | `size` | 5 to 16, in steps of 0.5 (default 9) | Sets how large the letters are. At 9, capital letters are as tall as those of the game's font, whatever the font. |
| Width | `width` | 50% to 150% | Makes the letters wider, or narrower below 100%. |
| Weight | `weight` | -100 to 100 | Makes the strokes of the letters bolder, or thinner below 0. |
| Slant | `slant` | -20 to 20 degrees | Leans the letters to the right, or to the left below 0. |
| Spacing | `spacing` | -10 to 30 | Adds space between the letters, or takes some away below 0. |
| Baseline | `baseline` | -4 to 4, in steps of 0.25 | Moves the text up in its line, or down below 0. In the file it is the other way round: above 0 is down. |
| Color | `color` | any color (default white) | The color of white text. The game mixes the colors of other text with it. |
| Warm color | `warmth` | -100 to 100 | Shifts the color toward orange, or toward blue below 0. |
| Shadow | `shadow` | 0% to 100% (default 50%) | Moves the shadow away from the text, and hides it at 0. |
| Smooth edges | `smoothing` | 0% to 100% (default 100%) | Softens the edges of the letters, and gives hard pixels at 0. |
| Pixelated | `pixelate` | 1 to 8 | Makes the pixels of the letters larger, and is sharpest at 1. |

The keys do nothing while a screen is open.

## Fonts folder

Put font files in `config/letterpress/fonts/` (`.ttf`, `.otf`, `.ttc` and `.otc`, at most 512 files). The mod looks for new and changed files once a second. Letterpress ships no fonts for the text of the game: you are responsible for the license of the files that you add, as for any font that you install. A file that is not a sound TrueType or OpenType font (WOFF, Type 1, bitmap fonts, damaged files) is rejected with a reason, which the log names in full, and the page of a font that names the file in short.

## Configuration

Settings are stored in `config/letterpress/config.json`. Changes on disk are checked once a second, and the file may hold `//` comments. If a file cannot be read, the settings in memory stay, the log tells why, and the next save first copies the file to `config.invalid.json`. A setting that this version does not know has no effect, is named in the log, and stays in the file.

```json
{
  "enabled": true,
  "layers": [
    {
      "font": "Inter",
      "size": 9,
      "weight": 0,
      "slant": 0,
      "width": 100,
      "spacing": 0,
      "baseline": 0,
      "shadow": 50,
      "pixelate": 1,
      "smoothing": 100,
      "color": "#FFFFFF",
      "warmth": 0,
      "ranges": []
    },
    {
      "font": "Noto Sans CJK JP",
      "size": 9,
      "ranges": ["3000-30FF", "4E00-9FFF"]
    }
  ],
  "keepPackGlyphs": true,
  "blocked": [],
  "keys": { "toggle": "NONE" }
}
```

- `layers`: at most 8, the top font first. `font` is a family name, a face name, or the name of a file in the fonts folder. A missing field takes its default. A value outside its range is moved to the nearest value in range.
- `ranges`: if the list is not empty, the font draws only these code points, as hexadecimal `"0000-024F"` or `"U+2000"`. The settings show them as Characters and do not edit them.
- `blocked`: names of fonts that stopped the game while they loaded. They stay off until you click Try again on the page of the font, or remove them here.
- `keys`: `toggle` is the key that turns the mod on and off: a name such as `F7`, `A`, `KP_1` or `RIGHT_ALT`, or `NONE`. The key of the menu is in the controls of the game.

## Safety

A font file is input for the font parser of the JVM, so the mod keeps the sources narrow: fonts come only from the system and from the fonts folder, never from a resource pack, a server or a URL. A file in the fonts folder is checked for a sound structure before the parser reads it. A font that throws while it loads is skipped, and a font that was loading when the game died is blocked at the next start, so that it cannot crash the game at every start. See [docs/fonts.md](docs/fonts.md).

## Known limitations

- Glyphs are drawn for the GUI scale. Text that the game itself enlarges shows their pixels: titles (4 times), subtitles (2 times), and signs and name tags that are close. Text that it shrinks, such as a name tag far away, can lose thin strokes.
- A line of text has 9 pixels, and letters like g and p reach lower in most fonts than in the game's font. Where each line has a background of its own (the debug screen of older versions, and the chat with a large Size), the background of the next line darkens the ends of these letters. Size 8 or Baseline 1 avoids it.
- Variable-font axes and OpenType features are not used: a variable font draws its default instance, and characters are drawn one at a time without kerning, ligatures or shaping.
- Color emoji are not supported. Glyphs are drawn from outlines in the color of the text, a font file that has only bitmaps is rejected, and what a font has only as a picture comes from the next font, then from the game.
- Spacing and advances are whole font pixels. At a high Pixelated with a large GUI scale, spacing moves in steps of that many device pixels.
- On the modern versions (1.16.5 to 1.21.8), the game makes bold and italic text itself, from the regular face: it draws a glyph twice for bold and shears it for italic. Real bold and italic faces are used from 1.21.9, and on 1.8.9 and 1.12.2. On 1.21.9 and later, italic text is measured with the regular face.
- A glyph that would be larger than 256 x 256 pixels is not drawn by the mod: the next font, then the game, draws it. On 1.8.9 and 1.12.2, a glyph wider than 40 GUI pixels is drawn by the game.
- On Java 8 (Minecraft 1.8.9, 1.12.2 and 1.16.5) the JVM runs the hinting programs of a font when it reads the width of a glyph, and the mod cannot turn that off. On newer Java versions they do not run.
- On 1.8.9 and 1.12.2 the mod changes only the game's main text renderer, and it follows the blend state of the game through the game's own calls, so a mod that changes blending with raw OpenGL calls can show hard glyph edges. Text with an alpha from 4 to 25 (the end of a chat fade) is drawn very faintly instead of vanishing. A screen that measures its text once when it opens (the Forge mods list) keeps its old layout if fonts finish loading while it is open.
- On the modern versions, the open screen is laid out again when the fonts change (not the settings), and a screen that loses state when the window is resized loses it then.
- Some symbols, such as a star or a heart, come from the game's font when none of your fonts has them, and look small and pixelated next to the vector text.
- The settings menu has Latin letters of its own, so that you can read it whatever your fonts look like. Names with other letters are in the game's font.
- Development and the automated tests run on Linux.

## Development

See [docs/](docs/) for architecture notes, build instructions and the test harness.

## License

Apache License 2.0. See [LICENSE](LICENSE).

The letters of the settings menu are drawn from [Geist](https://github.com/vercel/geist-font) (SIL Open Font License 1.1), and its icons are from [Lucide](https://lucide.dev) (ISC and MIT licenses). Their license texts are in the jar, beside the letters and icons in `settingsui/internal/draw/`.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
