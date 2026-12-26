# Always-on, gestures, like and glass

Requested from comments on r/WearOS, December 2026. What is done, what is not, and what was found.

## Done

- Always-on: the clock on every style, text and rings inside the glass, other screens give way to the player, first-tap option, cover and Up Next off for new installs.
- Gestures: lesson, help screen in the actions menu, tips, restart with two vibrations and a question in long content, feedback on every control.
- Like, watch half: `LikeStatus`, `LikeLook`, optimistic drawing that goes back, messages, a question before a blind press removes a like.

## Not done

1. **Like, phone half.** `MusicService` must fill `likeState` and `likeButton`, check the player after the command and report `TransportRefusal.LIKE`. Known faults to fix there: `inferMediaActionSemantic` reads "Unlike" as a dislike, `findLikeCustomAction` matches "dislike", and `hasSamePublicContent` ignores a like that changed. State may be claimed only when the app was seen saying it both ways. `MusicStateDedupe` must compare the two new fields. This is the same work as issue #5.
2. **Phone settings for gestures.** Restart and like in the center hold picker (`CenterLongPressAction` already reads both), restart on the top edge hold for new installs, "Restore default controls", a card about the always-on screen in the guide.
3. **Glass controls.** Proposed: a global `wear_control_material` (`material` by default, `glass`) with a reduce transparency switch, drawn by one function in `common`; the cover blurred once per track, a translucent fill, a thin light border and a highlight at the top; text never on clear glass; none of it in always-on. Call it Glass, since Liquid Glass is Apple's name.
4. **Checks.** Large font and 192 dp for the lesson, the help and the messages. Lit pixels after the change.

## Found

- Android 14 and newer hand the waking touch to the app (`PhoneWindowManager`); Android 13 swallows it.
- Before the change every style lit under 15% of the pixels with the cover off, and up to 50% or more with it on.
- The system moves the picture against burn-in by itself on displays that need it, and Google asks apps not to. The app still moves its own; open decision.
- Google's one-handed gesture API needs Wear OS 7. The app keeps its own pinch detectors.
