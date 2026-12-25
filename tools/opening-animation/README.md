# Opening animation

The owner chose **Traço** on 2026-12-25, the second of four drawings. The phone app uses it on launch. The menu keeps its static icon.

## Design references

- `traco.mp4` shows the original timing in light mode, dark mode and at quarter speed in light mode. The dark part ends on black because the dark screenshot was missing.
- `scene.js` draws the four options frame by frame. Traço is option 1, counted from 0.
- `mark.js` holds the three outlines of the logo.

## Phone implementation

The animation in `mobile/src/main/res/drawable/traco.xml` draws over a faint outline in `traco_mark.xml`. Both layers share the same three paths in `values/traco.xml`. The right contour starts first, the middle follows after 80 ms and the note after 160 ms. Each stroke takes 600 ms. All three finish before the fill starts at 760 ms. The logo is solid at 980 ms.

- Android 12 and newer start the vector in `windowSplashScreenAnimatedIcon`. The exit listener in `OpeningAnimation.kt` accounts for the time the system has already spent drawing.
- On older phones, Android draws `traco_start.xml` in the starting window while the process starts. It has a faint outline in a neutral colour because app preferences are unavailable at this point.
- Once the app has a window, `OpeningAnimation` tints the vector with `LyraAccent.resolve`. It starts drawing on a fresh frame before `MainActivity` inflates the main layout and opens the Watch tab underneath. The vector's completion callback starts the fade. Once the content is ready a touch skips the rest of the splash.
- With phone animations off, the Watch tab opens directly.

## Check on a phone

Start with the process stopped. Opening the app while the process is already running can hide startup problems. Look for the outline as soon as the launcher gives way, the three bright strokes in the selected accent, and the note filling before it fades. Returning from the background or rotating the screen should leave the app ready to use without replaying the splash.
