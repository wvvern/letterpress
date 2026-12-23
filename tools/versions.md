# What changed in which Minecraft version

| Boundary | Main API change |
|----------|-----------------|
| `1.17` | `InputConstants` key codes, `RenderSystem.setShaderTexture` |
| `1.18` | SLF4J logging; Forge `fmllegacy`/`fmlclient` packages renamed |
| `1.19` | `Component.literal`, `ConfigScreenHandler`, `GlyphInfo.bake` and `SheetGlyphInfo` |
| `1.19.3` | Harness only: `Registries`, `WorldOptions` and `WorldDataConfiguration` for a new world; the sound volume is an option object |
| `1.20` | `GuiGraphics` |
| `1.20.2` | `mouseScrolled` with 4 numbers; `Screen.render` draws the background |
| `1.20.3` | Harness only: `WorldOpenFlows.createFreshLevel` takes the screen; `checkForBackupAndLoad` |
| `1.20.5` | `GlyphProvider.Conditional` and `FontOption`; `getBearingLeft`/`getBearingTop` |
| `1.21.2` | GUI blits take a render type; `NativeImage.setPixel` takes ARGB (`setPixelRGBA` before) |
| `1.21.4` | `BakedGlyph.GlyphInstance` has the shadow of a glyph; before, text draws its shadow in a pass of its own |
| `1.21.5` | `GpuTexture`; glyph `upload(x, y, GpuTexture)` |
| `1.21.6` | GUI render state, render pipelines; another signature of `CommandEncoder.writeToTexture` |
| `1.21.9` | Input event objects; `isKeyDown` takes a `Window`; `UnbakedGlyph`, `GlyphBitmap`, `GlyphStitcher`, font sets without a name |
| `1.21.10` | Harness only: `grabOrReleaseMouse` takes a `Window` |
| `1.21.11` | `Identifier`; `Screen.resize(int, int)`; `TextRenderable.Styled` |
| `26.1` | `GuiGraphicsExtractor`, unobfuscated game |
| `26.2` | `Gui.hud` (chat); another signature of `CommandEncoder.writeToTexture` |
| `26.3` | `com.mojang.renderpearl.api`, SDL window and text input; the debug screen has a scale of its own |
| `26.4` | `NativeImage.writeToGpuTexture` replaces `CommandEncoder.writeToTexture(..., NativeImage, ...)`; harness: `KeyEvent` adds `repeat` flag |
