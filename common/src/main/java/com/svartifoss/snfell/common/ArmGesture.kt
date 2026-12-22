package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * The second hand gesture: a movement of the whole arm, chosen by the user, with an action of its
 * own beside the one of [DoublePinchGesture]. The two do not get in each other's way, because a
 * pinch only counts on an arm that keeps still.
 */
enum class ArmGesture(val value: String) {
    /** Turn the wrist to and fro, like a door handle. */
    TWIST_TWICE("twist2"),
    TWIST_THREE_TIMES("twist3"),

    /** Strike the air twice, like hitting a nail. */
    HAMMER_TWICE("hammer2");

    /** Each gesture reads one sensor: the turning of the forearm, or the blows. */
    val usesGyroscope: Boolean get() = this != HAMMER_TWICE

    fun detector(sensitivity: ArmSensitivity = ArmSensitivity.NORMAL): ArmGestureDetector = when (this) {
        TWIST_TWICE -> TwistDetector(strokes = 4, minTurn = sensitivity.minTurn)
        // Three times to and fro is six strokes, and the first or the last can be a weak one.
        TWIST_THREE_TIMES -> TwistDetector(strokes = 5, minTurn = sensitivity.minTurn)
        HAMMER_TWICE -> HammerDetector(minBlow = sensitivity.minBlow)
    }

    companion object {
        /** Follows [DoublePinchGesture.DOUBLE_PINCH]. */
        const val BUTTON_CODE = 16

        fun buttonInfo() = ButtonInfo(false, BUTTON_CODE, GESTURE_SINGLE_TAP)

        fun parse(value: String?): ArmGesture = entries.firstOrNull { it.value == value } ?: TWIST_TWICE
    }
}

/**
 * How strong the movement has to be. Only the strength changes: a gentle twist and a hard one have
 * the same rhythm, and the rhythm is what tells either from ordinary movement.
 */
enum class ArmSensitivity(
        val value: String,
        /** rad/s that a turn of the forearm has to reach. */
        internal val minTurn: Double,
        /** m/s², with gravity, that a blow has to reach. */
        internal val minBlow: Double
) {
    LOW("low", 12.0, 40.0),
    NORMAL("normal", 9.0, 35.0),
    HIGH("high", 6.0, 28.0);

    companion object {
        fun parse(value: String?): ArmSensitivity = entries.firstOrNull { it.value == value } ?: NORMAL
    }
}

/** Reads one motion sensor. The numbers come from one wrist, see `docs/ticwatch-double-pinch.md`. */
interface ArmGestureDetector {
    /** True once for each gesture. The times are the samples' own, which may arrive in batches. */
    fun add(timestampNanos: Long, x: Double, y: Double, z: Double): Boolean
}

/**
 * Quick turns of the forearm in alternating directions. Its axis is the watch's x axis on either
 * arm, only with the other sign. Raising the arm turns it as fast, but once and not to and fro.
 */
internal class TwistDetector(private val strokes: Int, private val minTurn: Double) : ArmGestureDetector {
    private var direction = 0.0
    private var count = 0
    private var strokeAt = 0L
    private var lastSample = 0L

    override fun add(timestampNanos: Long, x: Double, y: Double, z: Double): Boolean {
        if (timestampNanos - lastSample > MAX_SAMPLE_GAP_NANOS || timestampNanos <= lastSample) count = 0
        lastSample = timestampNanos
        if (abs(x) < minTurn) return false
        val running = count > 0 && timestampNanos - strokeAt <= MAX_PAUSE_NANOS
        if (running && sign(x) == direction) return false
        count = if (running) count + 1 else 1
        direction = sign(x)
        strokeAt = timestampNanos
        // Turning on past the last stroke is still the same gesture: the count only starts again
        // after a pause.
        return count == strokes
    }

    private companion object {
        const val MAX_PAUSE_NANOS = 450_000_000L
    }
}

/** Two hard blows and no third. One alone is a bumped arm, and more of them are clapping. */
internal class HammerDetector(private val minBlow: Double) : ArmGestureDetector {
    private var striking = false
    private var blows = 0
    private var blowAt = 0L
    private var gapFits = false
    private var lastSample = 0L

    override fun add(timestampNanos: Long, x: Double, y: Double, z: Double): Boolean {
        if (timestampNanos - lastSample > MAX_SAMPLE_GAP_NANOS || timestampNanos <= lastSample) {
            blows = 0
            striking = false
        }
        lastSample = timestampNanos
        val force = sqrt(x * x + y * y + z * z)
        val sinceBlow = timestampNanos - blowAt
        if (striking) {
            if (force < RELEASED) striking = false
        } else if (force >= minBlow) {
            striking = true
            // Swinging and stopping the arm are often two peaks of one blow.
            if (blows > 0 && sinceBlow < SAME_BLOW_NANOS) return false
            gapFits = blows == 1 && sinceBlow in MIN_GAP_NANOS..MAX_GAP_NANOS
            blows++
            blowAt = timestampNanos
            return false
        }
        if (blows == 0 || sinceBlow < QUIET_NANOS) return false
        if (blows == 1 && sinceBlow <= MAX_GAP_NANOS) return false
        val struckTwice = blows == 2 && gapFits
        blows = 0
        return struckTwice
    }

    private companion object {
        /** m/s², with gravity. */
        const val RELEASED = 20.0
        const val SAME_BLOW_NANOS = 250_000_000L
        const val MIN_GAP_NANOS = 280_000_000L
        const val MAX_GAP_NANOS = 700_000_000L
        const val QUIET_NANOS = 500_000_000L
    }
}
