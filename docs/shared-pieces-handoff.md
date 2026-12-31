# Handoff: shared player pieces

Written on 2026-12-28 to start a new session that implements [shared-layout-pieces.md](shared-layout-pieces.md). The owner approved doing that plan. Read the plan, then this file, then the parts of `CLAUDE.md` each change touches (above all "Scenes are layouts drawn once for both apps", "Each layout's panels are a skin", and the community theme invariants). [watch-layout-options.md](watch-layout-options.md) lists which options each of the 45 layouts offers today.

## What the owner asked for

"Every theme must be modules, puzzle pieces that fit together. Nothing may be restricted, everything must fit into other layouts and themes, like a Lego piece." A look, a mask, a meter or a material that one layout draws has to be selectable in any other layout or custom theme, and every option offered has to reach the layout on screen, on the watch and in the phone preview. An untouched theme must look exactly as it does today.

## Where things stand

`master` is at `d9ab8f2e`, pushed to GitHub. Both apps were installed on the Pixel 3 and the TicWatch Pro 5 with that work. 3,131 JVM tests and 61 publisher tests passed, as reported by the session that made the last two commits.

Already shared: the "8-bit" artwork filter (`CoverPixels`), picture treatments in one place (`CoverTreatment`, including blur and repaint of a paused song), cover outlines (`CoverShape`, `CoverShapePaths`), panel, queue and seek skins (`common/.../panel/`), glass (`common/.../glass/`), the background stack (`BackgroundLayerStack`) and `SceneClock`. Bento's tiles are now a translucent veil, so a chosen background shows behind them.

Not yet seen by the owner on a device, so ask before building on top of them: the line that says how to cancel an edge seek, the ring no longer flashing on cancel, the Acoustic rosette lighting diamond, upper triangle, lower triangle, the translucent Bento tiles and a filter change reaching the watch during a song.

## Order of work

Each stage ends with working commits, an install on both devices and a short list of what the owner should try. Do not start the next stage with a broken tree.

1. **Masks.** Take Cookie's lobed path and Lunar's phase mask out of their scenes into `common`, and offer them wherever a cover shape is chosen. Verify a card layout and a layout with no card of its own.
   Done on 2026-12-28: `Lobes.kt`, `MoonPhase.kt` and the Cookie and Moon phase values in the five cover-shape lists, checked in the phone preview on Carousel, Note, Chat, Metadata and the queue of Classic. Open: how a mask reaches the layouts with no cover-shape list. The owner was shown three options: (1) only the cover windows that already exist, such as Bento and Ticket, (2) also cut the background like Cookie, (3) also add a cover card with a size and a position. 2 and 3 include 1.
   The owner chose 2, done on 2026-12-28: `wear_cover_shape` and `CoverCut` cut a layout's cover window where it has one, and the picture behind the text where it does not. Checked in the phone preview; not yet tried on a device.
2. **Meters.** A meter that takes bounds, colors and an optional fraction, used by the player and by `SeekSkinMeter`. Start with the line, Ticket's barcode and the Acoustic rosette. The owner asked for this by name: keep the current Acoustic seek screen as an option and add a **new** seek layout drawn like the theme, with its diamonds and triangles, in the same lighting order (see `Rosette.stepsAt`).
   In 5.0, `Rosette` and `Barcode` are shared between the player scenes and the new `acoustic_rosette` and `ticket_barcode` seek layouts. The existing seek styles remain available.
3. **Tile material.** Solid gray, translucent (current default), glass and blurred background, for Bento and then the other tiles and panels. Never call glass "Liquid Glass" in the app. **Show one image with numbered options and wait for the owner's choice before building it.**
4. **Surfaces, text, movement and data**, as the plan describes them.

A new picker or screen design also gets the numbered image first.

## Rules

- Reply to the owner in Portuguese. Code, documents and commits are in English.
- Small commits, one logical change each, staging only your own files. No co-author or tool footer. The repository is public: ask before `git push`.
- New app text goes only in `values/` (English) until 5.0. An item added to an array that locales copy (for example `appearance_options.xml`) has to be added to every locale at the same index, or `TranslatedArrayAlignmentTest` fails.
- A short `CHANGELOG.md` entry with each user-visible change.
- A new scoped key or value is part of the community theme contract: `community-theme-constraints.json`, `schema.mjs` (with `VALUE_MINIMUM_APP_VERSIONS` "5.0"), `docs/admin/theme-profile-schema.mjs`, the shared defaults fixture and the publisher tests.
- Never print or commit `keystore.properties`, `release.keystore`, `mobile/google-services.json`, `youtube-api-key.properties` or `play-publisher.json`. `rea-apps/` and `Svartifoss-5/` are never committed.
- Save session budget: targeted searches, few and downscaled screenshots, no long emulator passes. Build once, install, ask the owner to try.

## Build, test and devices

```sh
export JAVA_HOME=~/jdks/jdk-21.0.11+10
./gradlew :common:testDebugUnitTest :wear:testGithubDebugUnitTest :mobile:testGithubDebugUnitTest
./gradlew :mobile:assembleGithubDebug :wear:assembleGithubDebug
npm test --prefix .github/community-theme-publisher
```

`./gradlew test` as a whole runs out of memory. The three test tasks and two builds take about seven minutes, so run the module you changed first. Install with `adb install -r` on the devices `adb devices -l` lists; installing the newest builds there needs no question. Check the foreground app before any `adb shell input`, and do not capture the phone screen blindly, since it may show private content. The owner's watch screenshots arrive on the phone under `/sdcard/Pictures/Watch_Screenshot_*`.
