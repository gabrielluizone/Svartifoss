package com.svartifoss.snfell.watch.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import timber.log.Timber

/**
 * Subscription to Mobvoi's own pinch detector, validated on the TicWatch Pro 5. It reports whole
 * gestures; nothing here looks at the wrist's motion. When to listen is up to the caller.
 */
internal class MobvoiPinchInput private constructor(
    private val manager: SensorManager,
    private val sensor: Sensor,
    private val eventFilter: MobvoiPinchEventFilter,
    private val onDoublePinch: () -> Unit
) : PinchRegistration {
    @Volatile private var active = true
    /** Set just before registering, so the activation replay can be told apart - see
     *  [MobvoiPinchEventFilter.acceptLive]. */
    @Volatile private var registeredNanos = SystemClock.elapsedRealtimeNanos()

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (!active) {
                Timber.d("Double pinch: ignoring queued Mobvoi event after unregister")
                return
            }
            val now = SystemClock.elapsedRealtimeNanos()
            val accepted = eventFilter.acceptLive(event.timestamp, event.values, registeredNanos, now)
            // The two times are what tells a replay from a pinch, and a late delivery from both.
            Timber.i("Double pinch: Mobvoi value %s %s, %d ms old, %d ms after registering",
                    event.values.contentToString(), if (accepted) "received" else "ignored",
                    (now - event.timestamp) / 1_000_000, (now - registeredNanos) / 1_000_000)
            if (!accepted) return
            onDoublePinch()
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    override fun unregister() {
        if (!active) return
        // Already queued callbacks must lose permission to execute before the framework detaches.
        active = false
        SensorCalls.post {
            try {
                manager.unregisterListener(listener, sensor)
                Timber.d("Double pinch: Mobvoi listener unregistered")
            } catch (e: RuntimeException) {
                Timber.w(e, "Double pinch: could not unregister Mobvoi listener")
            }
        }
    }

    /** On the thread of [SensorCalls]. */
    private fun listen() {
        if (!active) return
        val listening = try {
            registeredNanos = SystemClock.elapsedRealtimeNanos()
            // Match the tested delivery rate; this does not change firmware sensitivity.
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST,
                    Handler(Looper.getMainLooper()))
        } catch (e: RuntimeException) {
            Timber.w(e, "Double pinch: could not register Mobvoi listener")
            return
        }
        if (listening) {
            Timber.i("Double pinch: listening to Mobvoi sensor %s (type %d, wakeup %s)",
                    sensor.name, sensor.type, sensor.isWakeUpSensor)
        } else {
            Timber.w("Double pinch: Mobvoi listener registration rejected for %s", sensor.name)
        }
    }

    companion object {
        private const val SENSOR_TYPE_MOBVOI_PINCH = 33171134
        private const val SENSOR_STRING_TYPE_MOBVOI_PINCH = "mobvoi_pinch"

        fun isAvailable(context: Context): Boolean {
            val manager = context.getSystemService(SensorManager::class.java) ?: return false
            return findSensor(manager, wakeUp = false) != null
        }

        private fun findSensor(manager: SensorManager, wakeUp: Boolean): Sensor? {
            val sensors = manager.getSensorList(Sensor.TYPE_ALL).filter { sensor ->
                sensor.vendor.equals("mobvoi", ignoreCase = true) &&
                        (sensor.type == SENSOR_TYPE_MOBVOI_PINCH ||
                                sensor.stringType == SENSOR_STRING_TYPE_MOBVOI_PINCH)
            }
            // Both variants reported the same physical gestures on the test watch. Subscribing
            // to both would duplicate commands.
            return sensors.firstOrNull { it.isWakeUpSensor == wakeUp } ?: sensors.firstOrNull()
        }

        /** Null on a watch without the sensor. A sensor that refuses is only silent. */
        fun register(
            context: Context,
            eventFilter: MobvoiPinchEventFilter,
            wakeUp: Boolean,
            onDoublePinch: () -> Unit
        ): MobvoiPinchInput? {
            val manager = context.getSystemService(SensorManager::class.java) ?: return null
            val sensor = findSensor(manager, wakeUp) ?: return null
            return MobvoiPinchInput(manager, sensor, eventFilter, onDoublePinch)
                    .also { SensorCalls.post(it::listen) }
        }
    }
}
