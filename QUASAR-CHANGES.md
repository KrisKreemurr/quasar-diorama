# Quasar MC changes to Diorama

Fork of Diorama (MIT, Dara Adedeji) for the Quasar MC modpack (Minecraft 26.3, NeoForge). Branch `quasar/26.3`.
Only the `26.3-neoforge` target is built (CI: `.github/workflows/build.yml`, artifact `quasar-diorama-26.3`).

- 2026-11-26: fork set up; jar renamed `QuasarDiorama-*` (mod id unchanged, `diorama`).
- 2026-11-26: no freeze when changing dimension. `MapSession.forLevel` ends the old session with `end(false)` while
  still in a world: `MapLevel.close(false)` keeps finished bakes without waiting for running ones (was up to 3 s),
  and `TileStore.close(false)` / `SeenBlocks.close(file, false)` queue their saves on the writer/disk thread
  without waiting (profile: ~1 s at 0 FPS on every portal crossing). Quitting the world still waits.
- 2026-11-26: cave sight spreads at most every 5 ticks while moving (`SIGHT_MIN_TICKS`). One spread visits up to
  60,000 blocks on the render thread and moving changes the eye block almost every tick; in the Nether
  (`hasCeiling`, always "underground") it was ~14% of render-thread time.
- 2026-11-26: map screen depth gauge draws its block column as one `QuadsElement` (via `MapCanvas.solids`) instead
  of one `fill()` per run and strip; vanilla's `GuiRenderState.addGuiElement` intersection search made hundreds
  of fills quadratic (~7% of the frame with the map open in the Nether).

## Minimap radar refresh rate (radar-cache-1)
Settings → Radar → "Minimap radar refresh": Every frame / 120 / 60 (default) / 30 / 15 per second. The radar
(mob/player icons, item pictures, names) is drawn and recorded on refresh frames; in between, the recorded GUI
pieces are handed in again (`RadarCache`, `GuiRenderStateRecorderMixin`). The map tiles still draw every frame,
and moving, resizing, turning or changing layer redraws at once. JFR before: radar ≈ 7.5 % of the render thread.

## GPS-style minimap (radar-cache-2)
- Radar refresh default 20/s (the game's tick rate); steps Every frame / 120 / 60 / 30 / 20 / 15 / 10 / 5 / 2.
- "Minimap static" (Radar tab): noise over the map, default 20 %, flickers at the radar refresh rate
  (`MinimapNoise`, one premade 256² texture at a random offset; one quad square, 3-px rows round).

## Minimap as one picture (minimap-texture-1)
With "Whole minimap at radar rate" on, refresh frames also paint the minimap into a window-sized texture
(`MinimapTexture`: a private `GuiRenderer` whose draws `GuiRendererTargetMixin` points at the texture, run at the
start of the game's GUI render). Frames in between add one premultiplied blit of the minimap's area instead of
replaying its pieces, which still cost the GUI's layering/sort/mesh every frame (JFR 2026-12-11: minimap ≈ 8 % of the
render thread at ~500 FPS). Falls back to replaying if a recording holds a picture-in-picture piece or the texture
fails.
