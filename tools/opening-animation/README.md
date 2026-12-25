# Opening animation

The owner chose **Traço** on 2026-12-25, the second of four drawings. It is not in the app yet.

- `traco.mp4`: the video the owner saw, on the light theme, on the dark one, and on the light one four times slower. The dark part ends in a black screen because the picture of the app on the dark theme was missing.
- `scene.js`: the drawing, frame by frame, for all four. Traço is option 1, counted from 0.
- `mark.js`: the outline of the mark that it draws.

How to build it:

- **Android 12 and newer:** an `AnimatedVectorDrawable` in `windowSplashScreenAnimatedIcon`, one second at most, and an exit listener for the last part.
- **Older phones:** the system's splash screen cannot move, so `MainActivity` needs an overlay of its own. The owner's phone has Android 10 and shows only this one.
- Nothing should move when the animations of the phone are off, and the app must not open later because of it.
