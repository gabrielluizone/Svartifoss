# Opening animation

The owner chose **Traço** on 2026-12-25, the second of four drawings. The phone app uses it on launch. The menu keeps its static icon.

## Design references

- `traco.mp4` shows the original timing in light mode, dark mode and at quarter speed in light mode. The dark part ends on black because the dark screenshot was missing.
- `scene.js` draws the four options frame by frame. Traço is option 1, counted from 0.
- `mark.js` holds the three outlines of the logo.

## Phone implementation

Both stages use the same fixed-size vector in `mobile/src/main/res/drawable/traco_mark.xml` and the three paths from `values/traco.xml`.

1. The right stroke starts first, the middle follows after 80 ms and the note after 160 ms. Each grows to 64% of its contour in 560 ms.
2. During loading, only `trimPathOffset` repeats. Each stroke follows its own closed path once a second. There is no fill or change of size.
3. When the first page can draw, `traco_finish.xml` completes the outlines and fills the note once in 300 ms. The entire splash then fades without zooming.

On Android 6 through 11, the launcher stays visible until the process has a window. This avoids a static preview in the system theme before Svartifoss can read True Black. `OpeningAnimation` uses the page background and saved accent. It gives the vector a fresh frame before inflating the Watch tab underneath. `MainActivity` measures and lays out that tab in the same posted task, so RenderThread can keep drawing the strokes during that work on Android 7 and newer.

Android 12 and newer run the vector in the system splash. The dark starting window uses black because Android draws it before it can read app preferences. The system exit listener starts the same finish when an icon is present.

## The first open

On a new install the opening goes on into the welcome screen (`quickstart/WelcomeIntro`) instead of fading. The outline closes and the logo fills as above, and as the last of it fills the same logo is already leaving for the top of the welcome screen, getting smaller and turning from the accent to white, while the background clears to show the photo. The name comes up with it at the end, and the words and buttons follow while it lands. The strokes move for 860 ms and the rest takes 1,640 ms, all of it timed in `WelcomeIntroMotion`.

The way up is one gesture. Place, size and the shallow arc all follow one curve whose speed grows from nothing and is spent slowly (`glide`). The first version had a steep curve for the way up and a second one for the way aside, covered 40% of the way in a tenth of a second and then turned left, and the owner saw a machine in it. A touch goes to the end.

Developer → Show welcome screen plays it again. Clearing the app's data brings back the real first open, which on Android 12 and newer starts in the system splash. Below that, `MainActivity` draws the opening's background before it asks for the welcome screen, or the screen would be black in between.

## Check on a phone

Start with the process stopped. With True Black enabled in dark mode, check for a black background from the first app frame. Look for strokes moving around an unfilled note, then a single fill and a fade into the Watch tab. Returning from the background or rotating the screen should leave the app ready to use without replaying the splash. With animations disabled the app should open directly.
