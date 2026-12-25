# Opening animation

The owner chose **Traço** on 2026-12-25, the second of four drawings. The phone app uses it on launch and in the side menu.

## Design references

- `traco.mp4` shows the original timing in light mode, dark mode and at quarter speed in light mode. The dark part ends on black because the dark screenshot was missing.
- `scene.js` draws the four options frame by frame. Traço is option 1, counted from 0.
- `mark.js` holds the three outlines of the logo.

## Phone implementation

The opening and the drawer share `mobile/src/main/res/drawable/traco.xml`. The right contour starts first, the middle follows after 80 ms and the note after 160 ms. The original easing hid much of the drawing during the launcher's transition on the Pixel 3. The revised stroke takes 600 ms per contour. All three finish before the fill starts at 760 ms. The logo is solid at 980 ms.

- Android 12 and newer start the vector in `windowSplashScreenAnimatedIcon`. The exit listener in `OpeningAnimation.kt` accounts for the time the system has already spent drawing.
- On older phones, `MainActivity` starts the vector over the app when the window enters. A fallback covers launches without an entry callback. Tapping skips the overlay immediately.
- The menu header replays the vector when the drawer opens. Closing resets the drawing for the next visit. With animations disabled the header keeps the static logo.

## Check on a phone

Remove the app from Recents and open it from its icon. Look for the three strokes before the logo fills and fades into the app. Open the side menu twice. Each time the logo should draw above the app name and stay visible. Returning from the background or rotating the screen should leave the app ready to use without replaying the splash.
