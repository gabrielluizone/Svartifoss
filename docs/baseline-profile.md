# Baseline Profile

Android runs a freshly installed app from its bytecode and translates it while it runs, which is slowest on the first start after an install or an update. A Baseline Profile is a list of the code that the app needs first. Android translates that code ahead of time: Google Play does it during the installation, and for an APK from GitHub the app hands the list over on its first start and Android uses it the next time the device is idle and charging.

Both apps ship one: `wear/src/main/baseline-prof.txt` and `mobile/src/main/baseline-prof.txt`. The build adds the rules that the libraries bring, renames everything the way R8 renamed the code, and packs the result as `assets/dexopt/baseline.prof`. Debug builds carry no profile.

## Recording

Android itself keeps track of what an app runs. `tools/baseline-profile/` opens the screens of the debug build, asks for that record and turns it into rules. It needs no root and no test module, the settings on the device stay, and no action is run.

```
tools/baseline-profile/record-watch.sh <adb serial> watch.txt
tools/baseline-profile/make-rules.py watch watch.txt > wear/src/main/baseline-prof.txt

tools/baseline-profile/record-phone.sh <adb serial> phone.txt
tools/baseline-profile/make-rules.py phone phone.txt > mobile/src/main/baseline-prof.txt
```

- Use the debug build, because its names are the ones in the source. The release's names change with every build.
- The watch needs Android 13 or newer and takes about 45 seconds. `OpenScreenReceiver`, in debug builds only, opens the screens that `adb` cannot start by itself.
- The phone takes about a minute. On the Pixel 3 (Android 10) the first start after an install is not recorded: the file that Android writes to is missing until the app creates it, some seconds later. The script starts the app twice for that reason.
- A recording shows only the layout that is chosen at that moment, while new installs open on Expressive. `make-rules.py` therefore adds the whole package of layouts on the watch, the whole preview on the phone, and on both the glass buttons and the drawings that the two apps share (`common/scene`). The two files that ship were recorded before the glass and those drawings, so they come in with the next recording. If one of them moves or gets another name, change it there too.
- **Do not record with method tracing** (`am start --start-profiler`). It was tried on the Pixel 3: a start took over 20 seconds and Android showed "Svartifoss isn't responding".

Record again before a big release, or after a change that replaces the first screens. Rules for code that is gone do no harm, they only stop helping.

## Measuring

```
tools/baseline-profile/measure-start.sh <adb serial> <release apk> profile
tools/baseline-profile/measure-start.sh <adb serial> <release apk> none
```

It installs the APK over the app, translates it with the packed profile or not at all, and prints the time of ten cold starts and their median. Compare only runs from the same device on the same day, and take turns between the versions, since a warm device gets slower.
