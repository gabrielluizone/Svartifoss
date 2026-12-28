# Shared player pieces

Proposal for review after the [45-layout option audit](watch-layout-options.md).
The 8-bit photo filter is available now. The choices below describe future work.
Existing layouts keep their current appearance and tap zones when a theme has no overrides.

## What a theme author could do

Start with Bento. Keep its cover rectangle, text and controls. Choose Cookie's lobed mask,
use the 8-bit photo filter and put Ticket's barcode under the title. The user can change
one selection without importing the rest of Ticket or changing what a tap does. On a layout
that has no cover window, the author can add one and choose its size and anchor.

## Inventory and proposed reuse

Each row identifies the source for a reusable drawing or behavior. A bare edge ring,
the shared photo filters, ordinary text styles and standard press feedback already work
across layouts. They are omitted where the layout adds nothing to them. Archived
layouts remain useful sources.

| Layout | Cover, mask or surface | Progress and movement | What to expose independently |
| --- | --- | --- | --- |
| Classic | Full backdrop and quadrant hints | Edge feedback on touch | Hint positions, icon scale and press feedback |
| Expressive | Soft lobes around the central button | Shape changes with playback and a wave follows the transport | Lobed mask, button transition and wave path |
| Vinyl | Album label, record grooves and highlight | Circular scale around the record | Disc, groove texture, glint and concentric progress |
| Poster | Unobstructed image with a low play mark | Short line above the footer | Low text and play anchors, line that yields to bottom buttons |
| Studio | Full image and a small lower orb | Arc around the orb with time inside | Orb frame, radial gauge and time placement |
| Halo | Circular artwork with a luminous surround | Progress around the portrait | Circle, glow and ring with separate radii |
| Aurora | Rounded gradient card, flare and side-aligned caption | Line and play mark share the lower edge | Card material, flare, italic heading and offset controls |
| Eclipse | Tonal field surrounding the center | Open 250-degree arc | Arc span, starting angle and endpoint style |
| Spectrum | Equalizer bars seeded from track identity | Bars rise during playback and light in sequence | Bar texture, progress fill and optional motion |
| Material | Centered transport and compact header | Press feedback around the controls | Button group, palette and header spacing |
| Immersive | Full image with a compact text overlay | Shared track transition | Image-safe text band and minimal chrome |
| Depth | Full-bleed photograph, two hazes, vignette and floor gradient | Lower hairline | Separate haze positions, vignette, floor and line |
| Carousel | Five masked cards with shaded neighbours | Cards and labels travel together on skip | Queue rail, depth offsets, mask and travel direction |
| Chat | Day chip, avatar, voice bubble and tail | Played portion of a voice waveform | Avatar slot, bubble outline, day chip and waveform |
| Split | Cover and flat or blurred panel on one continuous image | The seam stays aligned on a change | Seam position, shared image coordinates and lower material |
| Note | Cover medallion and two styles in one sentence | Inline title scrolling | Medallion, inline credit pattern and separator |
| Verse | Lyric reel with a compact heading | Active line scroll and line-relative hairline | Lyric block, focus motion and optional line time source |
| Metadata | Small shaped identity picture and field table | Millisecond position row | Identity header, selected rows and independently visible timer |
| Artist | Performer photograph and artist-first hierarchy | Shared photograph transition | Image source, reversed text order and priority |
| Ribbon | Tall sleeve between four narrow queue capsules | Short rail line and neighbour changes | Capsule rail, portrait mask and line |
| Frame | Artist chip and wide clipped photograph on a card | Progress clipped to the photograph | Card, badge and image-bound progress |
| Matejdro | Dimmed cover with classic text placement | Quadrant feedback | Dim preset, typography and gesture hints |
| Glance (now_playing) | Three controls with a shared rail | Timeline and glowing thumb | Rail spacing, button finish, timeline and thumb |
| KitKat | Compact transport with its own proportions | Timeline and glowing thumb | Alternate rail geometry using the same controls |
| Basalt | Cover-lit columns and waterfall | Water follows position and freezes on pause | Column mask, moving boundary and water or ice texture |
| Satellite | Current and next cover discs | Orbit with a trailing ribbon | Orbit path, trail and next-cover marker |
| Movement | Mechanical dial, subdials and small cover | Track hand, minute and second counters, wall clock | Dial plate, hand type and independent time sources |
| Swell | Artwork below a waterline with two-sided text contrast | Water rises, waves flatten on pause | Fill mask, wave motion and contrast at the boundary |
| Cassette | Artwork on tape spools | Tape transfers between rotating reels | Reel pair, tape-length mapping and rotation |
| Acoustic | Wood, sound hole, rosette and strings | Sequential inlays, vibrating strings | Wood, string overlay and rosette meter for player or seek panel |
| Lunar | Moon-shaped cover and star field | Phase reveals the image | Phase mask, direction and sky texture |
| Departures | Split-flap cells for clock, track and queue | Flaps turn when the song begins | Cell texture, flip transition and optional next row |
| Cutout | Text-shaped photo with fitted letter widths | Letters light in reading order | Text mask, line fitting and letter fill |
| Tuner | Soft album light, radio scale and needle | Scale turns beneath a stationary pointer | Dial ticks, light, pointer and next-station label |
| Countdown | Large photo-filled digits with four label anchors | Optional draining fill follows remaining time | Digit mask, drain direction and independent label anchors |
| Ticket | Paper, tear line and cover stub | Barcode fills with ink | Perforation, stub, paper material and barcode meter |
| Transit | Map line and album station | Train moves toward the next title | Station markers, route, vehicle and optional queue labels |
| Side A | Record label with curved lettering | Title then artist illuminate along the path | Circular label, curved text and ordered letter fill |
| Wheel | Cover surrounded by four action marks | Ring fills around the marks | Icon ring and radial meter, using actual assigned actions |
| Stars | Song-specific sky | A line lights stars in order | Seeded star field, connected path and node glow |
| Encore | Six angled bands of repeated text | Alternating motion with sequential ink fill | Text bands, travel and per-band progress |
| Bento | Rounded translucent cover, clock, playback and metadata tiles | Progress fills the playback tile | Tile material, corner radius, tile fill and independent marks |
| 8-bit | Dithered cover, pixel type and dialogue box | Remaining life in discrete steps | Existing photo filter, pixel frame, dialogue and life meter |
| Kaleido | Sixteen mirrored cover wedges | Wedges brighten in order over a turning image | Mirror count, wedge lighting and rotation |
| Cookie | Twelve soft lobes around upright artwork | Rotating mask and curved progress | Lobe count, mask motion, edge stroke and button placement |

## Proposed order

1. **Artwork and masks.** Keep `CoverTreatment` for picture operations. Reuse
   `CoverShapePaths` for ordinary outlines. Extract Cookie's path and Lunar's phase
   mask first. Apply a shape at the destination rectangle, after filtering the photo.
   The backdrop remains separately editable. Verify both a card layout and a layout
   with no native card before offering a mask in every theme.
2. **Progress.** Extract a meter that takes bounds, colors and an optional fraction.
   Reuse it in a player slot and in `SeekSkinMeter`. Start with a line, the Ticket
   barcode and the Acoustic rosette. Keep the current Acoustic seek drawing as an
   option. Distinguish elapsed, remaining and lyric-line progress. For live streams
   use a steady mark instead of a false endpoint.
3. **Surfaces and text.** Reuse `BackgroundLayerStack` ordering and the existing
   glass renderer. Show a numbered comparison of solid gray, translucent, glass
   and blurred tiles before developing those choices. Make every panel sample only
   layers beneath it. Share straight, inline, curved and picture-filled text with
   legibility checks over both halves of a moving fill.
4. **Movement and data.** Give a mask, picture and meter separate motion choices.
   Use `SceneClock`, stop decorative motion under the watch motion policy, and keep
   ambient drawings static. Reuse the same queue window for Carousel, Ribbon and
   Satellite. Missing neighbours remove their marks. Missing lyrics fall back to the
   track clock when a track duration exists.

## Compatibility and release checks

- A layout supplies initial values. Overrides belong to the theme's scoped preferences.
  Preserve the distinction between a missing key, an explicit disable and an explicit
  choice. Resetting one piece restores the layout default without rewriting the others.
- Share geometry and expensive preparation in `common`. Keep one prepared image per
  visible destination where necessary. Avoid processing a full queue or allocating
  bitmaps during animation. Keep touch routing independent of decorative geometry.
- Register new choices in the editor, search, preview, watch, sync, export and import.
  Update `community-theme-constraints.json` and `VALUE_MINIMUM_APP_VERSIONS` in
  `schema.mjs` for new values. Older clients must receive a supported fallback.
- Compare an untouched theme with its current rendering, then swap one piece at a time
  on unrelated layouts. Include paused edits, absent artwork, live streams, missing
  metadata, large text, reduced motion, always-on mode and a save/export/import cycle.
