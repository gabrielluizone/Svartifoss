package com.svartifoss.snfell.watch.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import timber.log.Timber
import kotlin.math.acos
import kotlin.math.sqrt

/**
 * Says when an arm has lain still for so long that its owner is probably asleep.
 *
 * Sleep research tells sleep from wakefulness on a wrist by the arm's angle: awake, it hardly ever
 * keeps the same one for minutes on end. The arm counts as still while its direction to the ground
 * stays within [MAX_TURN_DEGREES] of where it was, averaged over [EPOCH_MS], and it does not
 * tremble the way a typing hand does. Somebody awake can lie just as still, for example with a
 * film, so the answer is a guess, and the music only fades: any movement in that minute takes it
 * back.
 */
internal class StillArm(private val stillForMs: Long) {
    enum class Verdict { ASLEEP, AWAKE }

    /** Whether the arm is watched for the movement that takes the last [Verdict.ASLEEP] back. */
    var doubting = false
        private set

    private var epochStartMs = NONE
    private var lastMs = NONE
    private var count = 0
    private val sum = DoubleArray(3)
    private var squares = 0.0

    /** The direction to the ground the arm has kept since [sinceMs]. */
    private var resting: DoubleArray? = null
    private var sinceMs = 0L

    /** One sample of the accelerometer in m/s². Returns a verdict when it changes. */
    fun onSample(timeMs: Long, x: Double, y: Double, z: Double): Verdict? {
        if (lastMs != NONE && (timeMs < lastMs || timeMs - lastMs > MAX_GAP_MS)) {
            // Nobody knows what the arm did meanwhile.
            epochStartMs = NONE
            if (!doubting) resting = null
        }
        lastMs = timeMs
        if (epochStartMs == NONE) startEpoch(timeMs)
        var verdict: Verdict? = null
        if (timeMs - epochStartMs >= if (doubting) DOUBTING_EPOCH_MS else EPOCH_MS) {
            verdict = endEpoch(timeMs)
            startEpoch(timeMs)
        }
        count++
        sum[0] += x
        sum[1] += y
        sum[2] += z
        squares += x * x + y * y + z * z
        return verdict
    }

    private fun startEpoch(timeMs: Long) {
        epochStartMs = timeMs
        count = 0
        sum.fill(0.0)
        squares = 0.0
    }

    private fun endEpoch(nowMs: Long): Verdict? {
        val mean = DoubleArray(3) { sum[it] / count }
        val length = sqrt(mean.sumOf { it * it })
        val tremble = sqrt((squares / count - length * length).coerceAtLeast(0.0))
        val before = resting
        val moved = before == null || tremble > MAX_TREMBLE || degreesBetween(before, mean) > MAX_TURN_DEGREES
        if (moved) {
            resting = mean
            sinceMs = nowMs
            if (!doubting) return null
            doubting = false
            return Verdict.AWAKE
        }
        if (doubting) {
            // Still playing after all that time: the phone kept the music on, so start over.
            if (nowMs - sinceMs >= DOUBT_MS) {
                doubting = false
                sinceMs = nowMs
            }
            return null
        }
        if (nowMs - sinceMs < stillForMs) return null
        doubting = true
        sinceMs = nowMs
        return Verdict.ASLEEP
    }

    companion object {
        const val EPOCH_MS = 5_000L
        const val MAX_TURN_DEGREES = 5.0

        /** The spread of the samples around their mean, in m/s². */
        const val MAX_TREMBLE = 0.25

        /** While the music fades a movement has to count at once. */
        const val DOUBTING_EPOCH_MS = 1_000L

        /** The minute the phone takes to fade, and the time the messages need. */
        const val DOUBT_MS = 75_000L
        const val MAX_GAP_MS = 30_000L
        private const val NONE = Long.MIN_VALUE

        /** The minutes stored in the setting, or 0 for off and for anything unknown. */
        fun minutesFrom(setting: String?): Int = setting?.toIntOrNull()?.takeIf { it in 1..120 } ?: 0

        private fun degreesBetween(a: DoubleArray, b: DoubleArray): Double {
            val lengths = sqrt(a.sumOf { it * it }) * sqrt(b.sumOf { it * it })
            if (lengths == 0.0) return 180.0
            val cosine = a.indices.sumOf { a[it] * b[it] } / lengths
            return Math.toDegrees(acos(cosine.coerceIn(-1.0, 1.0)))
        }
    }
}

/**
 * Feeds [StillArm] from the wake-up accelerometer, whose samples wait in the sensor for a minute
 * at a time so that the processor can sleep. [onChange] hears true when the wearer seems to have
 * fallen asleep and false when they moved right after. Main thread only.
 */
internal class FallingAsleep(
        context: Context,
        private val onChange: (asleep: Boolean) -> Unit
) : SensorEventListener {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val awake = context.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "svartifoss:asleep")
            ?.apply { setReferenceCounted(false) }
    private var minutes = 0
    private var arm: StillArm? = null
    private var reported = false
    private var reporting = false

    /** After the rest of the batch, which may hold the movement that takes the verdict back. */
    private val report = Runnable {
        reporting = false
        val now = arm?.doubting ?: return@Runnable
        if (now == reported) return@Runnable
        reported = now
        if (listen(quickly = now)) onChange(now) else stop()
    }

    /** Listens for an arm still for [minutes], or stops at 0. */
    fun watchFor(minutes: Int) {
        if (minutes == this.minutes) return
        stop()
        if (minutes == 0) return
        this.minutes = minutes
        arm = StillArm(minutes * 60_000L)
        if (listen(quickly = false)) Timber.d("Falling asleep: listening for %d min", minutes)
    }

    fun stop() {
        sensors?.unregisterListener(this)
        handler.removeCallbacks(report)
        minutes = 0
        arm = null
        reported = false
        reporting = false
    }

    private fun listen(quickly: Boolean): Boolean {
        val manager = sensors ?: return false
        manager.unregisterListener(this)
        return try {
            val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER, true)
            val listening = sensor != null && manager.registerListener(this, sensor, PERIOD_US,
                    if (quickly) QUICK_BATCH_US else BATCH_US, handler)
            if (!listening) Timber.w("Falling asleep: this watch cannot listen with its screen off")
            listening
        } catch (e: RuntimeException) {
            Timber.w(e, "Falling asleep: could not listen to the sensor")
            false
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val arm = arm ?: return
        if (event.values.size < 3) return
        arm.onSample(event.timestamp / 1_000_000L, event.values[0].toDouble(),
                event.values[1].toDouble(), event.values[2].toDouble())
        if (arm.doubting != reported && !reporting) {
            reporting = true
            awake?.acquire(AWAKE_MS)
            handler.postDelayed(report, REST_OF_BATCH_MS)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val PERIOD_US = 200_000
        const val BATCH_US = 60_000_000
        const val QUICK_BATCH_US = 1_000_000
        const val REST_OF_BATCH_MS = 500L
        const val AWAKE_MS = 5_000L
    }
}
