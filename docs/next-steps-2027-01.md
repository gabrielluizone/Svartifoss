# Next steps, January 2027

What was being worked on when the session of 2027-01-01 ended, for whoever continues on `master`.

## Done and pushed

- The work Codex left unfinished: less memory on the phone and the watch, crown volume in the phone's real steps, colors that fade with the cover, leaving the player only from the left edge, the Credits screen, the songs of a shortcut drawn as the queue's pills, quick panel pictures in the theme's cover shape.
- Crown volume answers at once. The watch works out the next level by itself and sends absolute values (`VolumeLevels`, `VolumeHold`).
- Icons have a color (`common/IconInk`, `PhoneAction.iconInk`, `iconColor` in `actions.proto`), in two variants for dark and light grounds.
- The icon window (`view/IconPickerWindow`, with its icons in `BuiltInIconPicker`).
- A selected button of a light panel style is dark (`RowSurface.active`), on the watch and in the preview.
- A liked song whose notification still says "Like" (YouTube Music) is read as liked (`likedByWording`).
- The window of an action in the watch menu (`ActionEditorActivity`).

## Still to do

1. **Audio output list like Google's "Select audio output"**, asked for with a picture. Two-line title in the middle without the disc; the output in use as a dark container of the theme's color (`RowSurface.chosen`) with "Current" under its name; the others as the queue's pills with an icon for the kind of device; last, an outlined "+ Pair new device".
   - The list is `CustomLists.AUDIO_OUTPUTS`: `PhoneAudioOutputs` and `MusicService.answerAudioOutputs` on the phone, `MenuScreen`/`MenuListLayout`/`MenuActivity` on the watch.
   - It only exists on Android 15 with the watch role. An older phone (the Pixel 3 has Android 10) opens its own switcher. There the list could show what is connected, from `AudioManager.getDevices` and `MediaRouter.getSelectedRoute`, and a pick could open the phone's switcher. That needs a new field in `MusicState`, in its dedupe too, so that older phone apps keep today's behavior.
   - "Pair new device" opens the phone's Bluetooth settings through `AudioOutputSwitcherActivity`. Its row needs an index for the stem button, as `MenuListLayout.helpIndex` has.
2. **Look at these on the devices.** They are tested or compiled and nobody has seen them yet: the swipe from the left edge, the color fade, Credits, a shortcut's songs, quick panel cover shapes, the action window, the icon window and icon colors on each kind of layout, the dark selected buttons.
3. Playback icons (`PlaybackIconsDialog`) picks an icon without a color. The color of the same button is in its own window under Controls.
4. Translate the new texts in the single pass planned for 5.0. They are in English and Brazilian Portuguese.
