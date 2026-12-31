# Double pinch: improvement work in progress (handoff notes)

Written 2026-11-14 at the end of an investigation session, for the next session to continue. **No project source file was changed in that session.** The only new files are this document and the simulation scripts in `scripts/pinch-sim/` (untracked, uncommitted). Read `docs/ticwatch-double-pinch.md` and the *One-handed hand gesture* part of `CLAUDE.md` first; this file only adds what was learned and decided since.

## The request

The owner (in Portuguese): the "pinça dupla" feature must be improved as far as possible. It does not work every time, it is imprecise, it works only in perfect conditions, and "not for everything". Read as four complaints: recall, precision, robustness, and coverage (where the gesture works).

## What was verified on his devices (read-only, over adb)

- Watch: TicWatch Pro 5, Wear OS 4 / API 33, firmware `TMDB.240925.002`, Svartifoss debug 4.3.1 (193). Phone: Pixel 3, debug 93. Both debuggable, so `run-as com.svartifoss.snfell` works.
- **He is on the native Mobvoi detector and has never calibrated on this install.** Neither device's preferences hold `wear_hand_gesture_mode` or any `wear_pinch_*` key.
- **Assignments are fine:** playing config has button 15 = `SkipToNextAction`, stopped config has `PlayPauseToggleAction`. A missing stopped assignment is not the cause.
- **The IMU cannot go faster than 52 Hz.** `dumpsys sensorservice` lists the LSM6DSO accelerometer and gyroscope with `maxRate=52.00Hz`, so `HIGH_SAMPLING_RATE_SENSORS` buys nothing. `mobvoi_syncdata` (200 Hz) is the health app's sync channel (its 16 floats are packed bytes, and `n8.d` registers it at 5 Hz on screen-on), not raw IMU. Do not chase it.
- `mobvoi_pinch` is type 33171134, on-change, handle `0x925` non-wakeup and `0x926` wakeup.
- **Mobvoi sensor timestamps are on the `elapsedRealtime` base** (a `mobvoi_syncdata` event had `ts=37663.35` at wall 10:17:49, with boot at 23:50). So an event's age can be judged against `SystemClock.elapsedRealtimeNanos()`. The existing code avoids that comparison on principle.
- Watch settings: `master_gestures_enabled=1`, `gesture_primary_action_user_preference=1`, `gesture_dismiss_action_user_preference=1`, `ticwatch_tilt_to_wake=2`, `ambient_enabled=0` (always-on display off), `screen_off_timeout=30000`.
- Watch file log (`cache/logs/log_*.log`, keeps debug lines): the pinch sensor is registered only in short windows, many of 0.3 to 15 seconds, because it follows the player's resume, focus and ambient state. In about 32 minutes of listening on 11-13 and 11-14 there was no pinch event of any value, **but the watch was on its charger and off the wrist** (`mStayOn=true`, off-body sensor 0), so this says nothing about firmware recall. At three registrations no activation replay arrived, but no earlier event existed since boot, so replay behaviour is still unknown.
- No real pinch could be recorded (watch off the wrist), and an emulator has no `mobvoi_pinch` sensor. **Every recognition claim below is from simulation or from reading code.**

## Diagnosis: why it only works in perfect conditions

1. **Arming is tied to the player being in front.** `DoublePinchGestureController.canListen()` needs the player resumed, focused, attached, display `STATE_ON` and not ambient, and it unregisters and re-registers the sensor on every one of those changes. Each registration restarts the firmware algorithm on the sensor hub, so a pinch made right after raising the wrist probably lands in its cold start. This is a hypothesis: the cold-start time could not be measured.
2. **`MobvoiPinchEventFilter.REPLAY_WINDOW_MS = 300`** discards any event that arrives within 300 ms of registration, real or not.
3. **Firmware recall is what it is:** 5/8 natural, 8/8 deliberate, and 1 false detection in 8 arm-movement windows (the September probe in `docs/ticwatch-double-pinch.md`).
4. **Coverage:** nothing outside the player. Not the queue, menu or lyrics screens, and not the watch face while music plays.
5. **The calibrated ("experimental") detector is structurally weak.** Its high-pass has a 0.12 s time constant (1.33 Hz), so ordinary arm movement passes almost whole and the only defence is a hard veto on instantaneous gyro magnitude at 0.15 to 0.3 rad/s, which also vetoes real pinches made with a wrist that is not rigid. The fitter picks the most conservative threshold that recognises the most attempts, which sits just under the calibration pinches, and everyday pinches are weaker. There is no isolation rule, so a rhythmic train of impulses pairs up.

## Design decided (not built yet)

1. **One process-scoped gesture centre on the watch** replacing the per-activity controller. It owns the subscriptions, and separates *arming* (sensor registered) from *dispatch* (an action runs). Fed by activity lifecycle, display state, `WatchMusicService` alive, preferences and the button configs.
2. **A scope setting**, new synced key `wear_pinch_scope` (global, in `EXPORTABLE`, not scoped): `player` (today), `screen` (whenever the watch screen is on while the session service is alive, including the watch face) and `always` (screen off too, using the wake-up sensor `0x926` and a short wakelock around the send). Proposed default `screen`; that changes behaviour for existing users and is the owner's call. An internal `app` level (any Svartifoss screen) is the cap for the IMU detector, because outside our own activities there is no `onUserInteraction`, so a screen tap cannot be told from a pinch.
3. **Keep the sensor warm:** arm on session alive and (display on, or scope `always`) and assigned in either config, from a process-level `DisplayListener`, and stop re-registering on focus changes. Whether to stay registered with the screen off for `player`/`screen` scopes was left open because the hub's power cost is unknown (it might use the gyro or even the PPG).
4. **Replace the 300 ms arrival window by the event's own timestamp:** stale if older than about 2 s; an activation replay if generated before registration plus about 60 ms; fall back to the arrival window only when the timestamp base looks wrong (age below about -1 s).
5. **Headless dispatch outside the player:** read `phoneConnection.musicState.value` at dispatch time (never `observeForever` it, that would hold the connection open), parse the active raw config (`rawPlaybackConfig`/`rawStoppedConfig`, plain `MutableLiveData`, safe to observe) for button 15, and send `phoneConnection.executeButtonAction(DoublePinchGesture.buttonInfo())`; the phone resolves the action itself. Actions that open watch UI (the keys in `MusicViewModel.executeActionOnWatch`, except volume up/down) run only from the player. A shortcut `remoteUri` goes through `ShortcutPlayRequest.start`. Vibrate on every recognised pinch.
6. **A third mode `combined`** in `wear_hand_gesture_mode` (firmware or calibrated detector, whichever fires first, deduplicated in a window of at least 700 ms). Old builds read an unknown value as native.
7. **Calibrated detector v2** (prototype below), profile version `2`, with v1 profiles treated as "calibrate again". Calibration must record raw 7-channel samples so the fit can choose the filter. `PinchCalibration.decode` caps the string at 200 characters and the transfer at 512 bytes, so encode numbers with about 6 significant digits.
8. **Test screen** on the watch should count firmware detections beside the calibrated ones and be usable without a profile, so recall can be measured on the wrist in 20 seconds.
9. `PinchCalibrationActivity` in front means no dispatch and no IMU from the centre. Touch tracking for the other activities can wrap `Window.Callback` from the lifecycle callbacks instead of editing each one.
10. New strings need all 44 translations on each side (`pinch_settings.xml` on the phone, `pinch_calibration.xml` on the watch), or `lintVital` fails a release build. `hand_gestures_hint_ready`, `pinch_gesture_note` and `pinch_controls_calibrated` say "while the player is open" and must change with the scope.
11. For testing without a wrist: a debug-only receiver that injects a native detection into the centre (the shape of the phone's `SimulatedWatchCommandReceiver`), and emulator console sensor commands for the IMU path.

## Detector v2 prototype (Python, `scripts/pinch-sim/`)

`gen.py` synthesises wrist IMU streams at 52 Hz (generated at 1040 Hz, averaged per output sample), `v1.py`/`v1det.py` are a faithful port of the shipping detector and fitter, `v2det.py` is the redesign with several `Variant` objects, `bench.py` runs them side by side: `python3 bench.py v1det v2det:f3 6` (about 4 minutes; needs numpy). **Every amplitude in `gen.py` is an assumption.** The honest reading is relative: same data, two detectors.

The variant to port is **`f3`**:

- Per-axis two-stage one-pole high-pass on accelerometer and gyroscope, coefficient from the real sample interval, cut-off chosen by the fit from 4, 6 and 9 Hz.
- Each channel is the magnitude, or the part along the main direction of the calibration taps (top eigenvector of the 3x3 second moment of the samples within 2 of each tap peak) when that direction holds at least 55% of the energy.
- Score `s^2 = w*(u/A)^2 + (1-w)*(v/G)^2`: `A`, `G` are the median over attempts of the *second* strongest separated peak (both taps must clear the line), floored at 3x the resting 95th percentile; `w = snrU^2/(snrU^2+snrV^2)`. Envelope `e` = RMS of `s` over 3 samples.
- Trigger = max(noise guard 2.0 x resting P95 of `e`, `theta`/sensitivity, 2.2 x median of `e` over a 44-sample window lagged by 8 samples). A pulse starts at 0.75 x trigger and ends at max(half its start level, 40% of its own peak); a rise within 120 ms of the previous one is the same tap; a pulse over 260 ms, or with sustained rotation above the fitted limit, or with sway above 0.5 m/s2, is invalid and clears the pending pair.
- Sustained rotation = gyro magnitude low-passed at 0.15 s. Sway = magnitude of (accel low-passed at 0.08 s minus accel low-passed at 0.8 s), low-passed at 0.4 s. Simulated levels: sway 0.22 m/s2 holding the wrist up, 0.66 shifting the arm, 0.75 walking.
- Pair: gap 120 ms to the max-gap setting, peak ratio at most 4, geometric mean of the two peaks at least the trigger, and isolation: nothing at or above max(0.5 x weaker peak, 0.8 x trigger) in the `max(150 ms, 1.25 x gap)` before the first pulse (ignoring its last 30 ms), nor in the `min(350 ms, that)` after the second. The detection fires at the end of that quiet, so it costs roughly 150 to 350 ms of latency.
- Fit: for each cut-off, projection option and rotation factor (3.0, 2.0, 1.4, 1.0 times `max(0.35, 1.5 x q75 of rotation at the taps + 0.1)`), run the detector over a log grid of `theta` (0.10 x 1.15^k, 24 steps); keep the longest run with no detection in rest or movement and at least two thirds of attempts recognised; `theta = lo^0.7 * hi^0.3`, deliberately towards the sensitive end because calibration pinches are firmer than everyday ones. Prefer the most attempts recognised, then the highest `hi / noise`.

Last benchmark (6 simulated wrists per strength, calibration done holding the wrist up, 12 pairs per case, 60 s per false-trigger case):

| | shipping detector | v2 `f3`, firm pinches | v2 `f3`, medium pinches |
| --- | --- | --- | --- |
| Calibration succeeds | 0 of 6 at every strength | 6 of 6 | 5 of 6 |
| Recall, forearm resting, pinch at 1.0x / 0.7x / 0.5x of calibration strength | none | 0.93 / 0.94 / 0.64 | 0.93 / 0.52 / 0.08 |
| Recall, wrist held up, 1.0x / 0.7x | none | 0.96 / 0.96 | 0.88 / 0.53 |
| Recall while shifting the arm or walking | none | about 0.03 and 0 | about 0.02 and 0 |
| False triggers per minute: still, held, shifting, gesturing, jerks, walking, typing | none | 0 in all | 0 in all |
| False per minute on repeated single taps / triple taps | none | 0.5 / 3.2 | 0.2 / 4.0 |

Weak pinches (0.6x) fail calibration in every variant: at 52 Hz they do not rise above tremor and sensor noise. Recall while walking or shifting the arm is zero **on purpose**: an earlier variant without the sway veto reached 0.3 to 0.5 there but fired 1.5 to 6 times a minute while walking. In an earlier run with a gentler mix and calibration done with the arm rigid, the shipping detector calibrated for 6 of 16 wrists and then recognised about 0.6 of pairs with the arm still and none in any other posture.

Variants that were tried and dropped: plain threshold crossings without the envelope (ringing read as a train); an isolation floor of half the trigger (resting noise broke it, recall under 0.5); a background factor of 3.0 (too high once the envelope is smoothed); magnitude only, without the direction (`f4`, clearly worse on medium pinches).

## Next steps, in order

1. Port `f3` to `common/.../ExperimentalPinch.kt` with a deterministic Kotlin generator in the tests; label those tests as simulation, never as accuracy.
2. Build the gesture centre, the scope policy and the event merger as pure functions with JVM tests, then wire `MainActivity`, `WatchMusicService`, `SvartifossWatchApp` and `PinchCalibrationActivity`.
3. Rewrite `MobvoiPinchEventFilter.acceptLive` around the event timestamp and extend `MobvoiPinchEventFilterTest`.
4. Phone: mode and scope in `PinchSettingsDialog`, the new key in `MiscPreferences.EXPORTABLE`, the hint strings, 44 locales on each side.
5. Update `docs/ticwatch-double-pinch.md`, the `CLAUDE.md` section and `CHANGELOG.md` in the same change.
6. **The wrist test is the only real validation.** Ask before installing on his devices. Then, with the watch on his wrist: read the file log for `Mobvoi double pinch received` against what he did, measure the cold start (pinch right after raising the wrist, with and without keep-warm), and record one raw calibration session to re-tune the constants above against real data. A debug-only dump of the raw capture to `cacheDir` would allow that.

## Open decisions for the owner

- Default scope: `screen` (proposed) or keep `player`.
- Whether the sensor may stay registered with the screen off outside the `always` scope (removes the cold start; hub power cost unknown).
- Whether the roughly 150 to 350 ms confirmation delay of the calibrated detector is acceptable.
