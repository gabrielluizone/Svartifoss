# Screenshots without a device

Two kinds of pictures, both taken by `.github/workflows/screenshots.yml`:

- **Emulator** (the real apps): an Android 14 phone (Pixel 6) and a small round Wear OS 4 watch
  (192dp). Instrumented tests in `mobile/src/screenshotAndroidTest/` and
  `wear/src/screenshotAndroidTest/` open each screen and save a picture on the device.
- **JVM** (Robolectric + Roborazzi): every watch face drawn from a sample song, and the phone
  screens that need no Dagger graph, in `*/src/screenshotTest/`.

Both are switched on with `-Pscreenshots` (`gradle/screenshots.gradle`); without it nothing changes.

## Taking them

- Every push to `master` takes them.
- On a task branch named `claude/...`, put `[screenshots]` in the newest commit message.

Each job then puts its pictures in the `screenshots` branch, in a folder named after the branch
(`master/emulator-phone/`, `claude/foo/emulator-watch/`, `.../jvm/`), as soon as that job ends:

```
git fetch --depth 1 origin screenshots && git checkout FETCH_HEAD -- <branch>/emulator-phone
```

A new screen goes in the matching test's list (`MobileDeviceScreenshotTest`,
`WatchDeviceScreenshotTest`). The watch emulator has no phone, so it shows the no-phone states.

`AodDeviceScreenshotTest` takes the always-on screen of the real player. Its second test lets the
system dim the watch, taps play and writes down what happened (`aod_touch.txt`). An emulator turns its
touch panel off while it is dimmed, so the tap is handed to the player itself: this shows what the
player does with it, and only a real watch shows that the system hands it over. For Wear OS 6, give the
workflow's matrix one more entry for a run: `api: 36`, `target: android-wear-signed`, the rest as for
`watch`.

## Every setting on every layout

`-Ppieces` compiles `mobile/src/piecesTest/`, `wear/src/piecesAndroidTest/` and
`common/src/testShared/`, and runs only the tests named `*LayoutPiecesTest`:

```
./gradlew :mobile:testGithubDebugUnitTest -Ppieces
```

The test puts every layout in the phone's preview, changes each setting of `LayoutPieces.kt` to very
different values and compares the pictures. A setting that is offered and changes nothing, one that
works and is not offered, or one that is missing fails it, with the layout and the setting named.
It runs with the other tests on every push. What it drew is in `mobile/build/screenshots/mobile/`:
`pieces_phone_<layout>.png` has a pair of pictures for each setting, `pieces_phone_*.tsv` how many points
changed, and `base_phone_<layout>.png` the layout as it comes, to compare before and after a change.

A limit that a layout has for a reason goes in `LayoutLimits.kt`, with the reason. A new setting
needs one line in `LayoutPieces.kt`. A new layout needs nothing.

The `Layout pieces on the watch` workflow asks the same of the real player, on ten emulators at a time. Start it by
hand after a change to what the watch draws. Its last job says where the watch and the preview
disagree.

## The personal test copy

`./gradlew :mobile:assembleGithubCloneTest -PtestClone` (`gradle/test-clone.gradle`) builds a copy
of the phone app named "Svartifoss Teste" under `com.svartifoss.snfell.test`, which installs beside
the real app. The `Test copy` workflow (started by hand) builds it, installs and opens it on an
Android 10 emulator, and leaves it on the `screenshots` branch only encrypted for one key.
