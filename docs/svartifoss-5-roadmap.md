# Svartifoss 5 roadmap

Written on 2026-12-22 from a read-only review of 4.4.4 (`455d6bcb`). This file holds what the review found, what the owner decided and what is done, so that none of it depends on a chat. Update the *Status* column in the same commit as the work.

The goal of 5.0 is optimization and delivery to the person who installs the app: it works in the first minutes, it costs less battery, and it takes less space. Release is planned for 2027.

## Decisions (owner, 2026-12-22)

| Subject | Decision |
| --- | --- |
| Releases | No 4.5, 4.6 or other intermediate version. The next public release is 5.0. |
| Language of the work | App text in English only (`values/`) until the end. The other 44 locales are one pass right before the launch. |
| Online lookups | Off by default, as the privacy policy says. The app has to tell the user where the missing data would appear, with a way to turn it on, so an empty screen never looks broken. |
| Lookups on existing installs | Left as they are, on or off. A change of default applies to new installs only. |
| Double pinch | Works on any watch screen by default. Listening with the screen off is an option the user turns on, and with the arm down too is a second one with a battery warning. New installs have no action on it. The calibrated detector may take 150 to 350 ms to confirm a pinch. |
| First layout | Expressive, because it shows the transport and the mini buttons. |
| Factory actions | Generated for the device (its buttons and installed players), not the author's own mapping. |
| Battery | Do the visibility message, the compact preference sync and the smaller fixes. Measuring first was offered and not chosen. |
| Fonts on the watch | Keep about 12 families; the phone sends any other family in use. The new layouts bring seven more (1.70 MB), known when they were approved. |
| Modernization | Out of scope for 5.0: kapt to KSP, moving `wearutils` to Kotlin, one shared renderer for the existing layouts. The layouts of group I are new and are drawn once from the start. |
| New layouts | 20 for 5.0, approved on 2026-12-26 (group I). This replaces the decision of 2026-12-22 to add none. |
| New options | Frozen until 5.0. There are about 300 settings already. The features in group G are the exception, each with as few new options as it can have. The new layouts add none. |

## Rules while 5.0 is in progress

- New and changed app text goes in the base `values/` files only. Do not touch the locale folders, except for a new entry of a translated `<string-array>`: pickers pair entries with values by index, so every locale copy needs the entry too (English text is fine).
- A changed English string leaves its translations stale, and nothing reports that. The list for the final pass is this diff:

  ```
  git diff 4.4.4 -- 'mobile/src/*/res/values/*.xml' 'wear/src/*/res/values/*.xml' 'common/src/*/res/values/*.xml'
  ```

- When a string is removed from `values/`, remove it from the 44 locale folders in the same commit. `lintVital` treats a leftover translation (`ExtraTranslation`) as fatal too.
- `lintVital` treats `MissingTranslation` as fatal, so a release build is expected to fail until the translation pass. Test with debug builds and leave the check on.
- Commit each change on its own. Push only when the owner says so.

## Work

Order is by what the person installing the app gains, then by risk.

### A. Corrections

| # | Work | Status |
| --- | --- | --- |
| A1 | Online lookups off in the shipped defaults, kept out of the defaults exporter, and pinned by a test | done |
| A2 | Tell the user where an online lookup would help and let them turn it on there (shortcut names and covers, track details) | done, not seen on a device |
| A3 | Language splits off in both Play bundles, so the in-app language picker always finds its strings | done, not seen on a Play install |
| A4 | Guide on the phone and first-run hints on the watch describe the mapping that ships | done, hints not seen on a watch |
| A5 | No text under 10 sp on the watch, and mini buttons with a 48 dp touch target | done, not seen on a watch |
| A6 | Unit tests on GitHub for every push | done, [all four jobs passed on master](https://github.com/gabrielluizone/Svartifoss/actions/runs/51715863873) for `81c9760c` |
| A7 | The user's own YouTube key out of settings backups | done |
| A8 | Automatic text contrast on in the shipped defaults, as 4.4.2 announced | done |

### B. First minutes

| # | Work | Status |
| --- | --- | --- |
| B1 | Expressive as the first layout, and vibration on tap | done |
| B2 | Generated actions: the watch's real buttons, the players installed on the phone, nothing personal | done, first run not seen on a device |
| B3 | A setup check on the phone that ends with music showing on the watch. Not a tutorial (`mobile/.../setup/`) | done, opened from the guide on a Pixel 3. It recognised notification access and reported the watch out of reach. The last step still needs a connected watch |
| B4 | Permissions asked in context, with the reason; the phone opens on a screen that explains itself (Watch) | done, the Pixel 3 opened on Watch. The permission prompts still need a fresh install |

### C. Battery

| # | Work | Status |
| --- | --- | --- |
| C1 | The watch tells the phone when one of its screens is visible; with none, the queue and the extra copies stay home | done, not seen on a watch |
| C2 | Compact preference sync | done, not seen between two devices |
| C3 | Shortcut icon on the watch face stops moving while the music is paused | done, not seen on a watch |
| C4 | Animations respect battery saver and "remove animations" | done, not seen on a watch |
| C5 | The phone reacts to volume settings, not to every system setting | done |
| C6 | Tiles and complications refresh once per change, asked for only when the state they read has landed (`MusicNews`) | done, not seen on a watch |
| C7 | Lyrics and track details are asked for only with their screen on, which also lets the connection close (`TrackLookup`). The lyrics screen still holds the display on: once off, it could not turn itself back on for a later song with lyrics | done, not seen on a watch |
| C8 | On the watch, only the covers around the playing row come with the queue, up to 5 MiB. A row further away reads its own when it is drawn, and 5 MiB of those are kept (`QueueCovers`). At 320 px, 200 rows used to hold 78 MiB. Blurred covers and shortcut backdrops go 15 s after the last screen closes | done, not seen on a watch |
| C9 | Rows that name the same cover share one download (`SharedWork`). The settings snapshot is compressed once for its two transports. The Play watch app no longer writes a log file that nothing could send | done, not seen on a device |
| C10 | The Watch tab's preview follows the player's callbacks instead of reading its session on every tick. It keeps the cover it has when the player sends the same picture again, and blurs it once when the background and the overlays ask for the same radius. After 30 s out of sight, the theme strip keeps only about the pictures on screen | done, not seen on a phone |

### D. Size and opening time

| # | Work | Status |
| --- | --- | --- |
| D1 | About 12 font families on the watch, the rest sent by the phone when a theme uses them | done, not seen between two devices |
| D2 | A Baseline Profile of the app itself | recorded on a TicWatch Pro 5 and a Pixel 3 (2026-12-23); the gain on the phone is not measured yet |

### E. Larger pieces

| # | Work | Status |
| --- | --- | --- |
| E1 | "Check my music apps" screen (`streaming-app-interop.md`, 6.5) | done, not seen on a phone |
| E2 | Double pinch redesign: where it listens, when it listens, and a new calibrated detector (`ticwatch-double-pinch.md`) | done (2026-12-22), tuned on one recorded wrist: repeats, the guard after the screen turns on, the arm-down option, and a second gesture with the arm (twist or hammer) with three sensitivity levels. In a first use on the watch, 16 of 16 recognised twists reached the phone, 0.05 to 2.5 s later. Not measured, to watch during daily use: walking, other wrists, a pinch with the wrist held in the air, and the battery cost |
| E3 | Watch target API 36, with an ambient variant for every screen that stays visible | waiting for a Wear OS 6 watch or emulator: the change in behaviour exists only there, and the test watch runs Wear OS 4 |

### G. New features

Chosen by the owner on 2026-12-22. The theme is a watch that knows what is playing and what its wearer is doing. Not in 5.0 unless time is left: marking a moment, a weekly summary, and choosing the audio output on the watch.

| # | Work | Status |
| --- | --- | --- |
| G1 | Controls by kind of content (music, podcast or audiobook, video), detected and corrected per app (`music/ContentKind.kt`) | done, seen on a Pixel 3 and a TicWatch Pro 5 with an AntennaPod episode: the buttons turned into 10 seconds back and 30 ahead, and each press moved by that much (2026-12-23). Since 2026-12-25 the buttons the player itself draws come before the guess (`music/PlayerButtons.kt`), and a switch in the window of a button leaves it to the player or not (`config/buttons/PlayerControls.kt`, on by default). Neither tried with a real player |
| G2 | Continue where you left off in long content, with the speed remembered per app (`music/LongContentMemory.kt`) | done; the place kept, the row on the watch and its removal after two failures were seen with a silent track in Retro Music (2026-12-23). An AntennaPod 3.13.0 episode closed at 3:37 went on from 3:34 within two seconds, with nothing opening on the phone. The request was sent with the debug receiver, not from the row on the watch. Retro Music 3.5.0 never answers a request for its library |
| G3 | Switch between the players open on the phone (`music/PlayerChoice.kt`) | done, seen on a Pixel 3 and a TicWatch Pro 5 (2026-12-23) |
| G4 | Associate the watch as a companion device, so commands reach a locked phone (`streaming-app-interop.md`, 6.1) | built (2027-01-02), optional, Android 12 and newer; not tried on a device |
| G5 | Pause when the watch comes off the wrist, and stop listening for gestures while it is off (`Wrist.kt` on the watch) | done; the gestures were seen to stop on a TicWatch Pro 5 with a simulated sensor (2026-12-23), the pause on a real wrist was not |
| G6 | The sleep timer lowers the volume before it pauses, then an option to pause on falling asleep | both halves done (`music/SleepFade.kt`, `watch/input/FallingAsleep.kt`, off by default); neither the whole fade nor a night of sleep tried on a device |
| G7 | Hold a button to move through the track (`HoldSeek.kt` on the watch) | done, seen on a TicWatch Pro 5 and a Pixel 3 (2026-12-23) |
| G8 | Change the phone's audio output from the watch, Android 15 and newer | built and tested on an Android 15 emulator (2026-12-24) with a stand-in player; not tried on a phone or a watch |
| G9 | One set of controls for playing and stopped (`SharedControls.kt`), and picking a player starts it | written and unit tested (2026-12-24), not seen on a device |

### H. The owner's corrections (2026-12-24 and 25)

First checked on an Android 15 emulator. Phone checks began with GitHub debug `81c9760c` on a Pixel 3 running Android 10 on 2026-12-25.

| # | Work | Status |
| --- | --- | --- |
| H1 | Previous and next buttons only in Settings → Behavior, as before | done |
| H2 | One set of controls for both states is a chain at the end of the Touch zones line, not a fixed row | done, saw the chain on the phone. Switching between sets is still untested |
| H3 | The player says what the sides and the centre do, on by default, with a switch where the action is assigned (`music/PlayerButtons.kt`, `config/buttons/PlayerControls.kt`) | done, opened Right touch and its action picker on the phone. The switch was on and the picker marked Next track. Still needs a real player |
| H4 | Desaturated color works in the light theme and on pale covers (`view/CoverAccent.kt`) | done |
| H5 | Colors from the wallpaper on Android 12 and newer (`PhoneTheme.dress`) | done |
| H6 | Screens drawn behind the system bars, with the touch of a tab reaching the end of the screen (`view/SystemBars.kt`) | done, checked the bars on the phone with gesture navigation |
| H7 | More room in the theme editor and the full shadow under the preview | done, checked the preview and bottom tabs on the phone. The owner confirmed that the extra description is gone and the mini player hides during editing and returns on Back |
| H8 | Update your watch appearance shows what changes and why, and appears only when something does (`view/watchface/look/`) | done, Player → Reset this layout showed both previews and listed the colour changes on the phone. Cancel kept the layout. The automatic prompt still needs an old setup |
| H9 | Traço when the phone app opens | checked on the Pixel 3 with Android 10 and True Black. Three strokes trace the fixed-size logo in the chosen accent while the app loads. They close and fill once when the page is ready. The drawer logo stays static. See `tools/opening-animation/` |

### I. New layouts

`new-layouts-plan.md` has the stages, the notes on each layout and the current status. `tools/new-layouts/` has the drawings.

| # | Work | Status |
| --- | --- | --- |
| I1 | The shared drawing base, and Basalt | done and seen on the Wear OS emulator. Pending: the real watch |
| I2 | The other 19, in five stages | stages 2 and 3 are in the app: Satellite, Lunar, Stars, Kaleido, Movement, Cassette, Acoustic and Tuner. Pending: the real watch, and the other 11 |
| I3 | Community gallery, order in the pickers, documentation, battery and memory of all 20 | open |

### F. Before the launch

| # | Work | Status |
| --- | --- | --- |
| F1 | Translation pass over the 44 locales, then a look at every phone screen in each language with `CutTextReceiver`, which lists the texts that do not fit | last |
| F2 | Wear review checklist (below) on a 192 dp and a 227 dp round screen | last |
| F3 | Privacy policy, Data safety form and store texts match the shipped behaviour. The policy describes the published app, so the in-app offers of A2 go into it with 5.0 and not before. The same goes for the places kept by G2: up to 10 long items with their title, app and place, on the phone for up to 30 days, sent to the watch and nowhere else. The permission table also needs the audio output access of G8 (`MEDIA_ROUTING_CONTROL`, given through the watch profile) Nearby devices (`BLUETOOTH_CONNECT`, to find the paired watch; `BLUETOOTH` up to Android 11, for what kind of device an output is) and the link of G4 (`REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND`): the names of the outputs go to the watch only | last |

## What the review found

Each entry says how it was established. "Read" means the code or resource was read; "bundle" means the built 4.4.4 APK or AAB was inspected; "estimate" is arithmetic, not a measurement.

### Shipped defaults

A fresh install imports `mobile/src/main/res/raw/default_config.json` (`GlobalActionConfig.seedBundledDefaultConfig` calls `ConfigBackup.import`), which writes every preference in the file. The file was the author's own setup, from the time the app was a personal sideload.

- **Two online lookups are on, and the policy says they are off** (read). `metadata_lookup_enabled` and `streaming_shortcut_artwork` have been `true` in that file since `2098ce9a` (4.0). The code default is `false`, and so are the published policy, `play-console-data-safety.md` and the README. Reach is limited: MusicBrainz is asked only while the Metadata face is on the watch, and the shortcut lookup needs a saved link. The shortcut switch also lets the watch's shortcut screen list a YouTube playlist's songs without asking.
- **The first watch screen has no visible control** (read). The face is Studio with player controls, internal progress, edge progress, mini buttons and the Up Next pill all off, so only the cover, the texts and the clock are drawn. Its artist line is 8 sp. Vibration on tap is off too, although the code's default is on. Fixed, see B1.
- **The mapping is personal** (read). The menu lists YouTube Music, Spotify, Retro Music and YouTube whether or not they are installed. No physical button is assigned, although `DefaultConfigGenerator` can read the watch's real buttons and the installed players. The generator only runs when the import fails. Fixed, see *The controls a new install gets* below.
- **A lost controls file brought the whole file back** (read). The import ran whenever any one of the three controls and menu files was missing. A file Android can no longer decode is set aside, which an Android upgrade can do to all three at once, so an update of the phone could put every setting back to the factory ones. Fixed with B2.
- **The exporter that writes the file would have shipped developer mode** (read), because the switches it hides behind are ordinary settings, and also the app the author opens each streaming service with. It is now a list of what may ship instead of what may not.
- **The guide and the hints describe the generator's old mapping** (read). The guide says left plays or pauses and top and bottom change the volume; the file has previous, queue and lyrics there. The hints say swipe up opens the actions menu; it opens the progress screen. The guide also mentions four quick panel slots; there are three. Fixed with A4: the hints now read the assigned controls, so only the guide can still drift.
- **The automatic contrast of 4.4.2 is off for new installs** (read). The file sets `wear_title_adaptive_contrast` to false on 23 of its 25 scopes, the artist's on 22 and the clock's on 16. The release said the three are on by default, but only an install that updated without those values stored got them, and "Reset this layout" reads the same file.
- `auto_start_mode` is `SHOW_ICON` (code default off) and `wear_quick_panel_source` is `session` (code default manual), so the notification listener stays bound and playback on the phone always starts the watch service. That is what a customer expects from a watch remote, which is why C1 makes it cheap instead of turning it off.
- The file is 462 KB with 4,057 preference entries, 45 of them not scoped to a face.

### The controls a new install gets

`DefaultControls` holds the mapping, the same with music playing or stopped except where it names the state. The guide on the phone and the hints on the watch have to say the same thing (A4).

| Control | Does |
| --- | --- |
| Left edge | Previous track, double tap goes back 10 seconds |
| Right edge | Next track, double tap goes forward 10 seconds |
| Top and bottom edge | Queue, lyrics |
| Swipe up, down, left | Actions menu, volume, progress |
| Center | Play or pause |
| Double pinch | Nothing. The user assigns it, and until then the watch does not listen (decided on 2026-12-22) |
| Mini buttons | Queue, lyrics, quick panel. With nothing playing, up to three music apps of the phone |
| Side buttons | One: play or pause. Two or more: the first skips, the last plays or pauses |
| Crown or bezel | Volume, from the setting "Rotary crown / bezel" |
| Actions menu | Up to four music apps of the phone, Streaming shortcuts, Search, Liked songs with YouTube Music |

The side buttons are filled in the first time a watch reports what it has. Samsung's Back key is left alone.

The stepped bezel of the Galaxy Watch Classic models was found doing nothing unless both directions were assigned under Controls, because the app returned before reaching the setting. It follows the setting now.

### Settings backups

- **The backup carried the YouTube key the user may paste** (read). The export walks every stored preference, while the setting's text and the privacy policy both say the key never goes into a backup. Fixed, see A7.

### First run on the phone

`MainActivity` asks for the notification permission in `onCreate` with no explanation, opens the notification access dialog in the first `onResume`, can show an "install the watch app" dialog a few seconds later, and lands on the Controls tab, which is a button mapping editor. Nothing checks the whole chain (access granted, watch app present, music seen on the watch). Sideloaded installs on Android 13 and later also meet "Restricted setting" when granting notification access, and the app never mentions it. On the watch, the notification permission request appears at the same moment as the four pages of hints (fixed with A4: it comes after them, with the reason).

### Language on Play installs

Both 4.4.4 bundles have an empty `SplitsConfig` (bundle), which means Play delivers only the device's languages. The app has its own picker with 45 languages, and the watch applies the choice with `createConfigurationContext` (`WatchLanguage.kt`). A language that is not one of the device's languages has no strings installed, so it falls back to English. Not seen on a device. Turning the split off costs at most 4.24 MB compressed on the phone and 0.58 MB on the watch. Fixed, see A3.

### Battery

What earlier investigations measured still holds: CPU during playback was 0.4% on the phone and 0.2% on the watch over 4 minutes, and pictures were 89% of what the app sent (`watch-sync-battery-investigation.md`). Battery itself was never measured on either device.

- **Nothing checks whether anyone is looking** (read). On every track change the phone sends the queue with its thumbnails (urgent), up to four neighbouring covers, the backdrop when a face uses one, and the state with its cover. `MESSAGE_WATCH_OPENED` and `MESSAGE_WATCH_CLOSED` only feed the notification lifetime. The watch knows when a screen is visible (`PositionViewers`) and since 4.4.4 it does not even decode those pictures with the screen off. Done with C1: the watch reports its screens (`WatchVisibility`), and with none open the phone sends no queue, one put of the state instead of two, and nothing for a change only a screen draws (like, shuffle, repeat, the panel's buttons). The neighbouring covers still go, because one of them is the next track's own cover and would travel a moment later anyway. A rough guess is half of the traffic around a track change, which is a small share of the watch's battery; nobody measured it.
- **Preference sync is about 80 KB per phone process start and per edit** (estimate over the shipped defaults: 26 to 29 KB as a message, 52 to 57 KB as a DataItem). Compressed it is about 5.5 KB per transport, and about 2.5 KB with the active scope only. Done with C2 by compressing both transports, once every watch that introduced itself reads it (`WatchInfo.compactPreferences`). The snapshot of a new install measured 28.5 KB as a message and 5.4 KB compressed. The inactive scopes stay in it: they are what makes a layout picked on the wrist look right at once.
- **The shortcut icon on the watch face keeps its equalizer moving while paused** (read): `WatchMusicService` always set the animated icon, and the pause hold is 30 minutes by default. Fixed with C3.
- **No check of battery saver or of the system's animation scale** existed in the app's own frame loops (read), and Android no longer switches animations off in battery saver by itself. Fixed with C4: every loop asks `WatchMotion` first, and `MotionLoopContractTest` names the files that have one. Reading them turned up two that ran for nothing: Chat asked for every frame while paused, and the bars beside the playing song in the queue moved while paused.
- The volume observer is registered on all of `Settings.System`, so any system setting change cost binder calls on the main thread. Android has nothing narrower for the media volume, so with C5 the key is checked first (`VolumeSettings`).
- `FileLogger` writes every level in release on both devices and flushes on the main looper.
- The phone's `Application.onCreate` does everything on the main thread at every process start, including two full scans of the preferences.
- `GlanceableSurfaces` asks for Tile and complication updates without knowing whether they are in use.

### Size

| Artifact (4.4.4, GitHub) | Total | Fonts |
| --- | --- | --- |
| Watch APK | 47.65 MB | 42.81 MB (90%) |
| Phone APK | 59.21 MB | 42.81 MB (72%) |

125 font files, stored uncompressed on purpose (see `memory-investigation.md`). The ten largest are 19.4 MB. In the Play bundles they are 20.72 MB compressed of 28.70 MB (watch) and 36.28 MB (phone). Only one imported font can travel to the watch today (`UserFontContract`, 2 MB cap), and D1 followed that path. The watch now carries 19 families in 22 files, 11.77 MB: the ones the shipped layouts use and a few common choices (`CatalogFontContract.ON_WATCH`). It asks the phone for any other family its settings name and draws Google Sans until the file arrives. That takes 31 MB off the installed watch app. The artifact sizes above were not measured again.

Only library rules are in the shipped baseline profile (9.8 KB on the watch, 3.5 KB on the phone).

### Wear review risks

Play rejected 4.2 (WO-V15, WO-V16) and 4.4.2 (WO-V8). Still open against the [Wear app quality guidelines](https://developer.android.com/docs/quality-guidelines/wear-app-quality):

- **WO-V14, font sizes:** the minimum is 10 sp for secondary text and 12 sp for essential text. `CuratedPlayerFaces.kt` drew the artist at 8 sp on Studio, Poster, Aurora, Vinyl, Halo and Eclipse and at 9 sp on Spectrum; `MetadataFace.kt` had 9 sp rows; the pinch calibration screen went down to 7 sp; the automatic text modes shrank a title to 62% of its size whatever that was. Glance's track time, which fits itself between play and the mini buttons, went down to 4.9 sp on a 192 dp watch with three shortcuts. Fixed with A5: the floors are in `WatchTextSize` and `WatchTextFloorTest` keeps new text above them. Two cases stay under on purpose: a size the user picks below 100%, and Glance's time on a 192 dp watch when it has hours and the buttons are on the side (9 sp).
- **WO-V2, touch targets:** 48 × 48 dp. The mini buttons are 46 × 38 dp (`wear/src/main/res/values/dimens.xml`), and smaller on a small watch. Fixed with A5: they are drawn the same and answer to a touch within 48 dp (`MiniButtonTouchArea`), wherever the face has no control of its own.
- **WO-V16, text at the edge:** on a 192 dp watch the Metadata table can reach below .9 of the screen, where the round edge cuts the last row, and the total time of its first row does not fit. The row budget counted 13 dp for a row that takes 14.65. Fixed on 2026-12-25: the rows are measured, and one that would end below .86 of the screen is left out (`MetadataColumn`). Not seen on a watch.
- Only the player and the lyrics screens handle ambient mode. The queue, menu, volume, progress, shortcut, face picker and pinch calibration screens do not.

### Code health

About 159,000 lines of Kotlin. The largest files are `WatchPreviewView.kt` (15,745 lines), the watch's `MainActivity.kt` (9,859), `WatchFacePrefsFragment.kt` (5,976) and `MusicService.kt` (5,025). `wearutils` has 62 Java files, 18 of them unused. No workflow ran the Gradle tests. A6 added one, and running the same tasks in a clean clone showed that a clone without `youtube-api-key.properties` would not build, which is fixed too.

### Audio output from the watch

Android lets an app move another app's sound since API 35, with `MediaRouter2.getInstance(context, package, executor, onInvalidated)` and `transferTo(route)`. The call needs `MEDIA_ROUTING_CONTROL`, which is "only for use by role COMPANION_DEVICE_WATCH" ([permission](https://developer.android.com/reference/android/Manifest.permission#MEDIA_ROUTING_CONTROL)). Two steps give it to an app:

1. `CompanionDeviceManager.associate` with `DEVICE_PROFILE_WATCH` ([profile](https://developer.android.com/reference/android/companion/AssociationRequest#DEVICE_PROFILE_WATCH)). The person picks their watch in a system dialog. The dialog describes everything a watch profile may be given (calendar, phone, SMS, contacts), although the role only grants what the app declares in its manifest, and this app declares none of those.
2. The *Change media output* special access, which belongs to that role from API 35 ([roles.xml](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/res/xml/roles.xml)).

Built that way (`PhoneAudioOutputs.kt`, `WatchAudioAccess.kt`): the list travels to the watch and a pick travels back. Older phones, and phones without the access, keep opening the switcher on the phone.

What the emulator showed on 2026-12-24, with the app itself and a stand-in player that offers one network speaker: linking the watch turns the access on at once, with nothing to switch on by hand. With the phone asleep, the list had the phone and the speaker, the sound moved to the speaker and back, and a pick that no longer exists was reported as failed. Three things the platform does that are easy to miss:

- A network speaker is only found with a screen-off scan (`ScanRequest.setScreenOffScan(true)`).
- The window that links the watch never shows one that is already paired, unless the request names its address. So the app reads the paired devices first, which needs the Nearby devices permission.
- After the link is removed, the access stays until the app leaves the screen.

Not known yet: the window with a watch that is really paired (the emulator has none, so only the window itself was seen), the list on a watch, whether every player offers its routes to a proxy router, Bluetooth outputs, and how Play reviews an app that asks for the watch profile.

## Where the work stopped on 2026-12-25

- **Next** — Check the system splash on a phone running Android 12 or newer. In system dark mode Android starts on black before it can read the app settings. Check the handoff from the system icon to the filled note with a custom accent.
- **Pixel 3 launch.** Android 10 keeps the launcher visible until the app can read True Black. In the latest GitHub debug cold start, the first frame appeared at 1.90 s with a black background. The Watch tab appeared around 3.9 s after launch. Laying out the page while the strokes move reduced the longest gap between recorded frames during tracing from 544 ms to 99 ms across two cold starts. The main thread still spends about a second building the page. Measure a release build separately.
- **Dark theme.** On the Pixel 3, switching from Clearly White to Just Black with True Black on showed Settings within a few seconds. The Android 15 emulator stayed black for nine seconds when its system theme changed under memory pressure. That case remains open.
- **Still to check in H.** Try the automatic appearance update prompt, the fade behind the three navigation buttons over a list, and wallpaper colours in dark mode with and without True Black.
- **Other device checks left.** Dismiss a notice by dragging it, start a player with Switch player, try one set of controls, finish setup with a connected watch, and check the sleep timer's fade, pausing on falling asleep, the first-run tips and audio output.
- **Trade-offs of the 4.4.4 watch fixes to look at again:** Chat and the always-on screen ignore the system's font size, and below 225 dp the Tiles lost their heading and the media Tile its caption.
- **App text** is written in English only until F1.
- **Building in a fresh clone** needs `mobile/google-services.json`, which is not in the repository. With `.github/ci/google-services.placeholder.json` in its place the unit tests run, but the APK must not be used.

## Looked at and left out

- **Another language or framework.** The app is Kotlin and Compose for Wear OS exists only in Kotlin. Flutter and React Native add an engine and still need native code for Tiles, media sessions and the Data Layer. C++ or Rust would speed up the processor, which is not where the cost is.
- **Modernization** (owner's decision): kapt to KSP, `wearutils` in Kotlin, a shared renderer for the existing layouts. Note for later: kapt does not work with the Kotlin support built into AGP 9, and AGP 10 removes the way to opt out of it.
- **Wear Widgets** (Wear OS 7). Tiles stay supported; there is no reason to move for 5.0.
- **Measuring battery on the devices first.** Offered as the first battery step and not chosen. Without it, the gain of C1 and C2 can be stated in bytes and wake-ups, not in battery percentage.

## Dates and platform rules for 2027

- **2027-02-15:** memory, bitmap and code metrics may start to affect visibility on Play ([Android vitals](https://developer.android.com/topic/performance/vitals)). The code rule starts at 10 MB of DEX; the phone app has about 8.5 MB.
- **Target API on Play:** since 2026-08-31, API 36 for phones and API 35 for Wear OS ([policy](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)). API 37 in August 2027 comes from secondary reporting only. No 2027 date was found for Wear OS.
- **Watch target 36:** on Wear OS 6 and later, an app that targets 36 stays visible in always-on mode on every screen ([always-on apps](https://developer.android.com/training/wearables/always-on)). The guide also asks apps not to shift their own pixels, which the player does today.
- **Android 17 background audio:** `AudioManager` volume calls from the background can be ignored silently ([change](https://developer.android.com/about/versions/17/changes/bg-audio)). The app changes volume through `MediaController`, so it is probably unaffected; test with `adb shell cmd audio set-enable-hardening enable` before raising the phone's target.

## Not verified

- Battery use on either device, opening time and always-on behaviour. The always-on display of the test watch is off.
- The language fallback on a real Play install.
- The preference sync sizes on the link (they are arithmetic over the shipped defaults).
