# New layouts plan

> **Status: approved on 2026-12-26, all 20 layouts are in the app, and more were drawn on the same base since (`CLAUDE.md` has them). Open: battery and late frames on the real watch, and what of stage 7 waits for the release.** The owner saw 20 drawings and approved all of them. This file says how they get into the app and in what order.

| Stage | What | Status |
| --- | --- | --- |
| 1 | The shared drawing base, and Basalt from end to end | done in a cloud session, seen on the Wear OS emulator. Pending: battery and late frames on the real watch |
| 2 | Satellite, Lunar, Stars, Kaleido | done in a cloud session, seen on the Wear OS emulator. Pending: the real watch |
| 3 | Movement, Cassette, Acoustic, Tuner | done, equal to the drawings in every state (`SceneFacesTest`). Pending: the real watch |
| 4 | Transit, Wheel, Bento | done, compared with the drawings in every state in the phone app, and seen in the watch app with a song playing, both on the emulator. Pending: the real watch |
| 5 | Text as picture, first half: Swell, Side A, Countdown, Ticket | done, compared with the drawings in every state and in six languages in the phone app, and seen in the watch app with a song playing, both on the emulator. Pending: the real watch |
| 6 | Text as picture, second half: Cutout, Encore, Departures, 8-bit | done, compared with the drawings in every state and in six languages in the phone app, and seen in the watch app with a song playing and with a message, both on the emulator. Pending: the real watch |
| 7 | Community gallery, order in the pickers, documentation, battery and memory of all 20 | the profile script and `CLAUDE.md` are done. The new layouts come first in every list. The gallery and the public counts wait for the release of 5.0, battery for the real watch |

## 0. How to use this document

1. One stage is one session. Every stage leaves the app complete, with the finished layouts in the pickers and the others absent. End with the gate of the stage, update the table above in the same commit as the work, then report to the owner.
2. Section 4 lists what must not change. Read it first.
3. The drawings are in `tools/new-layouts/`, one file per layout, in dp of a 225 dp round screen. `tools/new-layouts/README.md` says how to render them. Port the numbers as they are. Section 6 adds what a drawing cannot say.
4. Everything is named by symbol or file, never by line number. Where the tree disagrees with this file, the tree wins for facts and this file wins for intent. Write the difference in the report.
5. Work in a worktree of your own. Other sessions edit the main checkout. A worktree needs `wearutils` (`git submodule update --init`) and links to the ignored files `local.properties`, `keystore.properties`, `release.keystore`, `mobile/google-services.json` and `youtube-api-key.properties`. Never print what is in them.
6. A cloud session has none of those ignored files, and no phone or watch. Set it up as `.github/workflows/tests.yml` does: the submodule, JDK 21, the Android platforms, and `.github/ci/google-services.placeholder.json` copied to `mobile/google-services.json`. That placeholder is only for unit tests, so never hand out an app built with it. A cloud session can write the code, run the unit tests and render the drawings. Installing, measuring on the watch and the owner's look need the owner's computer: leave those parts of the gate marked as pending in the table, never as done.
7. Until 5.0, app text goes only in `values/`, in English. There is no release in between and no change of `versionName`. A push needs the owner's permission each time.

## 1. What was approved

`tools/new-layouts/approved.webp` is the picture the owner approved, numbered as here.

| # | Name | Key | Stage | Redraws while playing | Font | Needs beyond the song itself |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Basalt | `basalt` | 1 | 30 a second | Space Grotesk | |
| 2 | Satellite | `satellite` | 2 | about 5 a second | Outfit | next cover |
| 3 | Movement | `movement` | 3 | once a second | Marcellus | the time of day as numbers |
| 4 | Swell | `swell` | 5 | 30 a second | Urbanist | |
| 5 | Cassette | `cassette` | 3 | 30 a second | Caveat, Fira Code for the counter | |
| 6 | Acoustic | `acoustic` | 3 | 30 a second | Fraunces | |
| 7 | Lunar | `lunar` | 2 | about once a second | Marcellus | |
| 8 | Departures | `departures` | 6 | once a second, and the flaps when the track changes | Saira, condensed | next title |
| 9 | Cutout | `cutout` | 6 | about 6 a second | Google Sans Flex, widths 25 to 151 | |
| 10 | Tuner | `tuner` | 3 | about 3 a second | Saira | next title |
| 11 | Countdown | `countdown` | 5 | once a second | Google Sans Flex, width 88 | |
| 12 | Ticket | `ticket` | 5 | about once a second | Bebas Neue | |
| 13 | Transit | `transit` | 4 | about once a second | Inter | previous and next titles |
| 14 | Side A | `side_a` | 5 | about 5 a second | Jost | icons of the left and right touch zones |
| 15 | Wheel | `wheel` | 4 | about 7 a second | Google Sans | icons of the four touch zones |
| 16 | Stars | `stars` | 2 | about 10 a second | Marcellus | |
| 17 | Encore | `encore` | 6 | 30 a second | Google Sans Flex, width 126 and narrower | |
| 18 | Bento | `bento` | 4 | about once a second | Google Sans | |
| 19 | 8-bit | `eight_bit` | 6 | twice a second | Press Start 2P | |
| 20 | Kaleido | `kaleido` | 2 | about 11 a second | Outfit | |

The rates come from how fast each drawing moves in a song of 3:20, on a screen with 2 pixels per dp: one redraw for each pixel of movement. They are arithmetic, not measurements.

**Cookie (`cookie`) is not one of the 20.** The owner asked for it on 2026-12-27, after the YouTube Music widget on their phone: a cover cut to a round shape with twelve soft points, a play button at the lower left and a pill with previous and next at the upper right. It is the first scene with buttons and the first that lies on the ordinary background. It redraws about 23 times a second while playing. Only the edge turns. The owner decided that on 2026-12-27, against a cover that turns with it and against the lines the widget has without a cover.

## 2. Decisions

| Subject | Decision |
| --- | --- |
| Which ones | All 20 (owner, 2026-12-26). This replaces the line of the roadmap that froze new layouts until 5.0. |
| New settings | None. The layouts use the settings that exist. The roadmap still freezes options. |
| Fonts on the watch | Seven families that only the phone has today go on the watch too: Outfit, Caveat, Fraunces, Saira, Urbanist, Jost and Press Start 2P, 1.70 MB in all. The owner knew the cost before approving. Every other family is still sent by the phone when a theme uses it. |
| Existing layouts | The 24 of today are not redrawn. One shared renderer for them stays out of scope for 5.0, as the roadmap says. |
| Release | None before 5.0. Names and any other text in English only until the translation pass. |
| Order of the stages | Open, for the owner to decide. Stage 1 comes first in any case. Stages 2 to 6 do not depend on each other, except that 6 uses what 5 builds. |

## 3. How they are built

### 3.1 One drawing for both apps

Today each layout is written twice: in Compose on the watch, and by hand on a Canvas in `WatchPreviewView` on the phone. Twenty more pairs would add a second copy of every drawing here and twenty chances for the phone to show something the watch does not draw.

The new ones are drawn once, in a new package `common/src/main/java/com/svartifoss/snfell/common/scene/`, on `android.graphics.Canvas`. The watch calls the drawing from one composable through `nativeCanvas`, the phone from one branch of `WatchPreviewView`. `VolumeFx`, `ProgressFx` and `OverlayBackdropPatterns` already work like this.

After stage 1, a new layout is one drawing file, one test file, one registry entry and one name. That is what makes the later stages small, and safe next to other sessions.

### 3.2 The parts

- **A scene** is one object per layout. It says what to prepare for a song and a size (`pictures`), draws a frame (`draw`), draws the always-on version (`drawAlwaysOn`), and says where the ordinary lines of text go (`slots`).
- **The state** a scene receives is plain values: cover, colours, progress (null for a live stream), position and length, playing or paused, the time of day as text and as numbers (null when the clock is off), titles before and after, icons of the touch zones, whether the title is a message such as "Nothing playing", and in always-on mode the ink, the brightness and which elements to show.
- **The geometry** of a scene is pure Kotlin without Android classes, tested on the JVM: positions, radii, the constellation, the line breaks of Cutout.
- **`SceneFaces`** is the registry: key, name, scene, what it draws, what it needs, how fast it moves, and its default settings.

### 3.3 One list instead of twenty places

These sets take the new keys from `SceneFaces` and not from literals: `ThemeAppearance.ALLOWED_BASE_FACES`, `FaceElements` (`WITHOUT_SOURCE_ICON`, `WITHOUT_TRACK_TIME`, `COVER_UNDER_HIDDEN_BACKGROUND_FACES`), `TextBlockPlacementSupport.ALIGN_FACES` (they are excluded from it; `POSITION_FACES` is an allow list already), `BackgroundLayerStack.SELF_BACKDROP_FACES` for the scenes that paint the whole glass, `PlayerBackgroundStyle.defaultForFace`, `composeFaces` in the watch's `MainActivity`, `AOD_STYLES_OVER_BLACK` in the preview, `VISUAL_STYLES` and `ARTLESS_STYLES` in `AodEditorModel`, and the allow lists of `PlayerEditorModel`, which decide the rows of the Player page.

The names live once, in `common/src/main/res/values/strings.xml`, and both `WatchFaceCatalog` and `WatchThemeRepository` read them from there. That is 20 strings to translate and not 40. The layout picker gets the new entries through `AppearanceOptionCatalog`, so no locale's copy of `wear_screen_face_entries` changes.

### 3.4 Text

- **Ordinary lines** (title, artist, clock, track time) are not drawn by the scene. The scene gives a slot: place, designed size and weight, lines, alignment. Each app fills it with the helpers it already has (`AdaptiveTitleText`, `ArtistLineText`, `TrackTimeText` and the clock on the watch; `drawTitlePlan`, `drawArtistLine` and `drawTrackTimeText` on the phone), so every text setting works without new code.
- **Picture text** is drawn by the scene, because the letters are the drawing. The eight layouts of stages 5 and 6 have it. It takes the colours chosen for its element and nothing else, and the other rows of that element are hidden for those layouts, on the Text page and in search.
- **Any language.** Outfit, Space Grotesk, Marcellus, Urbanist, Saira, Fraunces, Bebas Neue and Google Sans Flex have no Cyrillic, eight of the families have only part of Vietnamese, and none has Arabic. A line with any letter its font lacks is drawn whole in Google Sans, never half in each, and the system's font draws what Google Sans lacks too. `Paint.hasGlyph` cannot tell, because it counts the system's fonts too, so a small reader of the font's own `cmap` table answers, tested over the bundled files.
- **Joined scripts and right to left.** Text on an arc goes through `Canvas.drawTextOnPath`, whole, and is lit by a gradient, not letter by letter. Departures splits by grapheme, and draws a joined script whole across its flaps.
- **Sizes.** Nothing below `WatchTextSize`: 10 sp for support text and 12 sp for titles, also on a 192 dp screen, where every drawing shrinks to 85 %. Ordinary lines follow the system's font size. Picture text does not.
- **Screen readers.** Text on a canvas is invisible to TalkBack. Each layout has one description with the title, the artist and the state, and the play and pause action.

### 3.5 Font weights

Only Google Sans Flex has its axes connected today. Every other variable family is drawn at the weight its file starts at, which is a hairline for Outfit and Saira and black for Fraunces. The drawings use real weights and Saira's real widths. `FlexTypefaces` and `FlexTypefaceCache` become the general way to build a family at a weight and a width, with Google Sans standing in for missing letters. Only the new layouts ask for it, so no existing look changes. Cutout, Encore and Countdown set the optical size of Google Sans Flex to 144, and Fraunces and Inter take the size of the text as theirs, as the browser did in the drawings. Phones before Android 8 have no variable fonts, so their preview draws these families in Google Sans.

Each stage adds to the watch only the families it needs (file, licence copy, `CatalogFontContract.ON_WATCH`, `WatchTheme`): Outfit in stage 2 (111 KB), Caveat, Fraunces and Saira in 3 (1.25 MB), Urbanist and Jost in 5 (220 KB), Press Start 2P in 6 (118 KB).

### 3.6 Colours and cover

- `P.m`, `P.s` and `P.t` of a drawing are the main, second and third colour of the player, as the user's colour settings resolve them, moved to a tone: `a80` is tone 80 at the same hue. `Legibility.withTone` does it and knows the Material palettes. For the other colour treatments, keep the limits of chroma that `tones` in `tools/new-layouts/render.mjs` sets, or the dark tones come out more saturated than what was approved. A scene never picks a colour from the cover by itself.
- The cover is the one the player already has, so a filter, an artist's photo or a picture of the user's own reaches the new layouts too.
- Without a cover the scene uses its own material in dark tones of the accent. It never invents a picture.
- When the track changes, the new pictures fade in over the old ones, which stay opaque underneath. The album art animation setting turns it off.

### 3.7 Battery and memory

- A frame is drawn only when it would look different. Each scene says how fast it moves in dp per second, and the loop waits until that is one pixel, between once a second and 30 times.
- The loop asks `WatchMotion`: with animations removed, or in battery saver, only what follows the song moves. It does not run paused, hidden or in always-on mode. The position between two samples comes from the watch's own clock, as in the Metadata layout.
- What is fixed for a song (rock, dial, blurred cover, letters filled with the cover) is prepared off the main thread, at most two full-screen pictures per layout, and dropped 15 seconds after the last screen closes, with the connection's own covers (`CONNECTION_CLOSE_DELAY_MS`).
- In a frame there is no allocation, no blur, no shadow and no `saveLayer`. Round shapes are filled with a `BitmapShader` and not clipped, and at most one curved clip is used.
- The same code draws on a software canvas for the phone's thumbnails, so nothing may depend on a hardware canvas or on an API newer than 26 without a fallback.

### 3.8 The look of a new install and of an old one

`default_config.json` reaches new installs only, so the look of the new layouts is in code: the default settings of `SceneFaces`, returned by `FaceScopedPreferences.perFaceDefault`. An updated app and a new one show the same thing, and *Reset this layout* goes back to it by removing the keys.

They share these defaults: black background, clock and track time on, always-on style that follows the layout, and what Split and Verse have, which is no mini-button row and no edge ring, both still switchable. Panels take the album's colours, as on Expressive. Each layout adds its font and weights.

One step of the reading order has to skip them: an old shared album art style, from before settings were kept per layout, wins over a layout's own default today (`hasLegacyAlbumArtOverride`). It was never chosen for a layout that did not exist.

### 3.9 What every layout defines before it is done

- Playing, paused, and always on: outlines only, 6 dp from the edge, its own large clock with the small one hidden, and the switches for clock, track text, progress, colour and brightness obeyed. Pictures are never shown in always-on mode, and the page hides those rows.
- No cover. A live stream, which has no length. Nothing playing and error messages, drawn as ordinary text over the empty drawing even where the title is normally the picture.
- A title of one letter, of 60 letters, and in Cyrillic, Arabic, Japanese and Vietnamese.
- 192, 225 and 240 dp, and the largest system font size.
- The centre taps through `CenterGestureRegion`. Everything outside it falls through to the touch zones and swipes.

## 4. What must not change

- The look of the 24 existing layouts, and any setting's key, default or meaning.
- What a published community theme shows. Until stage 7 the new keys are in `ArchivedFaces.COMMUNITY_GALLERY_EXCLUDED`, which keeps the constraints asset, the shared fixture, `firestore.rules`, the publisher and the moderator page as they are.
- The tests that sweep every layout. They get the new layouts as a rule, never as an exception without a reason: `WatchPreviewParityTest`, `FaceElementsContractTest`, `AmbientFaceContractTest`, `MotionLoopContractTest`, `WatchTextFloorTest`, `FaceCoverTransitionTest`, `BundledAppearanceDefaultsTest`, `CatalogFontParityTest`, `PlayerEditorModelTest`, `WatchFaceCatalogTest`, `AppearanceOptionCatalogTest`.
- `versionName`, and the locale folders.

## 5. Stages

### Stage 1. The base, and Basalt

Start from a commit that contains the always-on work another session has open on `aod-gestures-like-glass`. To know whether it has arrived, search the tree for `AmbientGeometry`: if it is not there, stop and tell the owner. It changes the files this stage needs (`MainActivity`, `FaceChrome`, `NowPlayingFace`, `WatchPreviewView`, `FaceGeometry`, `MiscPreferences`, `AodEditorModel`, `default_config.json` and their tests) and adds what the new layouts use: `ambientShowClock`, `AmbientGeometry` and its 6 dp margin.

It is the largest stage and has a natural middle. The first half ends with Basalt right on the phone, the second with it on the watch.

First half:

1. The `scene` package: registry, state, colours, slots and prepared pictures, with JVM tests. The tests put every slot inside the glass at 192, 225 and 240 dp, and pin the seed and the random numbers of a song to the values of `tools/new-layouts/base.js`.
2. Families at a real weight and width, and the reader of a font's letters (3.4 and 3.5).
3. The sets of 3.3, the names, the picker entries, the defaults of 3.8 and the tests of section 4.
4. The branches of `drawPlayerSurface` and `drawAodSurface`, animated the way the waves are (`wavePreviewActive`).
5. A debug-only sheet: a mode of `PreviewSweepReceiver`, or a receiver beside it, that writes one PNG with every scene in every state of 3.9. It takes covers pushed with adb, so it can be compared with the drawings on the same pictures.
6. Basalt.

Second half:

1. `SceneFace.kt` on the watch: the loop, the live position, gestures, cover change, always on, description for TalkBack.
2. The host: `composeFaces`, the `when` over `composeFaceKind`, the new fields of `NowPlayingFaceState`, and the small always-on clock hidden for scenes.
3. Measure Basalt against Expressive and Poster on the test watch: same song, three runs of a minute each (section 7).

**Gate.** Basalt costs no more processor time per minute than Expressive, at most 5 % of its frames are late, and leaving the player frees its pictures. If not, go to 20 frames a second first, then simplify the water, and only then start stage 2: every later layout inherits the answer. Add a paragraph on scenes to `CLAUDE.md`.

### Stage 2. Satellite, Lunar, Stars, Kaleido

A ring, a moon, a figure of stars and a kaleidoscope, with ordinary text. Adds Outfit to the watch and the next cover to the state.

### Stage 3. Movement, Cassette, Acoustic, Tuner

Objects. Adds Caveat, Fraunces and Saira to the watch, the time of day as numbers, and text on an arc with `drawTextOnPath`.

### Stage 4. Transit, Wheel, Bento

The ones that show the queue and the controls. Adds the previous title to `updateUpNextPreview` and the icons of the top and bottom touch zones next to the left and right ones the state already has.

### Stage 5. Swell, Side A, Countdown, Ticket

The first half of the picture text. Builds the fitting that stage 6 uses too: one line or several shrunk to a room, two inks cut by a shape, letters filled with the cover, outlines as the union of the glyph paths, and the rows that the Text page hides. Adds Urbanist and Jost to the watch.

### Stage 6. Cutout, Encore, Departures, 8-bit

The second half. Adds the width axis as a way to fit, moving strips, flaps, and Press Start 2P on the watch.

### Stage 7. Finishing

1. **Gallery.** Take the keys out of `COMMUNITY_GALLERY_EXCLUDED` and into the constraints asset (`originalityApplicableFaces`), the shared defaults fixture, `firestore.rules`, the publisher's `schema.mjs` and `docs/admin/`. The publisher needs a minimum app version per layout, because today it looks only at settings and their values. Run the Firestore suite: the longer list spends part of the 1000 expressions of a submission.
2. **Pickers.** Done. The new layouts come first, in the order of `SceneFaces.ALL`, by the owner's decision of 2026-12-27. `ThemeAppearance.ALLOWED_BASE_FACES` is the order of Home, of the Watch themes screen and of the watch's own list, where the layouts used last still come before all others. `AppearanceOptionCatalog` puts them first under Base layout.
3. **Documentation.** The section on layouts in `CLAUDE.md` is written. The counts and lists of layouts in `README.md` and `docs/index.html` describe the released app, so they change with the release of 5.0, and so does the gallery above.
4. **Baseline Profile.** Done in `tools/baseline-profile/make-rules.py`, which lists whole packages by name. The two files that ship get `common/scene` with the next recording, before the release.
5. **All 20 together.** Measured on 2026-12-27 with the debug builds:
   - **Memory of the watch app** (192 dp emulator, which does not count the graphics chip's share), three seconds after opening it with a song: Expressive 106.6 MB, the eleven layouts of stages 4 to 6 from 105.3 (Ticket) to 111.5 (Countdown), Cookie 110.0. After six more songs in a row Expressive has 9.0 MB more, and they have between 7.4 and 9.1, so none of them keeps the pictures of old songs.
   - **Pictures for the phone's grid** (Pixel 3, screen off, 250 pixels wide): 5 to 30 ms each. The first of a layout also makes its fonts and takes 18 to 147 ms, the longest being Cutout, and the longest title takes up to 114 ms there. The grid draws one at a time and none while it scrolls, so nothing was changed. `SceneSheetReceiver` writes these times to the log.
   - Open: processor time of each against Expressive, on the real watch.

**Gate of stages 2 to 7.** Unit tests of the modules touched, the debug sheet compared with the drawings, both apps installed on the owner's phone and watch, the owner's look, the status table and a `CHANGELOG.md` entry.

## 6. Notes on each layout

Read with the drawing. "Live" is a stream without a length.

1. **Basalt.** Two pictures as wide as the screen, the rock dark and lit by the cover. The water is one strip that repeats downwards, not a gradient per streak. The lit side is a straight clip. Paused, the water is ice: straight, still, no ripples. Live: all the rock is lit and the fall is in the middle, since at the right end it would look like the end of a song. Two changes the owner asked for on 2026-12-26: the ends of the columns rise and fall in a wave of each song's own, and the water is torn into streaks that gain speed as they fall. A version with grass and other details was tried and rejected the same day, so add nothing to it.
2. **Satellite.** Prepare the ribbon once at its full length and turn it with the cover, shorter near the start. The next cover waits at 12 o'clock and is absent without a queue. The time is what is left. Live: the cover rests at 12 o'clock, with the ring whole.
3. **Movement.** The two white hands tell the time of day, so they go when the clock is off, and the coloured hand stays. The dial is one picture, and the shadows of the hands are drawn into pictures too. The title has 104 dp, the narrowest room of all. Live: no coloured hand, and the small dials go on counting.
4. **Swell.** The sea is one path filled with the cover. The words are drawn twice, the second time clipped to the water. Paused, the sea is flat. Live: high tide. In always-on mode the waterline opens around the clock and the title.
5. **Cassette.** Two pictures of a full spool, in colour and in grey, each cut to the radius of the moment. The counter is the track time and goes with its switch. Live: two equal spools, and the counter shows the word.
6. **Acoustic.** The rosette is lit with a slice of a second picture. The strings are the only thing that moves, and rest when paused. Each line of text has the room between two strings, so the title is always one line. Live: the rosette whole.
7. **Lunar.** The soft edge of the shadow is made again only when it has moved by a pixel. Live: a full moon.
8. **Departures.** Everything is on flaps: clock, title in two rows, artist, progress, times, next title. A row whose switch is off stays blank. The flaps turn only when the text changes, for under a second.
9. **Cutout.** The search for the best line breaks runs once per title, off the main thread, and takes a function that measures, so it can be tested. Titles without spaces break by grapheme. The title cannot be switched off here, and the row is hidden. Live: every letter lit.
10. **Tuner.** One picture, the blurred cover. The names of this song and the next lie along the lower arc and fade at the sides. Live: the scale has no end and no next station.
11. **Countdown.** From 100 minutes on, the digits are hours over minutes. Live, or without a length: the digits are the time of day and the small clock goes. The track time cannot be switched off here.
12. **Ticket.** One picture with everything but the ink of the barcode. The text is tilted with the paper. Live: the word in place of the length, and all the bars inked.
13. **Transit.** Shuffle on, or no queue: the line ends at this station. The text is to the right of the line, so the alignment setting is not offered. Live: the train waits here.
14. **Side A.** The arcs are lit by one gradient that turns with the song. The marks at 9 and 3 o'clock are the icons of the left and right touch zones and follow what the user assigned. Live: all lit.
15. **Wheel.** The four pieces are the user's own touch zones, with their icons. A zone without an action is an empty piece. The icons come from the host (`SceneMoment.zones`), and Side A uses the same ones. Taps fall through to the zones that already exist, so nothing new is configured.
16. **Stars.** The figure comes from the title and the artist, so a song always has the same one, on both devices. A test keeps the stars inside the glass, apart from each other and off the text. Grid and dust are one picture. Live: the whole figure lit.
17. **Encore.** Each band is a strip prepared once per title, filled and outlined, that slides by moving and not by drawing the text again. A very long title is cut before it makes a strip of more than four screens. The title cannot be switched off here. Live: every band filled.
18. **Bento.** The play tile takes the user's play and pause drawings (`TransportGlyphs`) and is also the progress. With the clock off, the play tile grows into its place. The tile is a play button by itself (`Scene.playArea`), besides the middle of the screen.
19. **8-bit.** The cover is a 54 by 54 picture scaled without smoothing. The arrow blinks only while playing. "PAUSE" and "HP" are part of the drawing and are not translated. Live: the bar full.
20. **Kaleido.** Sixteen slices of one shader, each with its own matrix. The turn stops when paused. Live: all lit.

## 7. How to check

The drawings, and one of them at the size and in the state of a screenshot:

```
cd tools/new-layouts && npm install
node render.mjs states out/states.png 1 5
node render.mjs one out/one.png basalt --track 5 --p .56 --size 466
```

Tests of the three modules: `:common:testDebugUnitTest`, `:mobile:testGithubDebugUnitTest`, `:wear:testGithubDebugUnitTest`.

Cost on the watch, with the player open and a song playing, one minute each run:

```
adb shell dumpsys gfxinfo com.svartifoss.snfell reset
adb shell 'cat /proc/$(pidof com.svartifoss.snfell)/stat'     # fields 14 and 15 are processor time, in ticks
sleep 60
adb shell 'cat /proc/$(pidof com.svartifoss.snfell)/stat'
adb shell dumpsys gfxinfo com.svartifoss.snfell | grep -E 'Total frames|Janky|percentile'
adb shell dumpsys meminfo com.svartifoss.snfell | grep -E 'TOTAL|Native Heap|Graphics'
```

Check that the player is in front before each run, and write the numbers in this file.

Always-on mode is turned off on the owner's watch. Check it on the phone's preview first, then ask for it to be turned on for the look at the end of a stage.

## 7.1 The six that came back (2027-01-02)

Vinyl, Halo, Aurora, Eclipse, Spectrum and Depth were drawn again as scenes under their old keys, so stage 7 opens them together with the others. Their old versions could be submitted to the gallery until then (all but Depth). Before stage 7 publishes the rules, look for an approved theme with one of these base layouts. They are out of `firestore.rules`, the publisher, the moderator page and the shared fixture since; the rules are published with stage 7, not before.

## 8. Risks

| Risk | What is done about it |
| --- | --- |
| The seven that move cost too much battery | Basalt, one of the heaviest, is measured in stage 1 before the others are written |
| A slower watch than the test one | The frame rate follows the movement. Battery saver and removed animations stop everything that does not follow the song |
| The drawing differs from the approved picture | The debug sheet puts both side by side on the same covers. Differences that come from the size floor or from another alphabet are expected |
| Other sessions change the same files | Only stage 1 and stage 7 touch many shared files. The others add files and a registry entry |
| Not all 20 are ready for 5.0 | Any finished stage can ship without the next one |
