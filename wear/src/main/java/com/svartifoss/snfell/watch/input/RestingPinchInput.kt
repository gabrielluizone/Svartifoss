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
 * Feeds [RestingPinchDetector] while the screen is off.
 *
 * It needs the wake-up variant of the accelerometer: the ordinary one says nothing once the
 * processor sleeps. The samples are collected in the sensor and handed over in batches, so that
 * the processor can sleep in between.
 */
internal class RestingPinchInput private constructor(
        private val manager: SensorManager,
        private val onPinch: () -> Unit
) : SensorEventListener, PinchRegistration {
    private val detector = RestingPinchDetector()
    private var active = true

    override fun onSensorChanged(event: SensorEvent) {
        if (!active || event.values.size < 3) return
        if (detector.add(event.timestamp, event.values[0].toDouble(), event.values[1].toDouble(),
                        event.values[2].toDouble())) onPinch()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun unregister() {
        active = false
        manager.unregisterListener(this)
    }

    companion object {
        /** About 50 Hz, the most the test watch delivers. */
        private const val PERIOD_US = 20_000

        private fun sensor(context: Context): Pair<SensorManager, Sensor>? {
            val manager = context.getSystemService(SensorManager::class.java) ?: return null
            val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER, true) ?: return null
            return manager to sensor
        }

        fun isAvailable(context: Context): Boolean = try {
            sensor(context) != null
        } catch (e: RuntimeException) {
            Timber.w(e, "Double pinch: could not look for the wake-up accelerometer")
            false
        }

        fun register(context: Context, onPinch: () -> Unit): PinchRegistration? {
            val (manager, sensor) = sensor(context) ?: return null
            val input = RestingPinchInput(manager, onPinch)
            val batchUs = (RestingPinchDetector.BATCH_MS * 1_000).toInt()
            if (manager.registerListener(input, sensor, PERIOD_US, batchUs,
                            Handler(Looper.getMainLooper()))) return input
            input.unregister()
            return null
        }
    }
}
