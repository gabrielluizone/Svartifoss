package com.svartifoss.snfell.watch.input

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.view.View
import androidx.preference.PreferenceManager
import com.google.wear.Sdk
import com.google.wear.input.GestureEvent
import com.google.wear.input.GestureInputManager
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.ArmSensitivity
import com.svartifoss.snfell.common.ExperimentalPinchDetector
import com.svartifoss.snfell.common.HandGestureAvailability
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PinchCalibration
import com.svartifoss.snfell.common.PinchDetector
import com.svartifoss.snfell.common.PinchDetectorSettings
import com.svartifoss.snfell.common.PinchMode
import com.svartifoss.snfell.common.PinchPreferences
import com.svartifoss.snfell.common.PinchRepeatDetector
import com.svartifoss.snfell.common.PinchScope
import com.svartifoss.snfell.common.RestingPinchDetector
import java.util.function.Consumer
import timber.log.Timber

/** A detector that is listening. */
internal interface PinchRegistration {
    fun unregister()

    /** Wear OS teaches its gesture to the wearer, and has to know when an app put it to use. */
    fun notifyConsumed() = Unit

    /** The watch was touched - see `PinchInteractionGuard`. */
    fun onUserInteraction() = Unit
}

/** What the phone's pinch settings say. */
internal data class PinchOptions(
        val mode: PinchMode,
        val scope: PinchScope,
        val armDown: Boolean,
        val armGesture: ArmGesture,
        val armSensitivity: ArmSensitivity,
        val calibration: PinchCalibration?,
        val settings: PinchDetectorSettings
) {
    companion object {
        fun read(prefs: SharedPreferences) = PinchOptions(
                PinchMode.parse(Preferences.getString(prefs, MiscPreferences.WEAR_HAND_GESTURE_MODE)),
                PinchScope.parse(Preferences.getString(prefs, MiscPreferences.WEAR_PINCH_SCOPE)),
                Preferences.getBoolean(prefs, MiscPreferences.WEAR_PINCH_ARM_DOWN),
                ArmGesture.parse(Preferences.getString(prefs, MiscPreferences.WEAR_ARM_GESTURE)),
                ArmSensitivity.parse(Preferences.getString(prefs, MiscPreferences.WEAR_ARM_SENSITIVITY)),
                PinchCalibration.decode(
                        Preferences.getString(prefs, MiscPreferences.WEAR_PINCH_CALIBRATION)),
                PinchPreferences.readSettings(prefs))

        fun read(context: Context) = read(PreferenceManager.getDefaultSharedPreferences(context))
    }
}

/** The detectors that can run here with the chosen options, and what the phone is told. */
internal data class PinchCapability(
        val detectors: Set<PinchDetector>,
        val availability: HandGestureAvailability
)

/**
 * The three ways a watch can notice a double pinch, each behind the same small interface.
 *
 * The watch's own detector is the public Wear OS gesture where the watch has it, and otherwise
 * Mobvoi's sensor. No type of the Wear SDK shows outside [Api36] and [Api36PointOne]: a watch
 * without the gesture feature of API 36.1 must never load them.
 */
internal object PinchInputs {
    private const val DOUBLE_PINCH_EXPERIENCE_ID = "svartifoss_double_pinch"

    // Kept for the life of the process: it remembers the last pinch across registrations. On disk
    // it would carry sensor times over a reboot, where they mean nothing.
    private val mobvoiEvents = MobvoiPinchEventFilter()

    fun capability(context: Context, options: PinchOptions = PinchOptions.read(context)): PinchCapability {
        val chosen = chosenDetectors(context, options)
        val more = buildSet {
            if (options.armDown && BatchedMotionInput.canWake(context)) add(PinchDetector.RESTING)
            // Every watch with the sensors can do this one, so it says nothing about the pinch.
            add(PinchDetector.ARM)
        }
        return chosen.copy(detectors = chosen.detectors + more)
    }

    private fun chosenDetectors(context: Context, options: PinchOptions): PinchCapability {
        // Chosen but not calibrated yet, or without the motion sensors, the calibrated detector
        // leaves the watch's own in place: choosing it must not switch off a gesture that worked.
        val calibrated = options.mode.usesCalibration && options.calibration != null &&
                hasMotionSensors(context)
        if (calibrated && options.mode == PinchMode.EXPERIMENTAL) {
            return PinchCapability(setOf(PinchDetector.MOTION), HandGestureAvailability.READY)
        }
        val own = ownDetector(context)
        return if (!calibrated) own else {
            PinchCapability(own.detectors + PinchDetector.MOTION, HandGestureAvailability.READY)
        }
    }

    /** What the watch brings itself. A probe that fails is UNKNOWN, not UNSUPPORTED. */
    fun ownDetector(context: Context): PinchCapability {
        var probeFailed = false
        try {
            if (Build.VERSION.SDK_INT >= 36 && Api36.hasGestureDetectionFeature()) {
                val state = Api36PointOne.availability(context)
                if (state != HandGestureAvailability.UNSUPPORTED) {
                    return PinchCapability(setOf(PinchDetector.WINDOW), state)
                }
            }
        } catch (e: Throwable) {
            probeFailed = true
            Timber.w(e, "Double pinch: could not read the Wear gesture capability")
        }
        try {
            if (MobvoiPinchInput.isAvailable(context)) {
                return PinchCapability(setOf(PinchDetector.SENSOR), HandGestureAvailability.READY)
            }
        } catch (e: RuntimeException) {
            probeFailed = true
            Timber.w(e, "Double pinch: could not read the Mobvoi gesture capability")
        }
        return PinchCapability(emptySet(), if (probeFailed) HandGestureAvailability.UNKNOWN
                else HandGestureAvailability.UNSUPPORTED)
    }

    private fun hasMotionSensors(context: Context): Boolean = try {
        PinchMotionInput.isAvailable(context)
    } catch (e: RuntimeException) {
        Timber.w(e, "Double pinch: could not look for the motion sensors")
        false
    }

    /** [wakeUp] asks for the variant that wakes a sleeping watch to report a pinch. */
    fun sensor(context: Context, wakeUp: Boolean, onPinch: () -> Unit): PinchRegistration? =
            MobvoiPinchInput.register(context, mobvoiEvents, wakeUp, onPinch)

    /** Delivers only while the window of [view] is in front; its window has to exist by now. */
    fun window(context: Context, view: View, onPinch: () -> Unit): PinchRegistration? =
            Api36PointOne.register(context, view, onPinch)

    fun motion(context: Context, calibration: PinchCalibration, settings: PinchDetectorSettings,
               onPinch: () -> Unit): PinchRegistration? {
        val detector = ExperimentalPinchDetector(calibration, settings)
        val input = PinchMotionInput.register(context) { if (detector.add(it)) onPinch() }
                ?: return null
        return object : PinchRegistration {
            override fun unregister() = input.unregister()

            // The touch may have left half a pair behind, and it must not complete one.
            override fun onUserInteraction() = detector.reset()
        }
    }

    /** Goes on while the screen is off, and wakes the watch twice a second to do it. */
    fun resting(context: Context, onPinch: () -> Unit): PinchRegistration? {
        val detector = RestingPinchDetector()
        return BatchedMotionInput.register(context, gyroscope = false, screenOff = true) { t, x, y, z ->
            if (detector.add(t, x, y, z)) onPinch()
        }
    }

    /** [screenOff] keeps it going with the screen off, at the same cost as [resting]. */
    fun arm(context: Context, gesture: ArmGesture, sensitivity: ArmSensitivity, screenOff: Boolean,
            onGesture: () -> Unit): PinchRegistration? {
        val detector = gesture.detector(sensitivity)
        return BatchedMotionInput.register(context, gesture.usesGyroscope, screenOff) { t, x, y, z ->
            if (detector.add(t, x, y, z)) onGesture()
        }
    }

    /** Hears the pinches that follow one just recognised. Meant to run for seconds. */
    fun repeats(context: Context, onPinch: () -> Unit): PinchRegistration? {
        val detector = PinchRepeatDetector()
        val input = PinchMotionInput.register(context) { if (detector.add(it)) onPinch() }
                ?: return null
        return object : PinchRegistration {
            override fun unregister() = input.unregister()
        }
    }

    /**
     * Tells when the gesture is turned on or off in the watch's own Settings. Nothing else does,
     * and turning it on is what the phone's Controls screen advises when it is off.
     */
    fun watchGestureSettings(context: Context, onChanged: () -> Unit): PinchRegistration? = try {
        Api36PointOne.watchEnabledActions(context, onChanged)
    } catch (e: Throwable) {
        Timber.w(e, "Double pinch: could not watch the watch's gesture settings")
        null
    }

    /** Safe to load on base API 36, where the feature check returns false. */
    private object Api36 {
        fun hasGestureDetectionFeature(): Boolean =
                Sdk.hasApiFeature(Sdk.FEATURE_WEAR_GESTURE_DETECTION)
    }

    /** Loaded only after [Api36] has confirmed the API 36.1 gesture feature. */
    private object Api36PointOne {
        fun availability(context: Context): HandGestureAvailability {
            val manager = Sdk.getWearManager(context, GestureInputManager::class.java)
            if (manager == null) {
                Timber.i("Double pinch: no GestureInputManager on this watch")
                return HandGestureAvailability.UNSUPPORTED
            }
            if (!manager.isActionSupported(GestureEvent.ACTION_PRIMARY)) {
                Timber.i("Double pinch: the primary action is not supported by this hardware")
                return HandGestureAvailability.UNSUPPORTED
            }
            // Listening to a gesture that is switched off is allowed. It reports nothing until
            // the wearer turns it on, and then it works without reopening anything.
            return if (manager.isActionEnabled(GestureEvent.ACTION_PRIMARY)) {
                HandGestureAvailability.READY
            } else {
                HandGestureAvailability.DISABLED
            }
        }

        fun register(context: Context, view: View, onPinch: () -> Unit): PinchRegistration? {
            val manager = Sdk.getWearManager(context, GestureInputManager::class.java)
                    ?: return null
            // addGestureEventListener refuses an action the watch does not have.
            if (!manager.isActionSupported(GestureEvent.ACTION_PRIMARY)) return null
            Timber.d("Double pinch: primary action maps to gesture %d",
                    manager.getGestureForAction(GestureEvent.ACTION_PRIMARY))

            var active = true
            val listener = Consumer<GestureEvent> { event ->
                if (active && event.action == GestureEvent.ACTION_PRIMARY) onPinch()
            }
            manager.addGestureEventListener(intArrayOf(GestureEvent.ACTION_PRIMARY), view,
                    context.mainExecutor, listener)

            return object : PinchRegistration {
                override fun unregister() {
                    active = false
                    manager.removeGestureEventListener(listener)
                }

                override fun notifyConsumed() = manager.notifyGestureConsumed(
                        DOUBLE_PINCH_EXPERIENCE_ID, GestureEvent.ACTION_PRIMARY)
            }
        }

        fun watchEnabledActions(context: Context, onChanged: () -> Unit): PinchRegistration? {
            val manager = Sdk.getWearManager(context, GestureInputManager::class.java)
                    ?: return null
            val listener = Consumer<MutableSet<Int>> { onChanged() }
            manager.addEnabledActionsChangeListener(context.mainExecutor, listener)
            return object : PinchRegistration {
                override fun unregister() = manager.removeEnabledActionsChangeListener(listener)
            }
        }
    }
}
