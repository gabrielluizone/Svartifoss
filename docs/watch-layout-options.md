# Player layout option audit

> This is a picture of 28 December 2026. Since 2 January 2027 a test changes every setting of every
> layout on each push and fails when one is stuck (`LayoutPiecesTest`, see
> [screenshots.md](screenshots.md#every-setting-on-every-layout)), and most of the dashes and fixed
> pieces below are gone. What a layout still cannot do, and why, is listed in
> `common/src/testShared/java/com/svartifoss/snfell/common/pieces/LayoutLimits.kt`.

On 28 December 2026 the Pixel 3 rendered 1,215 layout and option pairs, including controls
that the editor suppresses on some layouts. The TicWatch Pro 5 captured a baseline for each
of the same 45 layouts and 319 changes. A dagger marks an archived preset.

## Reading the table

Each measurement is **phone / watch**. The phone number counts distinct coarse images
for the sampled values. The watch percentage is the fraction of the 466 × 466 frame that
changed from its baseline. The watch compared one alternative per column. These numbers
measure different things. A small percentage is normal for a small piece of text.

- **Image** describes where a photograph can appear. A window stays visible on a hidden
  background. A linked image disappears with the background. A backdrop has no separate
  foreground cover. A dash under Shape means there is no shape picker.
- **Style** compared cover, blur, frost, black and white, and blurred black and white on the
  phone. The watch compared cover with blur. **Filter** compared none, monochrome and
  8-bit on the phone and none with monochrome on the watch. Both used a visible cover.
- **Shape** compared rounded, superellipse and shield on the phone. The watch changed the
  default shape to shield. Note, Chat and Metadata also passed the No cover switch.
- **Font** compared Google Sans and Casual. **Colors** shows the smaller of the two preview
  counts for independent title and artist edits. The watch changed both to complementary
  together. **Ring** compared solid and dots. **Title** and **Artist** toggled each line.
  A fixed title forms the drawing itself, so the editor skips its switch.
- **Other switches** lists the optional source mark, track time and inner progress found in
  the preview and checked against the watch renderers. These were outside the seven main
  watch comparisons. Poster needs the bottom band free. Metadata needs Playback enabled
  and a position. Countdown always draws time and offers the counting direction.

| Layout | Image | Style | Filter | Shape | Font | Colors | Ring | Title | Artist | Other switches |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| `classic` | backdrop | 5 / 90.0% | 3 / 92.8% | — | 2 / 5.9% | 2 / 5.1% | 2 / 6.5% | 2 / 7.7% | 2 / 8.1% | mark, time |
| `expressive` | backdrop | 5 / 30.1% | 3 / 37.1% | — | 2 / 3.3% | 2 / 1.6% | 2 / 8.7% | 2 / 3.8% | 2 / 3.5% | mark, time |
| `vinyl` † | linked | 5 / 77.0% | 3 / 81.4% | — | 2 / 1.2% | 2 / 1.0% | 2 / 7.3% | 2 / 1.6% | 2 / 1.7% | mark, time, inner |
| `poster` | backdrop | 5 / 89.9% | 3 / 93.7% | — | 2 / 2.0% | 2 / 1.5% | 2 / 7.2% | 2 / 1.9% | 2 / 2.2% | mark, time, inner |
| `studio` | backdrop | 5 / 90.1% | 3 / 93.5% | — | 2 / 1.3% | 2 / 1.0% | 2 / 7.3% | 2 / 1.5% | 2 / 1.5% | mark, time, inner |
| `halo` † | linked | 5 / 83.1% | 3 / 94.9% | — | 2 / 1.4% | 2 / 0.9% | 2 / 7.4% | 2 / 4.0% | 2 / 2.9% | mark, time, inner |
| `aurora` † | backdrop | 5 / 86.3% | 3 / 91.7% | — | 2 / 1.6% | 2 / 1.2% | 2 / 7.4% | 2 / 1.6% | 2 / 1.6% | mark, time, inner |
| `eclipse` † | backdrop | 5 / 83.0% | 3 / 86.5% | — | 2 / 1.4% | 2 / 1.1% | 2 / 7.7% | 2 / 1.8% | 2 / 1.8% | mark, time, inner |
| `spectrum` † | backdrop | 5 / 87.8% | 3 / 92.2% | — | 2 / 3.6% | 2 / 3.4% | 2 / 9.8% | 2 / 3.9% | 2 / 4.0% | mark, time, inner |
| `material` | backdrop | 5 / 88.3% | 3 / 92.0% | — | 2 / 2.0% | 2 / 1.4% | 2 / 7.4% | 2 / 1.7% | 2 / 0.8% | mark, time |
| `immersive` | backdrop | 5 / 81.2% | 3 / 88.2% | — | 2 / 2.1% | 2 / 1.3% | 2 / 7.5% | 2 / 1.0% | 2 / 2.0% | mark, time |
| `depth` † | window | 5 / 19.3% | 3 / 92.6% | — | 2 / 1.3% | 2 / 0.9% | 2 / 7.2% | 2 / 0.7% | 2 / 1.6% | mark, inner |
| `carousel` | window | 5 / 71.3% | 3 / 93.3% | 3 / 3.1% | 2 / 1.1% | 2 / 0.8% | 2 / 7.3% | 2 / 0.6% | 2 / 0.5% | mark |
| `chat` | window | 5 / 58.6% | 3 / 61.7% | 3 / 0.6% | 2 / 9.1% | 2 / 1.2% | 2 / 7.6% | 2 / 15.0% | 2 / 14.0% | time |
| `split` | linked | 5 / 17.7% | 3 / 87.2% | — | 2 / 1.7% | 3 / 1.6% | 2 / 7.4% | 2 / 1.0% | 2 / 2.2% | mark |
| `note` | window | 5 / 87.5% | 3 / 93.2% | 3 / 1.8% | 2 / 2.7% | 2 / 2.3% | 2 / 8.7% | 2 / 1.3% | 2 / 1.4% | time |
| `verse` | backdrop | 5 / 92.5% | 3 / 95.4% | — | 2 / 1.1% | 2 / 1.0% | 2 / 7.6% | 2 / 1.4% | 2 / 1.8% | time, inner |
| `metadata` | linked | 5 / 87.3% | 3 / 92.8% | 3 / 0.5% | 2 / 1.5% | 2 / 0.7% | 2 / 7.5% | 2 / 3.8% | 2 / 3.4% | time |
| `artist` | backdrop | 5 / 89.4% | 3 / 92.8% | — | 2 / 2.3% | 2 / 1.5% | 2 / 7.8% | 2 / 2.6% | 2 / 1.4% | mark, time |
| `ribbon` | window | 5 / 82.1% | 3 / 93.7% | — | 2 / 3.1% | 2 / 2.1% | 2 / 7.6% | 2 / 1.3% | 2 / 1.3% | mark, inner |
| `frame` | window | 5 / 53.8% | 3 / 67.2% | — | 2 / 2.0% | 2 / 3.8% | 2 / 7.9% | 2 / 1.3% | 2 / 3.5% | mark, time, inner |
| `matejdro` † | backdrop | 5 / 85.8% | 3 / 89.7% | — | 2 / 6.0% | 2 / 8.5% | 2 / 11.5% | 2 / 9.7% | 2 / 2.8% | mark, time |
| `now_playing` | backdrop | 5 / 82.5% | 3 / 86.1% | — | 2 / 1.3% | 2 / 0.9% | 2 / 6.1% | 2 / 1.4% | 2 / 1.6% | mark, time, inner |
| `kitkat` | backdrop | 5 / 88.7% | 3 / 92.4% | — | 2 / 1.6% | 3 / 1.0% | 2 / 6.5% | 2 / 5.0% | 2 / 4.6% | mark, time, inner |
| `basalt` | window | 5 / 91.6% | 3 / 93.6% | — | 2 / 46.2% | 2 / 46.1% | 2 / 51.7% | 2 / 45.9% | 2 / 45.4% | — |
| `satellite` | window | 5 / 88.3% | 3 / 92.6% | — | 2 / 8.7% | 2 / 8.6% | 2 / 15.1% | 2 / 9.6% | 2 / 10.0% | time |
| `movement` | window | 5 / 29.3% | 3 / 31.6% | — | 2 / 10.3% | 2 / 10.4% | 2 / 16.6% | 2 / 10.2% | 2 / 10.0% | — |
| `swell` | window | 5 / 43.9% | 3 / 92.2% | — | 2 / 14.7% | 2 / 13.7% | 2 / 20.0% | 2 / 18.2% | 2 / 14.7% | time |
| `cassette` | window | 5 / 81.4% | 3 / 86.6% | — | 2 / 17.9% | 2 / 17.8% | 2 / 23.3% | 2 / 17.3% | 2 / 16.6% | time |
| `acoustic` | window | 5 / 64.4% | 3 / 89.0% | — | 2 / 38.4% | 2 / 39.1% | 2 / 44.9% | 2 / 39.7% | 2 / 38.6% | time |
| `lunar` | window | 5 / 80.6% | 3 / 92.8% | — | 2 / 14.5% | 2 / 14.5% | 2 / 21.2% | 2 / 14.1% | 2 / 13.8% | — |
| `departures` | backdrop | 5 / 60.0% | 3 / 61.7% | — | 2 / 16.1% | 2 / 16.6% | 2 / 23.9% | 2 / 16.3% | 2 / 16.0% | time |
| `cutout` | window | 5 / 87.2% | 3 / 93.3% | — | 2 / 5.5% | 2 / 9.8% | 2 / 10.8% | fixed | 2 / 3.5% | — |
| `tuner` | window | 5 / 66.9% | 3 / 84.9% | — | 2 / 10.2% | 2 / 10.4% | 2 / 17.8% | 2 / 76.9% | 2 / 93.6% | time |
| `countdown` | window | 5 / 87.2% | 3 / 69.2% | — | 2 / 11.5% | 2 / 11.3% | 2 / 17.2% | 2 / 11.1% | 2 / 11.5% | — |
| `ticket` | window | 5 / 51.6% | 3 / 44.8% | — | 2 / 3.7% | 2 / 2.5% | 2 / 8.1% | 2 / 2.1% | 2 / 1.0% | time |
| `transit` | window | 5 / 83.7% | 3 / 65.4% | — | 2 / 7.0% | 2 / 7.1% | 2 / 13.8% | 2 / 7.7% | 2 / 7.6% | time |
| `side_a` | window | 5 / 77.5% | 3 / 71.1% | — | 2 / 22.1% | 2 / 22.5% | 2 / 29.9% | 2 / 22.2% | 2 / 22.0% | — |
| `wheel` | window | 5 / 40.8% | 3 / 44.4% | — | 2 / 18.7% | 2 / 18.9% | 2 / 25.9% | 2 / 18.6% | 2 / 18.7% | — |
| `stars` | backdrop | 5 / 86.4% | 3 / 68.6% | — | 2 / 10.2% | 2 / 10.2% | 2 / 15.5% | 2 / 5.5% | 2 / 4.6% | — |
| `encore` | backdrop | 5 / 79.7% | 3 / 67.4% | — | 2 / 23.9% | 2 / 36.1% | 2 / 32.9% | fixed | 2 / 26.3% | — |
| `bento` | window | 5 / 18.4% | 3 / 29.1% | — | 2 / 1.4% | 2 / 1.8% | 2 / 8.7% | 2 / 1.2% | 2 / 1.3% | time |
| `eight_bit` | window | 5 / 50.7% | 3 / 65.5% | — | 2 / 49.1% | 3 / 49.2% | 2 / 56.8% | 2 / 49.2% | 2 / 49.7% | time |
| `kaleido` | window | 5 / 63.5% | 3 / 59.7% | — | 2 / 48.5% | 2 / 49.1% | 2 / 55.5% | 2 / 50.5% | 2 / 50.6% | time |
| `cookie` | linked | 5 / 54.7% | 3 / 39.5% | — | 2 / 6.1% | 3 / 6.7% | 2 / 13.8% | 2 / 6.7% | 2 / 6.8% | time, inner |

## Reproducing and interpreting the checks

With a GitHub debug build on the phone, run `scripts/check-player-options.sh -s SERIAL`.
The debug receiver renders built-in profiles in memory, with a sample source mark and no
mini buttons. It checks the editor capability gates and fails on rendering errors, incomplete
rows, identical pictures for an offered control, or collisions among the artwork probes.
The full report is in the app's `files/preview_sweep/options-with.tsv`. The additional
probes include the edge switch, clock, title and artist fonts, title weight, Acoustic
strings and Countdown positions and drain. The photos in the preview are samples.

The watch run used temporary debug instrumentation around `SimulatedSongReceiver`,
in-memory scoped preferences and Android PixelCopy. Playback could advance and the phone
could resynchronise during a comparison. Changed pixels alone cannot prove that a specific
window or glyph changed. The watch percentages are a smoke test. They include the full
rectangular surface before the round display clips its corners. They are not a quality ranking.
The test did not enumerate every filter, font, queue, or combination on the watch.

A separate paused Bento check kept the same synthetic track and bitmap. The baseline,
monochrome, blur and frost initially produced identical frames. After the fix, the cover
itself changed in each case while the title, paused state and position stayed put.
The phone test also exercises Ribbon and Frame with their own artwork windows. The
JVM tests guard against a changing background concealing a raw foreground image.

## Decisions from the audit

- Apply frost, pixelation, color filters and image blur to the picture once. A Square
  background keeps the inset sharp. Its corner blur and background veils stay behind it.
  Keep the raw picture for accent extraction and ambient mode.
- Reuse the treatment for the visible queue neighbours in Carousel and Ribbon and the
  next cover in Satellite. The queue list itself keeps its own settings.
- Respect the blur radius even when the source bitmap is unchanged. Wait for a pending
  palette before publishing a new song, while allowing edits to the current song.
- Depth draws its own full cover even when the backdrop is hidden. Metadata follows the
  backdrop. Aurora uses the chosen text styles. Metadata's position row follows track
  time visibility without hiding output or address rows.
