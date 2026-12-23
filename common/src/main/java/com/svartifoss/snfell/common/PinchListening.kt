package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.buttonconfig.ButtonInfo

/** Where a double pinch runs its action, chosen on the phone. */
enum class PinchScope(val value: String) {
    /** Only over the open player. */
    PLAYER("player"),

    /** On whatever the watch is showing, its watch face included. */
    SCREEN("screen"),

    /** With the screen off too. */
    ALWAYS("always");

    companion object {
        fun parse(value: String?): PinchScope = entries.firstOrNull { it.value == value } ?: SCREEN
    }
}

/** Which detectors the user wants. */
enum class PinchMode(val value: String) {
    NATIVE("native"),
    EXPERIMENTAL("experimental"),

    /** Both at once: whichever recognises the pinch first. */
    COMBINED("combined");

    val usesCalibration: Boolean get() = this != NATIVE

    companion object {
        fun parse(value: String?): PinchMode = entries.firstOrNull { it.value == value } ?: NATIVE
    }
}

/** A way for the watch to notice a double pinch. Each can only see part of the time. */
enum class PinchDetector {
    /** A sensor of the watch itself, which works whatever is on screen. */
    SENSOR,

    /** Wear OS's own gesture, delivered only to the app's window in front. */
    WINDOW,

    /**
     * Our own detector on the motion sensors. Outside the app's screens nothing tells it that the
     * watch is being touched, and a finger on the glass shakes the wrist the way a pinch does.
     */
    MOTION,

    /**
     * [RestingPinchDetector], for a dark screen and an arm that hangs down. It is an option of its
     * own, because it is the one that costs battery all the time the screen is off.
     */
    RESTING,

    /** Not a pinch at all: the movement of the second gesture, [ArmGesture]. */
    ARM;

    /** The control whose action a report of this detector runs. */
    val button: ButtonInfo get() = if (this == ARM) ArmGesture.buttonInfo() else DoublePinchGesture.buttonInfo()
}

/** What the watch is showing, as far as this app can tell. */
data class PinchSurroundings(
        /** On and in use; an always-on display is not. */
        val screenOn: Boolean,
        val front: Front,
        /** False while the watch lies somewhere or is being carried, which moves it too. */
        val worn: Boolean = true
) {
    enum class Front {
        /** Another app, the watch face, or nothing. */
        ELSEWHERE,
        PLAYER,
        /** The queue, the menu, the lyrics and so on. */
        OTHER_SCREEN,
        /** The guided calibration, which must never run an action. */
        CALIBRATION
    }

    /** Whether one of the app's own screens is in front and in use. */
    internal val inApp: Boolean
        get() = screenOn && (front == Front.PLAYER || front == Front.OTHER_SCREEN)
}

/**
 * When each detector listens, and when what it reports counts.
 *
 * Two questions on purpose. Each registration restarts the recognition inside the watch, so a
 * sensor switched on at the moment the player appears probably misses the pinch the wrist was
 * raised for. It therefore stays on while the screen is on, and the scope is asked per pinch.
 */
object PinchListening {
    /** [armDown]: the user also wants the gestures with the screen off and the arm down. */
    fun listens(detector: PinchDetector, scope: PinchScope, around: PinchSurroundings,
                armDown: Boolean): Boolean {
        if (!around.worn || around.front == PinchSurroundings.Front.CALIBRATION) return false
        return when (detector) {
            PinchDetector.SENSOR -> around.screenOn || scope == PinchScope.ALWAYS
            PinchDetector.WINDOW, PinchDetector.MOTION, PinchDetector.RESTING ->
                counts(detector, scope, around, armDown)
            // Like the sensor: raising the arm for it must not find it only just switched on.
            PinchDetector.ARM -> around.screenOn || armDown
        }
    }

    fun counts(detector: PinchDetector, scope: PinchScope, around: PinchSurroundings,
               armDown: Boolean): Boolean {
        if (!around.worn || around.front == PinchSurroundings.Front.CALIBRATION) return false
        // Whoever switched it on asked for exactly this, wherever the pinch works otherwise.
        if (detector == PinchDetector.RESTING) return armDown && !around.screenOn
        if (detector == PinchDetector.ARM && !around.screenOn) return armDown
        if (scope == PinchScope.PLAYER) {
            return around.inApp && around.front == PinchSurroundings.Front.PLAYER
        }
        return when (detector) {
            PinchDetector.SENSOR -> around.screenOn || scope == PinchScope.ALWAYS
            PinchDetector.WINDOW, PinchDetector.MOTION -> around.inApp
            PinchDetector.ARM -> true
            PinchDetector.RESTING -> false
        }
    }
}

/**
 * Turning the screen on is what people do with a raised arm or with the other hand, and the
 * watch's own detector has taken that for a pinch (0.65 s after the screen came on). A pinch made
 * on purpose needs longer: the quickest of a recorded wrist came 1.2 s after the arm was up.
 */
object PinchScreenOnGuard {
    const val QUIET_AFTER_SCREEN_ON_MS = 1_000L

    fun allows(nowMs: Long, screenOnSinceMs: Long?): Boolean =
            screenOnSinceMs == null || nowMs - screenOnSinceMs >= QUIET_AFTER_SCREEN_ON_MS
}

/** With two detectors on, the slower one reports the same pinch again a moment later. */
class PinchMerger {
    private var last: PinchDetector? = null
    private var lastMs = 0L

    fun accept(detector: PinchDetector, nowMs: Long): Boolean {
        val previous = last
        val same = if (previous == PinchDetector.RESTING || detector == PinchDetector.RESTING) {
            SAME_PINCH_BATCHED_MS
        } else SAME_PINCH_MS
        if (previous != null && previous != detector && nowMs - lastMs < same) return false
        last = detector
        lastMs = nowMs
        return true
    }

    companion object {
        /** The calibrated detector waits up to 350 ms, and the watch's own takes its time too. */
        const val SAME_PINCH_MS = 900L

        /** Longer for the detector whose samples also wait to be handed over in batches. */
        const val SAME_PINCH_BATCHED_MS = SAME_PINCH_MS + RestingPinchDetector.BATCH_MS
    }
}
