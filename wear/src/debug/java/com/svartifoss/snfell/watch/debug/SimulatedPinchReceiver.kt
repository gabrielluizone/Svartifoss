package com.svartifoss.snfell.watch.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.svartifoss.snfell.common.PinchDetector
import com.svartifoss.snfell.watch.input.PinchGestures
import com.svartifoss.snfell.watch.input.Wrist
import timber.log.Timber

/**
 * A double pinch without a wrist, from `adb`.
 *
 * It enters where the detectors report one, so everything after that is the real code: whether a
 * pinch counts on the screen in front, what it runs, and what is sent to the phone. It says
 * nothing about how well a real pinch is recognised.
 *
 * ```
 * adb shell am broadcast -n com.svartifoss.snfell/.watch.debug.SimulatedPinchReceiver \
 *     --es detector sensor
 * ```
 *
 * The detector is `sensor` (also without the extra), `window`, `motion`,
 * `resting` or `arm`, the last for the arm gesture. With `--ez worn false` it is the off-body
 * sensor that speaks instead, as if the watch had been taken off, and with `--ez worn true` as if
 * it had been put on. Exists in debug builds only (`src/debug`), and its manifest entry requires
 * `DUMP`.
 */
class SimulatedPinchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.hasExtra("worn")) {
            Wrist.onReading(intent.getBooleanExtra("worn", true))
            return
        }
        val name = intent.getStringExtra("detector") ?: PinchDetector.SENSOR.name
        val detector = PinchDetector.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (detector == null) {
            Timber.w("Simulated double pinch from an unknown detector: %s", name)
            return
        }
        Timber.d("Simulated double pinch from %s", detector)
        PinchGestures.onPinch(detector)
    }
}
