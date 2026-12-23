# Double pinch and arm gesture

How the watch notices a double pinch, when it listens, what a pinch does, and what is known about how well it works. The first part describes the code as it is. The second is the evidence behind it, with dates. Nothing here is a published Mobvoi contract, and nothing here measures accuracy on a real wrist beyond the small September probe.

## How it works

### Four detectors

| Detector | What it is | Where it can listen |
| --- | --- | --- |
| `SENSOR` | Mobvoi's own `mobvoi_pinch` sensor, on TicWatch | On any screen, and with the screen off through its wake-up variant |
| `WINDOW` | The public Wear OS gesture (`GestureInputManager`, Wear SDK API 36.1), on the Pixel Watches that have it | Only while one of the app's windows is in front |
| `MOTION` | The app's own detector on the accelerometer and gyroscope, after a calibration | Only on the app's screens, with the watch awake |
| `RESTING` | The app's own detector on the accelerometer alone, for an arm that hangs or rests | Only with the screen off, and only when its option is on |

`MOTION` stops at the app's screens because a finger on the glass shakes the wrist the way a pinch does. On its own screens the app hears about every touch, button and turn of the crown, and `PinchInteractionGuard` ignores this detector for 800 ms after one. Nothing reports touches on the watch face or in other apps.

`PinchInputs` says which of them this watch has. The public gesture is preferred over the vendor sensor, and a watch uses only one of the two. Types of the Wear SDK stay behind an API check, since a watch without the 36.1 feature must never load them. `WatchInfo.handGesture` tells the phone the result; `READY` means that there is something to listen to, not that it recognises well.

### The settings

All are global, chosen in **Gesture settings** on the phone and synced to the watch.

- **Mode** (`wear_hand_gesture_mode`): `native`, the watch's own detector and the default; `experimental`, the calibrated one instead; `combined`, both, where the first to notice the pinch runs the action. `PinchMerger` drops a report of the other detector within 900 ms, because it is the same pinch. A mode that needs a calibration and has none keeps the watch's own detector.
- **Where it works** (`wear_pinch_scope`): `player`; `screen`, any screen of the watch and the default; `always`, with the screen off too. Only `SENSOR` can do more than the app's own screens, so the last two differ from each other only on a TicWatch.
- **Screen off and arm down** (`wear_pinch_arm_down`, off by default): adds `RESTING`, whatever the other two say. It is an option of its own because of its battery cost, which the setting warns about.

A watch app from before 5.0 reads `combined` as `native` and does not know the scope.

### Listening and counting

`PinchGestures` owns every subscription. It lives as long as `WatchMusicService`, that is while a screen of the app is open, music plays or a track is paused, because Android only delivers sensor events to an app in the background through a foreground service. `PinchListening` (pure, tested) answers two separate questions:

- **Does a detector listen?** `SENSOR` listens from the moment the screen turns on until it turns off, whatever is in front. Each registration restarts the recognition inside the watch, so registering it only when the player appears probably loses the pinch the wrist was raised for. `WINDOW` and `MOTION` listen only where they count.
- **Does this pinch count?** Asked again for each pinch, from the scope and from what is in front at that moment.

Nothing listens without an action assigned to the double pinch, which is how a new install starts, and nothing counts while the calibration screen is open.

Nothing listens while the watch is off the wrist either (`Wrist`). A watch being carried or put on its charger moves enough to be taken for a gesture. The off-body sensor needs no permission and the system keeps it on for the lock screen. On the TicWatch it changed its answer several times within about eight seconds while the watch was being taken off, so off counts after five seconds in a row. It never sees some wrists at all, for example tattooed ones, so off is believed only after the sensor has said on.

On an on-change sensor Android delivers the current value when it is switched on, which here can be the last pinch once more. `MobvoiPinchEventFilter` refuses a pinch that happened less than 300 ms after the sensor was switched on, or before it, judged by the event's own time. The sensor clock cannot be trusted for this: on 2026-12-22 every sensor of the TicWatch ran 14.5 seconds ahead of `SystemClock.elapsedRealtimeNanos`. A time from the future is judged by its arrival instead. No repeated value was seen when the sensor was switched on in that recording.

A pinch in the first second after the screen turns on is refused too (`PinchScreenOnGuard`). The sensor once reported one 0.65 s after the screen came on, while the arm was being raised.

### What a pinch runs

With the player in front, the player runs its action, exactly as for any other control. Anywhere else `PinchCommand` decides from the same configuration: the phone is asked to run the action, volume and streaming shortcuts take the routes the watch uses for them, and an action that opens a screen on the watch does nothing, because Android does not let an app open a screen over another one. The watch vibrates only when something ran.

### Pinching on

Mobvoi's detector misses about half of the pinches made one after another. After a pinch that skipped a track, changed the volume or moved within the song, `PinchRepeatDetector` (common, pure) listens to the motion sensors for 2.5 seconds, and each short burst from the fingers runs the action again and starts the 2.5 seconds again. One pinch is enough. It needs no calibration, because the first pinch has already been confirmed. A burst counts 250 ms after it begins, if the arm was not turning. A touch ends it. Other actions, like play or pause, are never repeated.

Many players report a pause for a moment at each skip. A repeat therefore runs what the first pinch ran, and never the action assigned to stopped music.

With the screen off, a 5 second wake lock covers the message to the phone.

### The arm-down detector

Mobvoi's detector reports nothing while the arm hangs down. `RestingPinchDetector` (common, pure) covers that with the screen off, without a calibration: two to four short knocks within 0.9 s, after 0.4 s of quiet and followed by 0.4 s of quiet, on an arm that is not carried about. A knock has to reach 0.15 m/s² and five times the usual level of the last second.

It reads the wake-up variant of the accelerometer and lets the sensor collect half a second of samples before it wakes the watch, so that the processor can sleep in between. The gyroscope is left out because the TicWatch reserves no such memory for it. The action therefore comes about 0.4 to 0.9 s after the pinch. It listens while music plays and for 5 minutes after a pause, since a paused track can stay for hours. While pinching on it is off, because the repeats are heard live. `PinchMerger` allows 1.4 s instead of 0.9 s for a pinch that the watch's own detector reported as well.

### The arm gesture

A second gesture with an action of its own (`ArmGesture`, button code 16), for a movement of the whole arm. `wear_arm_gesture` chooses which: `twist2` (default) and `twist3`, turning the wrist to and fro, or `hammer2`, two blows in the air. It starts without an action, like the pinch. In the code it is the detector `ARM`, and everything after the report is shared with the pinch.

- **Twist** reads the gyroscope's x axis, which runs along the forearm on either arm. It counts turns faster than 9 rad/s in alternating directions, each within 0.45 s of the one before: 4 for twice, 5 for three times. It answers at the last turn, and turning on does not run it again.
- **Hammer** reads the accelerometer. Two blows above 35 m/s², 0.28 to 0.7 s apart, and no third within 0.5 s.

`wear_arm_sensitivity` (`ArmSensitivity`) sets how strong the movement has to be, and nothing else. There is no guided calibration, because these movements are large and what differs between people is mostly their strength. The limits above are Normal.

| | Low | Normal | High |
| --- | --- | --- | --- |
| Twist, rad/s | 12 | 9 | 6 |
| Hammer, m/s² | 40 | 35 | 28 |

Replayed over both recordings (14 minutes of one wrist), every level found all 16 twists and none elsewhere. The hammer was found 7 times of 8 on Low and 8 of 8 on High, and both had one false report, just after the walking step. Whether High is quiet enough on a walk or through a day is not known.

It listens while the screen is on and follows **Where it works**. With the screen off it needs **Screen off and arm down**, and then uses the wake-up sensor in batches, with the screen on too, because the movement itself often turns the screen on and must not be cut in half. That adds up to half a second. The TicWatch promises no memory for batches of the gyroscope, so a twist may cost more battery there than a pinch.

The two gestures do not conflict: the pinch detectors refuse an arm that moves, and pinches never turn or shake the arm this hard.

### The calibrated detector

`ExperimentalPinchDetector` (common, pure) looks for two short knocks of the size this wrist's own taps have, close together and with quiet around them.

1. **Filter.** Two high-pass stages per axis on both sensors take the arm out. The cut-off is 4, 6 or 9 Hz, chosen by the calibration, and the coefficients come from the real time between samples.
2. **Score.** Both sensors, each divided by the size of a calibrated tap and weighted by how clearly it showed the taps. When the taps push the watch along one line, only the part along that line counts. The score is smoothed over three samples, so a tap that rings stays one pulse.
3. **Line.** The calibrated threshold divided by the sensitivity, never below twice the resting noise, and at least 2.2 times the usual level of the last second.
4. **Pair.** Two pulses of at most 260 ms, at least 120 ms and at most the "time between pinches" apart, neither more than four times the other, whose sizes together reach the line, with nothing comparable shortly before the first or after the second. That last wait is why a detection comes 150 to 350 ms late.
5. **Moving arm.** No pulse counts while the arm is carried about or keeps turning. This gives up pinches made while walking, on purpose: a variant without this rule recognised a third to half of them in simulation and fired 1.5 to 6 times a minute.

`PinchCalibrationFitter` learns the tap's size, direction and weight from the recording, runs the detector over it with every candidate threshold, and keeps those that recognise at least two thirds of the attempts and never fire during rest or arm movement. It takes a value towards the sensitive end of the widest usable range, because people pinch harder in a test than in daily use. A refusal says which part of the recording was not usable and how many taps each attempt held.

### Calibrating and testing

**Gesture settings** on the phone opens the screen on the watch (`/IdleMessages/OpenPinchCalibration`). Svartifoss has to be open there, because the system can refuse a screen opened from the background. The recording is a countdown, 4 s of rest, six attempts of 3 s with 2 s between them, and 6 s of arm movement (`PinchCalibrationTimeline`). Raw samples stay in memory. If the screen turns off during the arm movement with about two seconds of it recorded, the recording is used, since that part is what makes Wear OS think the wrist was lowered.

**Test without actions** counts for 20 seconds without running anything. It counts the watch's own detector, the calibrated one, or both side by side, and works without a calibration. It is the quickest way to find out which detector suits a wrist.

Saving sends the profile to the phone (`pinch_calibration.proto`) and waits for it to come back with the same id. The phone stores it before the music command inbox sees anything, so saving never starts the music service. Profiles are version 2. One saved for the first detector reads as no calibration, and the phone says that a new one is needed.

`PinchPreferences` reads the numeric settings as text or as whole numbers, because calibration builds of September 2026 stored numbers and `Preferences.getInt` crashes on them.

### Trying it without a wrist

Debug builds have a receiver that only the shell can reach:

```sh
adb shell am broadcast -n com.svartifoss.snfell/.watch.debug.SimulatedPinchReceiver --es detector sensor
```

It enters where a detector reports a pinch, so everything after that is real: whether it counts on this screen, what it runs, and the message to the phone. `--es detector` also takes `window`, `motion`, `resting` and `arm`. `--ez worn false` and `--ez worn true` stand in for the off-body sensor instead, and those steps are logged with `Wrist:`. Every step of the real path is logged with `Double pinch:` in front, including each value of the Mobvoi sensor with its age and the time since it was switched on.

## Evidence

### The TicWatch Pro 5 sensor (September and November 2026)

Wear OS 4, API 33, firmware `TMDB.240925.002`. That watch cannot use the public gesture, which arrived with API 36.1.

- An ordinary app can register for `mobvoi_pinch` (vendor `mobvoi`, type `33171134`, on-change). There is a wake-up and a non-wake-up variant; both delivered the same event times, so the app subscribes to one.
- Guided double pinches produced `values[0] == 2`, one event per gesture. It is one completed double pinch, not half of one.
- The accelerometer and gyroscope deliver at most 52 Hz (`dumpsys sensorservice`), so the permission for faster sampling would bring nothing.
- No sensitivity setting of Mobvoi's detector was found.

A guided probe on 2026-09-11 made eight attempts per run, each with a window of 1.8 s. Events were assigned to the windows by arrival, which does not prove what the hand did.

| Instruction | Windows with a detection | Detections outside the windows |
| --- | --- | --- |
| Natural double pinch, first run | 5 of 8 | 0 |
| Natural double pinch, second run | 5 of 8 | 0 |
| Deliberate double pinch | 8 of 8 | 0 |
| Move the arm without pinching | 1 of 8 | 0 |

So the watch's own detector misses some natural pinches, and once took an arm movement for one. The samples are too small for a rate.

### A recorded session (2026-12-22)

One wrist, one session, 268 seconds of both motion sensors and of `mobvoi_pinch`, with spoken cues and the screen off throughout. The tools are a small program for `app_process` and a script that speaks the cues. The recording is personal data and is not in the repository.

| Step | Reported by the watch |
| --- | --- |
| Double pinch, wrist raised | 8 of 8, about 0.4 s after the first tap |
| Raise the arm and pinch | 6 of 6, never less than 1.2 s after the arm was up |
| Double pinches in a row, as fast as comfortable | 7 of about 13, never less than 1.1 s apart |
| Double pinch with the arm hanging | 0 of 8 |
| Single pinches | 0 of 8, as it should be |
| Raise the arm eight times without pinching | 0 |
| 20 s of ordinary arm movement | 0 |

So the sensor works with the screen off, but not with the arm down. `PinchRepeatDetector` was designed on this recording: added to the watch's own detector it brings the pinches in a row from 7 to 12, and adds nothing while the arm is raised, lowered after a pinch, or moved. Its limits were chosen on the same recording that these numbers come from, so they show that it can work, not how well it works on another wrist.

`RestingPinchDetector` on the same recording: 7 of 8 double pinches with the arm hanging, 8 of 8 with the wrist raised, and none in the steps with single pinches, raised arms and arm movement. It missed all six pinches made right after raising the arm, most likely because the arm had not been quiet for long enough; the watch's own detector takes those. The recording has no walking in it, and here too the limits were chosen on the data they are judged by.

### A second recorded session (2026-12-22, evening)

The same wrist, 485 seconds, screen off. The detectors marked "app" are `RestingPinchDetector`, `TwistDetector` and `HammerDetector` replayed over it. The pinch detector had been fixed before this recording; the limits of the two arm detectors were chosen on it.

| Step | Watch's own detector | App |
| --- | --- | --- |
| Double pinch, wrist held in the air | 0 of 6 | 1 of 6 |
| Double pinch, forearm level and still | 4 of 8 | 6 of 8 |
| Double pinch, arm on the table | 3 of 8 (two of them for one attempt) | 6 of 8 |
| Twist three times | | 8 of 8 |
| Twist twice | | 8 of 8 |
| Hammer twice | | 7 of 8 |
| Typing on the phone, about 30 s | 0 | 0 |
| Doors, drinking, clothes, 45 s | 0 | 0 |

The pinches were weaker than in the first session, and with the wrist in the air the arm was moving while pinching. That is what both pinch detectors refuse. The step meant for an arm hanging down was made with the forearm level, and the step meant for walking shows almost no movement, with one false pinch in it. **Walking is therefore still untested**, for every detector.

Neither arm gesture fired outside its own step in either recording. A twist is far outside of ordinary movement (12 to 27 rad/s, four to six times in alternation), so it is the more dependable gesture.

### Why it only worked in perfect conditions (November 2026)

Read from the code and from the log of a watch that was charging, not from pinches:

1. The sensor was switched on and off with every change of focus, screen and ambient mode of the player, often for a few seconds at a time. Recognition starts over each time.
2. Any event in the first 300 ms after that was discarded, a real pinch too.
3. It worked nowhere but on the open player.
4. The first calibrated detector let slow arm movement through its filter, rejected pinches made with a wrist that was not rigid, and had no rule for quiet around the pair.

### The calibrated detector in simulation

A Python prototype ran both versions on synthetic wrists at 52 Hz, six per strength, with the calibration made holding the wrist up. The amplitudes in the generator are assumptions, so only the comparison between the two means anything. The Kotlin version gave the same profiles and the same detections as the prototype on the six wrists it was compared on.

| | First detector | Current, firm pinches | Current, medium pinches |
| --- | --- | --- | --- |
| Calibration succeeds | 0 of 6 at every strength | 6 of 6 | 5 of 6 |
| Recognised with the forearm resting, at 1.0, 0.7 and 0.5 of the calibration strength | none | 0.93, 0.94, 0.64 | 0.93, 0.52, 0.08 |
| Recognised holding the wrist up, at 1.0 and 0.7 | none | 0.96, 0.96 | 0.88, 0.53 |
| Recognised while walking or shifting the arm | none | about 0 | about 0 |
| False detections per minute: still, held up, shifting, gesturing, jerks, walking, typing | none | 0 | 0 |
| False detections per minute: repeated single taps, triple taps | none | 0.5, 3.2 | 0.2, 4.0 |

Weak pinches fail the calibration: at 52 Hz they do not stand out from tremor and sensor noise.

### Still unknown

Only a wrist can answer these, and the constants above should be tuned again with the answers:

- How long the watch's own detector takes to recognise a pinch after it is switched on.
- How often the repeats after a pinch run by accident in daily use, and how they do on other wrists.
- Whether the calibrated detector recognises real pinches, and how often it fires in daily use.
- What the sensor costs in battery with the screen on, and with the screen off through the wake-up variant.
- What the arm-down detector costs in battery, and how often it fires while walking, typing or cooking.
- Whether a Pixel Watch delivers the public gesture over the app's other screens as it does over the player.
- Samsung's gestures. Nothing here applies to them.

## References

- [Wear SDK GestureInputManager](https://developer.android.com/reference/com/google/wear/input/GestureInputManager)
- [Android sensor reporting modes](https://source.android.com/docs/core/interaction/sensors/report-modes)
- [SensorManager registration parameters](https://developer.android.com/reference/android/hardware/SensorManager)
