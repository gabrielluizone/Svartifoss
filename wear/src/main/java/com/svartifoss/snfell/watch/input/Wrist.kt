package com.svartifoss.snfell.watch.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import timber.log.Timber

/**
 * Turns what the watch's off-body sensor says into one answer: is somebody wearing it?
 *
 * The sensor changes its mind several times while a watch is being taken off (for about eight
 * seconds on a TicWatch Pro 5), and tightening the strap lifts it for a moment too, so "off" has
 * to last. Some wrists, with a tattoo for example, it never sees at all. There "off" means nothing, so it is
 * believed only from a sensor that has said "on" before.
 */
internal class WristState {
    /** Whether the sensor has ever felt this wrist. */
    var seenWorn = false
        private set
    private var offSinceMs: Long? = null

    var worn = true
        private set

    /** True when [cameOff] has to be asked [OFF_AFTER_MS] from now, unless another reading comes. */
    fun onReading(onBody: Boolean, nowMs: Long): Boolean {
        if (onBody) {
            seenWorn = true
            worn = true
            offSinceMs = null
            return false
        }
        if (!seenWorn || !worn) return false
        if (offSinceMs == null) offSinceMs = nowMs
        return true
    }

    /** True once, when the watch has been off for long enough. */
    fun cameOff(nowMs: Long): Boolean {
        val since = offSinceMs ?: return false
        if (!worn || nowMs - since < OFF_AFTER_MS) return false
        worn = false
        return true
    }

    companion object {
        const val OFF_AFTER_MS = 5_000L
    }
}

/**
 * Whether the watch is on a wrist, for as long as `WatchMusicService` lives.
 *
 * The sensor reports changes only and needs no permission, and the system keeps it on for its own
 * lock screen, so listening too costs next to nothing. Everything but the two calls in
 * [SensorCalls] runs on the main thread.
 */
internal object Wrist {
    private var listening: Listening? = null

    /** Also true on a watch that cannot tell. */
    val worn: Boolean get() = listening?.state?.worn ?: true

    /** Only true when the sensor feels the wrist. */
    val surelyWorn: Boolean get() = listening?.state?.let { it.worn && it.seenWorn } ?: false

    /** [onChange] hears of every change of [worn]. */
    fun start(context: Context, onChange: (worn: Boolean) -> Unit) {
        stop()
        listening = Listening(context, onChange).also { it.start() }
    }

    fun stop() {
        listening?.stop()
        listening = null
    }

    /** What the sensor calls. Debug builds use it to take the watch off without a hand. */
    fun onReading(onBody: Boolean) {
        listening?.onReading(onBody) ?: Timber.d("Wrist: nothing is listening")
    }

    private class Listening(
            context: Context,
            private val onChange: (worn: Boolean) -> Unit
    ) : SensorEventListener {
        val state = WristState()
        private val sensors = context.getSystemService(SensorManager::class.java)
        private val handler = Handler(Looper.getMainLooper())

        /** The handler's clock stands still while the watch sleeps, which one just put down does. */
        private val awake = context.getSystemService(PowerManager::class.java)
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "svartifoss:wrist")
                ?.apply { setReferenceCounted(false) }

        private val check = Runnable {
            if (state.cameOff(SystemClock.elapsedRealtime())) {
                Timber.i("Wrist: the watch was taken off")
                onChange(false)
            }
        }

        fun start() = SensorCalls.post {
            try {
                // The default one of this type is the variant that wakes the watch.
                val sensor = sensors?.getDefaultSensor(Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT)
                if (sensor == null) {
                    Timber.i("Wrist: this watch cannot tell whether it is worn")
                } else if (!sensors.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)) {
                    Timber.w("Wrist: the watch refused the listener")
                }
            } catch (e: RuntimeException) {
                Timber.w(e, "Wrist: could not listen to the sensor")
            }
        }

        fun stop() {
            SensorCalls.post { sensors?.unregisterListener(this) }
            handler.removeCallbacks(check)
        }

        fun onReading(onBody: Boolean) {
            val before = state.worn
            handler.removeCallbacks(check)
            if (state.onReading(onBody, SystemClock.elapsedRealtime())) {
                awake?.acquire(WristState.OFF_AFTER_MS + SEND_AWAKE_MS)
                handler.postDelayed(check, WristState.OFF_AFTER_MS)
            }
            if (state.worn && !before) {
                Timber.i("Wrist: the watch is worn again")
                onChange(true)
            }
        }

        override fun onSensorChanged(event: SensorEvent) {
            // What was on its way when the listener was stopped.
            if (listening !== this) return
            val onBody = event.values[0] >= 0.5f
            Timber.d("Wrist: the sensor says %s", if (onBody) "on" else "off")
            onReading(onBody)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    /** How much longer the watch stays awake, for the message to the phone. */
    private const val SEND_AWAKE_MS = 5_000L
}
