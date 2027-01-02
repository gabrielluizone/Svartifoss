package com.svartifoss.snfell.watch.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import com.svartifoss.snfell.common.PinchMotionSample
import timber.log.Timber

/** Reads both motion sensors as one stream, for the calibration and the calibrated detector. */
internal class PinchMotionInput private constructor(
        private val manager: SensorManager,
        private val onSample: (PinchMotionSample) -> Unit
) : SensorEventListener {
    @Volatile private var active = true
    private var gyroTimestamp = 0L
    private var gx = 0.0
    private var gy = 0.0
    private var gz = 0.0

    override fun onSensorChanged(event: SensorEvent) {
        if (!active || event.values.size < 3) return
        if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
            gyroTimestamp = event.timestamp
            gx = event.values[0].toDouble()
            gy = event.values[1].toDouble()
            gz = event.values[2].toDouble()
        } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            // Never interpret missing/stale gyro data as a still wrist. The detector sees the hole
            // in the stream and starts again by itself.
            if (gyroTimestamp == 0L || kotlin.math.abs(event.timestamp - gyroTimestamp) > 100_000_000L) {
                return
            }
            onSample(PinchMotionSample(event.timestamp, event.values[0].toDouble(),
                    event.values[1].toDouble(), event.values[2].toDouble(), gx, gy, gz))
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun unregister() {
        active = false
        SensorCalls.post { manager.unregisterListener(this) }
    }

    /** On the thread of [SensorCalls]. */
    private fun listen(gyro: Sensor, accel: Sensor) {
        if (!active) return
        val handler = Handler(Looper.getMainLooper())
        try {
            // Around 50 Hz on Pro 5; no high-rate permission and no background service.
            if (manager.registerListener(this, gyro, 20_000, handler) &&
                    manager.registerListener(this, accel, 20_000, handler)) return
            Timber.w("Double pinch: the watch refused the motion sensors")
        } catch (e: RuntimeException) {
            Timber.w(e, "Double pinch: IMU registration failed")
        }
        // One without the other is no use to anybody.
        active = false
        manager.unregisterListener(this)
    }

    companion object {
        fun isAvailable(context: Context): Boolean {
            val manager = context.getSystemService(SensorManager::class.java) ?: return false
            return manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                    manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
        }

        /** Null on a watch without the sensors. Sensors that refuse are only silent. */
        fun register(context: Context, onSample: (PinchMotionSample) -> Unit): PinchMotionInput? {
            val manager = context.getSystemService(SensorManager::class.java) ?: return null
            val accel = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return null
            val gyro = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return null
            return PinchMotionInput(manager, onSample)
                    .also { SensorCalls.post { it.listen(gyro, accel) } }
        }
    }
}
