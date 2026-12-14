# Development

## Prerequisites

- JDK 21 and JDK 25. The modern build runs Gradle on 25 and compiles `core/` with a 21 toolchain and `--release 8`; the legacy build runs Gradle on 21 (its Loom fork needs Gradle 8.8). Gradle downloads the JDKs for the old versions (8, 16 and 17) if they are missing. When it does not find the two main JDKs by itself, name them: `GRADLE_OPTS=-Dorg.gradle.java.installations.fromEnv=JAVA_HOME_21_X64,JAVA_HOME_25_X64`, with these two variables set.
- Python 3.12 or later for the repository tools.
- For local headless harness runs on Linux: `sway`, `xorg-xwayland`, `xorg-xrandr`, and `psutil` (`pip install -r tools/requirements.txt`, or the distribution package `python-psutil`). The other tool commands and the tool tests use only the Python standard library.
- `ruff` for the Python checks (`tools/ruff.toml`).

## Building and checking

`./gradlew :core:test` writes pictures of every page of the settings menu at several sizes to `core/build/pictures/`.

```bash
python -m tools build                                                    # all release jars -> build/libs/
python -m tools build fabric-26.3 neoforge-26.3                          # selected targets
cd modern && ./gradlew --configure-on-demand :fabric:26.3:releaseJar     # one modern node through Gradle
cd legacy && ./gradlew --configure-on-demand :1.12.2:build               # Forge 1.8.9 or 1.12.2
```

Before sending a change, run the checks:

```bash
cd modern && ./gradlew :core:check                                       # Java 8 compile, Checkstyle, JUnit 5 tests of core/
python -m tools lint                                                     # repository-wide checks (needs a git checkout)
python -m unittest discover -s tools/tests -t .                          # Python tool tests
ruff check tools && ruff format --check tools                            # Python lint/format (tools/ruff.toml)
```

For system design, see [architecture.md](architecture.md); for fonts and licenses, [fonts.md](fonts.md).

Jars are named `letterpress-<loader>-<mod version>+<minecraft>.jar` (the `26.1` node produces `+26.1.2`). There are 39: Forge 1.8.9 and 1.12.2, Fabric on 18 nodes, Forge on 7 and NeoForge on 12 modern nodes.

## Modern build (Stonecutter)

- Each version node lives in `modern/versions/<v>/` and is listed in `modern/settings.gradle` under `nodes` (common and Fabric), `forgeNodes`, and `neoforgeNodes`. Keep each list on one line, because `tools/project.py` parses it.
- Always configure one node per Gradle invocation (`--configure-on-demand` is set in `modern/gradle.properties`, and `tools/gradle.py` passes it). Configuring several nodes in one run lets Loom mix the mappings of the nodes in its shared cache: `cannot access Screen` at compile time, or a `NoClassDefFoundError` in a dev run. Recovery: stop the Gradle daemons, delete the entries of that node under `~/.gradle/caches/fabric-loom/<mc>/`, and build that node alone.
- Keep `modern/stonecutter.gradle` active on `26.3` (`vcsVersion` in `modern/settings.gradle`). Changing it rewrites branch comments across `modern/`; `python -m tools lint` enforces this.
- `modern/common` compiles against the Mixin 0.8.5 annotations, because 0.8.7 writes the `at` of `@Redirect` and `@ModifyArg` as an array that MixinExtras before 0.5 (NeoForge 1.20.6, Fabric Loader 0.15, Forge mod packs) cannot read.
- `-Pmc_override=<version>` compiles a node against another Minecraft version of its range, without changing the Stonecutter conditions.
- `mod_version` in `modern/gradle.properties` sets the version for both `modern/` and `legacy/`; `python -m tools build --mod-version X.Y.Z` overrides it.
- The mixin list of a modern jar is generated from the compiled classes of `dev.letterpress.modern.mixin` (see architecture.md). Put only classes that end in `Mixin`, `Accessor` or `Invoker` in that package.

## Dev clients

- Modern: `cd modern && ./gradlew --configure-on-demand :fabric:26.3:runClient` (substitute any loader and node).
- Legacy: `cd legacy && ./gradlew --configure-on-demand :1.12.2:runClientDev` (or `:1.8.9:runClientDev`).
- `-Pharness` adds the harness classes (`harness-sources.txt` and `core/src/harness/`) to the run; it builds into `build-harness/` next to the release output, so switching between the two does not recompile. A direct `gradlew` run with it also needs `--project-cache-dir .gradle-harness`; both settings files stop a build that lacks it.
- Forge 1.16.5 with `-Pharness` includes a dev-only mixin from `modern/forge/dev-1.16.5` for two unmapped SRG calls that Loom leaves on `Transformation`; no release jar contains it.

## Add a Minecraft version

1. Create `modern/versions/<v>/gradle.properties`, plus `modern/<loader>/versions/<v>/gradle.properties` with `loom.platform=forge` or `loom.platform=neoforge` where applicable.
2. Add `<v>` to `nodes` (and `forgeNodes` / `neoforgeNodes`) in `modern/settings.gradle`.
3. Set the metadata of the node in its `gradle.properties` as needed: `minecraft_range_fabric` and the loader ranges; `modrinth_versions_fabric` (if the Fabric jar covers more than `minecraft_version`; each must be inside `minecraft_range_fabric`, which lint checks), and `modrinth_loaders_fabric=fabric quilt` (if verified on Quilt). Values are space-separated. `python -m tools ci-matrix` prints what these give.
4. Build the node and fix compile errors with Stonecutter `//? if` conditions on boundaries from the table in [architecture.md](architecture.md#version-conditions-modern), adding rows when an API changed. The glyph API of the version decides which font family (`raw_glyph`, `sheet_glyph`, `sheet_glyph_gpu`, `unbaked_glyph`) it falls into; a new generation needs its own provider and font set mixin.
5. Run `python -m tools harness fabric-<v> --suite boot shots` and check that `result.txt` starts with `PASS`.

## Tools

Run tools from the repository root with `python -m tools <command>`. Pass `--help` to any command for its options. Target names have the form `<loader>-<node>`, for example `fabric-26.3` or `forge-1.8.9`.

| Command | Description |
|---------|-------------|
| `build [TARGET...]` | Builds release jars into `build/libs/` (or `--out`), one Gradle run per node, up to 8 in parallel, logging to `build/logs/<node>.log`. Waits while a harness run is active in the same checkout. `--mod-version` overrides the version; arguments after `--` go to Gradle. All jars are copied only after every build has succeeded. |
| `lint` | Repository checks beyond Checkstyle, over the files that git tracks and the new ones that it does not ignore: ASCII, tabs, trailing spaces and the final newline; no font files; the `letterpress$` prefix of mixin handlers; the active Stonecutter version; every version of a `//? if` condition in the boundary table of `docs/architecture.md`; node files and lists; Modrinth version ranges. |
| `check-jar JAR...` | Validates release jars (or a directory of them) without starting Minecraft: mixin lists, licenses, no font files, a release source for each entry, class file versions and loader metadata. |
| `release-notes X.Y.Z` | Prints the `CHANGELOG.md` section of a version, without its heading; fails when there is none. |
| `ci-matrix` | Prints `nodes`, `uploads` and `jars` as `name=json` lines (build jobs per node, upload jobs per jar, the jar count) for `.github/workflows/ci.yml`. |
| `harness TARGET...` | Runs headless test suites on the dev clients of the targets (`all` runs every target). |

Tool layout notes:

- `tools/project.py` is the one place that reads `modern/settings.gradle`, the node properties, the jar names, the run folders and the Gradle task names.
- `tools/harness/protocol.py` owns the file names and the log markers that the Python tools share with `core/src/harness/`.
- `tools/tests/` holds the unit tests of the tools.

## Headless test harness (Linux)

`python -m tools harness <target>...` starts the dev client of each target in its own headless Sway and Xwayland session (`tools/harness/headless.py`), and drives it with the command files of `tools/harness/suites/` through `core/src/harness/java/dev/letterpress/core/dev/Harness.java`.

```bash
python -m tools harness fabric-26.3 forge-1.8.9 --suite boot --out build/boot
python -m tools harness all --suite boot shots --out build/release
python -m tools harness fabric-26.3 --suite ./mine.txt
```

How a run goes:

- Each node runs Gradle once (up to 2 prepares in parallel) to compile the harness into `build-harness/` and to record how to start the game (the launch spec). The suite runs then start `java` directly, longest suites first, as many as the free RAM (4 GB per game) and the CPU threads allow, or `--jobs`.
- The game starts with `-Dletterpress.harness=<folder>`, which turns the harness on (`DevMode`). The tool writes the commands to `commands.txt` in that folder, and the harness takes them one by one at client ticks. It writes `log.txt` and the screenshots to the same folder.
- Each suite runs in its own game directory (`runs/<suite>` with several suites). The results go to `<out>/<target>/` (or `<out>/<suite>/<target>/` with several suites): screenshots, `log.txt`, `result.txt`, and `game.log` when the run failed. `result.txt` starts with `PASS` or `FAIL`, then one line for each failure. The exit code is 1 when any target fails.
- Harness folders, logs and Sway logs are under `<temp dir>/letterpress-harness-<uid>/<checkout name>-<8 hex>/`. A run aborts at once if another game already uses the folder of its target.
- `python -m tools harness --help` lists the options: `--suite` (names or `.txt` paths), `--out`, `--timeout`, `--jobs`, `--config` (a `config.json` to seed), `--option KEY:VALUE` (an `options.txt` entry of the game), `--gui-scale` (0 is auto, which the regions of the suites expect), `--backend opengl|vulkan` (26.2 and later) with `--vulkan-validation`, and `--loader quilt|quilt-dev` (Fabric targets).
- The verdict (`tools/harness/verdict.py`) fails a run for: a line that starts with `!` in the harness log (a command that failed or an expectation that did not hold), `Letterpress ready` missing from the game log, a command that the game rejected, the death of the player, a missing hooks line, a hook counter that is zero when its glyph work was due, a screenshot that is missing or not 1600 x 900, a `framechanged` or `framesame` that did not hold, and a game that did not get to `quit`.
- `MouseGrabMixin` (harness only) stops the game from grabbing the mouse while the harness runs.

Suites in `tools/harness/suites/`:

| Suite | What it covers |
|-------|----------------|
| `boot` | The smallest run: title screen, settings menu, `fonts`, `glyphs`, quit. Needs no font and no world. |
| `shots` | One screenshot per feature on each version: the title screen with the game's font and with a system font, the settings menu, a test room with name tags and chat in each style, colors and scripts that are not Latin, and obfuscated text. |
| `legacy-extra` | What `shots` does not show on 1.8.9 and 1.12.2: the mod list of Forge and its Config button, the menu that it opens, the debug screen, the scoreboard, a sign, item counts, the chat while it fades. |
| `modern-extra` | The same for 1.16.5 and later: a sign, names behind a wall, the sidebar, the boss bar, the title, item counts, tooltips, the debug screen, the player list, wrapped chat, the input line. |
| `menu` | Each page of the settings menu at four sizes of the window: every label fits, and nothing lies over something else. |
| `mod-list` | The mod list of Forge and NeoForge with the icon of the mod, and its Config button. |
| `scene-modern`, `scene-legacy` | The test room. A suite gets one with a line `scene`; they are not run alone. |

Rules for suites:

- A suite is a text file, one command per line, `#` for comments, ASCII only. Write other characters as escapes (`\uXXXX` in `glyphs` and `expect glyphs`).
- Suites are written for the newest Minecraft. `tools/harness/script.py` rewrites lines for older versions (heights before 1.18, entity names, the form of `CustomName`); a line that starts with `modern:`, `legacy:`, a loader (`forge:`) or a version bound (`>=1.20:`, `<1.21.5:`) runs only there, and prefixes can follow each other.
- Put a short `wait` after `menu` commands before a screenshot, and between a `menu click` on a text field and `type`.

Commands (see `Harness.addVerbs` and the classes next to it):

| Command | Does |
|---------|------|
| `wait <ticks>` | Waits that many client ticks. |
| `world <name>`, `waitworld` | Creates or opens a test world; waits until the player is in it. |
| `run <command>` | Runs a game command on the singleplayer server (a rejected command fails the run). |
| `hud on\|off` | Shows or hides the HUD. |
| `menu open [<page>]`, `menu home`, `menu click <part>`, `menu part <part> = <words>` | Open the settings menu, click a part of it by its id (`close`, `menu/0`, `letterpress.size/0`), check the words of a part. |
| `menu fits`, `menu walk`, `menu screen <class or none>` | Check that the open page fits, walk over all pages at four sizes with a picture of each, check which screen is open. |
| `menu press <X key>`, `menu controls [<text>]`, `menu bind <key>` | Press a real key through the X server, check the entry in the controls of the game, change its key. |
| `type <text>`, `key <name>`, `keydown <name>`, `keyup <name>`, `mousedown <x> <y>`, `mouseup <x> <y>` | Keyboard and mouse input, in GUI pixels. |
| `mod on\|off` | Turns the mod on or off. |
| `font <name>\|auto\|none`, `layer <font>`, `tune <slider> <value>` | Set the stack to one font (`auto` takes the first of a list of common families, else the first of the catalog), add a layer, set a slider or `color RRGGBB` of the last layer. |
| `waitfonts [ticks]`, `fonts`, `glyphs <text>` | Wait until the fonts have loaded and the game uses them; log the layer status; log which characters have a glyph. |
| `expect glyphs <text>`, `expect noglyphs <text>` | Check that all or none of the characters have a glyph. |
| `screenshot <name>` | Saves the frame as a PNG. |
| `keepframe [<left> <top> <right> <bottom>]`, `framechanged <name>`, `framesame <name>` | Keep a part of the frame (percent) and compare a later frame with it. |
| `hooks` | Logs how often each hook of the mod ran (the tool adds it before `quit`). |
| `quit` | Waits for pending screenshots (200 ticks at most), then closes the game. |

`Harness.QUIT_TICKS` (10 seconds) must stay well under `EXIT_SECONDS` (30) of `tools/harness/session.py`, which stops a game that still runs after its `quit`.

## Code conventions

### Architecture

- `core/` compiles for Java 8 (`options.release = 8`) and must not reference Minecraft, loader, Mixin, LWJGL, Swing or ImageIO types, or `java.awt` outside `core/font/awt` (Checkstyle enforces this). It has no Stonecutter comments.
- Never write to `System.out` or `System.err` in core; use `Platform.info` and `Platform.warn`.
- Mixin handler methods must be prefixed with `letterpress$` (enforced by `python -m tools lint`). Keep original target names on `@Shadow` and `@Accessor` members.
- Keep mixin handlers thin: take the inputs and hand them to an adapter helper; keep decisions in `core/`.
- Config types are immutable; updates return a new instance through `with*` methods.
- Add JUnit 5 tests in `core/src/test/` for a change of core behavior. A test that needs a font uses one of the machine and skips without one, or builds a font file in memory (`TestFont`).

### Modern Stonecutter code

- Put code that belongs to one glyph API generation in a class that is wrapped as a whole file in the matching constant of `modern/stonecutter.gradle` (`raw_glyph`, `sheet_glyph`, `sheet_glyph_gpu`, `unbaked_glyph`). Use version predicates only for isolated API changes.
- When a shared method collects several version branches, move them into a version shim or into the class of a family.
- Every version in a `//? if` or `//? elif` condition must be a row of the boundary table in [architecture.md](architecture.md#version-conditions-modern) (`python -m tools lint` checks this).
- Shared files in `modern/` must stay Java 8 compatible, because the 1.16.5 node compiles for Java 8.

### Style and commits

- Checkstyle (`core/config/checkstyle/checkstyle.xml`, zero warnings) enforces for core: 150-character lines, no unused imports, import order (third party, blank line, `java`/`javax`, blank line, static), `{` at the end of the line, no `TODO` or `FIXME`, files up to 794 lines, methods up to 105 lines. To suppress a check in one place, use `@SuppressWarnings("checkstyle:<check>")`.
- All text files are 100% ASCII, with spaces only (no tabs), no trailing whitespace, and a newline at the end (`python -m tools lint`). Write other characters in Java as `\u` escapes.
- Comments: none, unless something is truly obscure: an invariant, an ordering constraint, a quirk of a driver or of the game. A comment says why, never what, and the name of a method or a constant says the rest. No `TODO`.
- Use Conventional Commits for titles (imperative, at most 72 characters, no trailing period): `feat`, `fix`, `perf`, `refactor`, `test`, `docs`, `ci`, `chore`.

## Release

Only a version tag releases. A push to `master` and a pull request build and check all jars and publish nothing.

1. Check that CI is green on `master`, set `mod_version` in `modern/gradle.properties`, and add the section of the version to `CHANGELOG.md`. `python -m tools release-notes X.Y.Z` must print it.
2. Push the commit, then the tag: `git tag vX.Y.Z && git push origin vX.Y.Z`.
3. `.github/workflows/ci.yml` builds the jars with the version of the tag, checks them, and makes the GitHub release with the changelog section and provenance attestations.
4. The same run updates the [Modrinth project](https://modrinth.com/mod/letterpress): `modrinth.yml` uploads each jar, `modrinth-environment.yml` marks the uploads as client-only (Modrinth can take Forge and NeoForge jars for client and server), and `modrinth-page.yml` sets the description from `modrinth/DESCRIPTION.md`. This needs the repository variable `MODRINTH_PROJECT_ID` and the secret `MODRINTH_TOKEN` with the scopes to create and write versions and to write projects. Without the variable CI skips these jobs.

The three Modrinth workflows can also be started by hand, for example to repeat an upload that failed (delete its partial version on Modrinth first) or to update the description between releases: `gh workflow run modrinth-page.yml`.

## Changelog

`CHANGELOG.md` has one `## X.Y.Z` section per release, newest first. It lists the changes that a player sees, not the commits: one bullet each, `- type: Sentence` (imperative, no trailing period, ASCII), with the types in the order `feat`, `fix`, `perf`, `compat`, `config` (`config!` when players must edit their config). `python -m tools release-notes X.Y.Z` prints a section.
