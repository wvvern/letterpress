# Fonts and licenses

Letterpress ships no font. It draws with the fonts that are already on the player's computer and with the files that the player puts in `config/letterpress/fonts/`. The player is responsible for the license of those files, as for any other font they install.

## Where the fonts come from

- The fonts that the operating system gives to Java (the five logical fonts of the JVM, such as Dialog and SansSerif, are left out), listed by the settings by family and style. Java gives each weight besides the regular and the bold one as a family of its own, so `SystemFontFiles` reads the typographic family, the style, the weight and the width from the files in the font folders of the system. Without a file, the words at the end of the name tell them (`StyleWords`). The old family name still finds its font.
- The list of the settings has the families for text with Latin letters: first those that the player installed, then well-known ones, then the others. A font for another script or for symbols is not in it, also when it has the letters A to Z: such a font lacks the letters of Polish, Czech, Hungarian and Turkish and has something else instead (`LatinText`). A search finds every family, for use below or above another font. A font in the fonts folder is always in the list if it has the letters. `LayerStatus.withoutLetters` tells of a chosen font that cannot write them.
- Java draws a variable font only with the weight with which its file starts. When that is a light one and the file has a regular one too, `RaisedFace` makes the strokes as thick as those of plain text.
- The files of `config/letterpress/fonts/`: `.ttf`, `.otf`, `.ttc` and `.otc`, at most 512 files. The folder is read when the game starts and when a file in it came, went or changed (checked once a second). A file that the mod rejects is named with the reason in the log, and a layer that names it shows a short reason in the settings (`LayerStatus.Reason`).
- Nothing else: no resource pack, server, URL or config value can make the mod open a file. A layer of the config names a font, and the name resolves only in the list above.

## What the repository and the jars may hold

- No font file: not in `core/src/main/resources`, not in test resources, not in the harness. `python -m tools lint` fails on a file that is a font by its extension or by its first bytes, and `python -m tools check-jar` fails on a jar that holds one.
- Tests that need a font use one that the machine has and skip when it has none, or build the bytes of a font file in the test.
- Screenshots in the README may show text in any font, but name the font in the caption, and use only fonts whose license allows images of text without conditions (true for every common font license; a few trial licenses forbid it).

## If a font ships with the mod later

The mod is under Apache-2.0. A bundled font must not add a condition that the code does not have for players, pack makers and forks. So a bundled font needs all of the following:

1. One of these licenses: Apache-2.0, SIL OFL-1.1, or CC0-1.0. OFL-1.1 lets a font be bundled and redistributed with software under any license; it only forbids selling the font file by itself and reusing a reserved font name for a changed font. No other license: not "free for personal use", not Ubuntu Font Licence, not GPL with or without the font exception, not a license that an EULA limits.
2. The file exactly as its author released it (same bytes, checked by SHA-256), so that a reserved font name is never an issue.
3. Its license text in the jar under `META-INF/licenses/`, and a row in the table below with the name, version, source URL, SHA-256 and SPDX identifier. The lint check then allows exactly the files of the table.

| Font | Version | Source | SHA-256 | License |
|------|---------|--------|---------|---------|
| (none) | | | | |

## What "bad font" means, and what the mod does about it

A font file is input for a font parser inside the JVM, so a broken or hostile file is a risk like a broken image or archive. The mod narrows it; it cannot remove it.

- Fonts come only from the operating system and from the fonts folder of the mod (see above).
- `FontFileCheck` reads a file of the fonts folder before the font parser sees it, and rejects what is not a structurally sound plain TrueType or OpenType font: wrong magic number, less than 1 KiB or more than 64 MiB, a table directory or a table that points outside the file, a table that lies on a table directory or shares only some of its bytes with another table of the same font, table directories of a collection that overlap, a missing or empty required table (`cmap`, `head`, `hhea`, `hmtx`, `maxp`, `name`, and outlines in `glyf`+`loca`, `CFF ` or `CFF2`), a wrong `head` magic or units per em, glyph and advance counts that do not fit. WOFF, Type 1 and bitmap-only fonts are rejected. System fonts are not checked: the operating system and every other program already read them.
- Glyph pictures are drawn from unhinted outlines. The hinting programs of a font, which are the part of a font that runs as code, do not run on Java 16 and later. On Java 8 (Minecraft 1.8.9, 1.12.2 and 1.16.5) the JVM runs them when it reads the advance of a glyph, and the mod cannot turn that off.
- A glyph larger than 256 x 256 font pixels is not drawn by the mod, and a font that throws while it loads is skipped with "Did not load" in the settings; the other layers still load.
- The crash guard blocks a font that was loading when the game died, so that a font that crashes the JVM cannot do it at every start. The settings show a blocked font as "Did not load", and Try again unblocks it. It covers the loading of a font, not the drawing of each glyph picture later; [architecture.md](architecture.md#where-fonts-come-from) tells how it works. Two games that use the same config folder share the guard file, so a game that starts while another one loads a font can block that font by mistake; click Try again in the settings.
- Keep the JVM current. The parser is the font scaler of the JVM: FreeType in OpenJDK builds, T2K in Oracle Java 8. Its fixes arrive with Java updates.
