package com.svartifoss.snfell.watch.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import com.svartifoss.snfell.common.RestingPinchDetector
import timber.log.Timber

/**
 * One motion sensor, for the detectors that need no other.
 *
 * With the screen off it takes the wake-up variant: the ordinary one says nothing once the
 * processor sleeps. The samples are then collected in the sensor and handed over in batches, so
 * that the processor can sleep in between.
 */
internal class BatchedMotionInput private constructor(
        private val manager: SensorManager,
        private val onSample: (Long, Double, Double, Double) -> Unit
) : SensorEventListener, PinchRegistration {
    private var active = true

    override fun onSensorChanged(event: SensorEvent) {
        if (!active || event.values.size < 3) return
        onSample(event.timestamp, event.values[0].toDouble(), event.values[1].toDouble(),
                event.values[2].toDouble())
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun unregister() {
        active = false
        manager.unregisterListener(this)
    }

    companion object {
        /** About 50 Hz, the most the test watch delivers. */
        private const val PERIOD_US = 20_000

        fun canWake(context: Context): Boolean = try {
            context.getSystemService(SensorManager::class.java)
                    ?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER, true) != null
        } catch (e: RuntimeException) {
            Timber.w(e, "Double pinch: could not look for the wake-up accelerometer")
            false
        }

        fun register(context: Context, gyroscope: Boolean, screenOff: Boolean,
                     onSample: (Long, Double, Double, Double) -> Unit): PinchRegistration? {
            val manager = context.getSystemService(SensorManager::class.java) ?: return null
            val type = if (gyroscope) Sensor.TYPE_GYROSCOPE else Sensor.TYPE_ACCELEROMETER
            val waking = if (screenOff) manager.getDefaultSensor(type, true) else null
            val sensor = waking ?: manager.getDefaultSensor(type) ?: return null
            val batchUs = if (waking == null) 0 else (RestingPinchDetector.BATCH_MS * 1_000).toInt()
            val input = BatchedMotionInput(manager, onSample)
            if (manager.registerListener(input, sensor, PERIOD_US, batchUs,
                            Handler(Looper.getMainLooper()))) return input
            input.unregister()
            return null
        }
    }
}
