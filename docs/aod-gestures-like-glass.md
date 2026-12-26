# Always-on, gestures, like and glass

Requested from comments on r/WearOS, December 2026. What is done, what is not, and what was found.

## Done

- Always-on: the clock on every style, text and rings inside the glass, other screens give way to the player, first-tap option, cover and Up Next off for new installs.
- Gestures: lesson, help screen in the actions menu, tips, restart with two vibrations and a question in long content, feedback on every control.
- Like, watch half: `LikeStatus`, `LikeLook`, optimistic drawing that goes back, messages, a question before a blind press removes a like.

## Not done

1. **Like button picture.** `MusicState.likeButton` would let the watch show the player's own picture while the state is not known. The phone does not send it yet.
2. **Gestures.** A card about the always-on screen in the phone guide.
3. **Glass controls.** Proposed: a global `wear_control_material` (`material` by default, `glass`) with a reduce transparency switch, drawn by one function in `common`; the cover blurred once per track, a translucent fill, a thin light border and a highlight at the top; text never on clear glass; none of it in always-on. Call it Glass, since Liquid Glass is Apple's name.
4. **Checks.** Large font and 192 dp for the lesson, the help and the messages. Lit pixels after the change.

## Found

- Android 14 and newer hand the waking touch to the app (`PhoneWindowManager`); Android 13 swallows it.
- Before the change every style lit under 15% of the pixels with the cover off, and up to 50% or more with it on.
- The system moves the picture against burn-in by itself on displays that need it, and Google asks apps not to. The app still moves its own; open decision.
- Google's one-handed gesture API needs Wear OS 7. The app keeps its own pinch detectors.
- SoundCloud, seen on a Pixel 3 (Android 10, 2026-12-26): the session offers `LikeRatingAction` or `UnLikeRatingAction` and the notification "Like" or "Unlike", and the two say the opposite. The app's own heart agrees with the notification. Sending the session's action toggles the like in about a second.
- YouTube Music, same phone: the session says "Undo like" for a liked track.
