# Always-on, gestures, like and glass

Requested from comments on r/WearOS, December 2026. What is done, what is not, and what was found.

## Done

- Always-on: the clock on every style, text and rings inside the glass, other screens give way to the player, cover and Up Next off for new installs.
- Always-on, 2027-01-02: its buttons work from Wear OS 6 on (Tap on the dimmed screen), any layout's always-on screen on any theme, and the mini buttons as outlines.
- Gestures: lesson, help screen in the actions menu, tips, restart with two vibrations and a question in long content, feedback on every control.
- Glass, playback and mini buttons: see below.
- Like, watch half: `LikeStatus`, `LikeLook`, optimistic drawing that goes back, messages, a question before a blind press removes a like.

- Like, phone half: while the player's words do not say whether the song is liked, the player's own picture goes along as `MusicState.likeButton` and the watch draws it (2027-01-02).
- A card about the always-on screen in the phone's help.

## Not done

1. **Glass for the volume, the quick panel and the Up Next pill.** They still have their own styles only. An idea, waiting for the owner.
2. **Checks.** Large font and 192 dp for the lesson, the help and the messages. Lit pixels after the change.

## Glass

Asked for as a choice between Material and Liquid Glass. The model is a concept video by a fan ([r/GoogleAndroidPixelHub, December 2026](https://www.reddit.com/r/GoogleAndroidPixelHub/comments/1yu3zza/)), not something Google has announced. The app calls it Glass, since Liquid Glass is Apple's name.

- **Where it is chosen.** Player → Controls → Playback buttons, on Expressive, Material, Glance and KitKat, and Mini buttons → Mini buttons background, on every layout. It is a new value of those two settings and not a new setting, so every layout keeps its look and published themes keep working in older versions. The picture picker shows it on the cover before it is applied.
- **Two tones.** Light glass always has dark icons, dark glass always has white ones. The playback buttons can also mix them as in the video: light at the sides, with a dark pause.
- **Playing or paused by shape.** On Glance the three buttons are one sheet that parts while the music plays and runs together when it pauses. KitKat had the same row at first and looked like a copy of Glance, so it has three round drops in the places of its own buttons now, and play turns from a circle into a square. It moves on a short spring and stands still after about half a second.
- **One sheet under all three.** Light glass pill and Dark glass pill come from [a concept for Pixel phones](https://www.reddit.com/r/pixel_phones/s/fN48r29U8C). The sheet (`GlassSheet`) lies under previous, play and next on Expressive, Material and Glance, and under previous and next alone where play stands somewhere else: on Cookie, and on KitKat beside a rail of mini buttons. Previous and next are only icons on it, and play is painted in the color of the cover. The sheet never moves, so it is worked out once for each song. It shows the colors of the cover without its lines, which would run between the icons. On Expressive and Material it comes nearer to the title than the ring did, so the title starts 4% of the screen higher.
- **Reduced transparency.** That is what frosted glass is for: at least 86% of its own colour instead of 56%, no bent picture.
- **Readable on any cover.** The tint gets thicker where the cover works against the icon, until the contrast is 3.6:1, or 4.5:1 on the pill. `GlassBakerTest` checks white, black, grey and busy covers. The guideline asks for 3:1.
- **No blur in real time.** The cover is softened once for each song, away from the main thread, and the glass is worked out once and kept. The always-on screen has none.
- **Shapes with lobes.** The mini buttons can be a cookie, a clover or a tilted pill (`MiniButtonForms`), painted or in glass. `GlassLobes` is the outline of the first two, and `GlassBaker` bends the cover along it as it does along a round corner.

Measured on a TicWatch Pro 5 with its screen off, all cores at 1.7 GHz, and on the large cores of a Pixel 3. Both ran the code of the app outside of it, on a busy picture. Medians, with the code already warm:

| What | Watch | Phone |
| --- | --- | --- |
| Softening the cover, once for each song, clear or frosted | 7.9 or 17.9 ms | 3.9 or 8.2 ms |
| Glance's row, playing or paused, once | 4.7 or 5.4 ms | 1.4 or 1.6 ms |
| Glance's row while it parts, at each frame of the spring | 7.6 ms | 2.5 ms |
| KitKat's three drops, once | 5.2 ms | 1.5 ms |
| KitKat's play while it changes its shape, at each frame | 1.9 ms | 0.6 ms |
| One mini button, once | 1.0 ms | 0.3 ms |
| Any of them while nothing changes, at each frame | under 0.1 ms | under 0.1 ms |

The watch shows 60 frames a second, so each has 16.7 ms, and Glance's parting takes a little under half of that for about half a second. The last line leaves out what the graphics chip does with the finished pictures. The very first sheet takes 141 ms on the watch because its code is not translated yet, so the watch makes one in the background before it is needed. Not measured: the battery. What a whole frame takes in ordinary use is written down by the watch's debug build, apart for each layout and button style (`FrameTimes`).

Those notes showed what the table above does not: on the owner's watch 82% of the frames of Glance with clear glass came late, against 26% to 31% on layouts without it. The glass cut the cover along a path for every button, and a path is worked out again each time it is drawn. Since 2026-12-27 `GlassCutter` cuts each button out as a picture of its own and the graphics chip only has to put pictures down. Whole frames of Glance's row while it parts, on the same watch with its screen off, in milliseconds (median, and the slowest tenth):

| What | Before | After |
| --- | --- | --- |
| Work of the app | 9.1 | 9.6 at first, 6.4 warm |
| Work of the graphics chip | 8.4 | 6.8 |
| The whole frame | 17.7 (30.7) | 16.0 (20.3) |

That is just inside the 16.7 ms of a frame. How often frames come late in ordinary use has not been measured again yet. The next step, if they still do: draw each button as one finished picture, made away from the main thread. In two rounds at rest, a whole frame took 9.4 and 7.8 ms with paths, 8.2 and 5.8 ms with the pictures of today, and 4.6 and 5.4 ms with one picture a button.

## Found

- Android 14 and newer hand the waking touch to the app (`PhoneWindowManager`); Android 13 swallows it.
- Before the change every style lit under 15% of the pixels with the cover off, and up to 50% or more with it on.
- The system moves the picture against burn-in by itself on displays that need it, and Google asks apps not to. The app still moves its own; open decision.
- Google's one-handed gesture API needs Wear OS 7. The app keeps its own pinch detectors.
- SoundCloud, seen on a Pixel 3 (Android 10, 2026-12-26): the session offers `LikeRatingAction` or `UnLikeRatingAction` and the notification "Like" or "Unlike", and the two say the opposite. The app's own heart agrees with the notification. Sending the session's action toggles the like in about a second.
- YouTube Music, same phone: the session says "Undo like" for a liked track.
