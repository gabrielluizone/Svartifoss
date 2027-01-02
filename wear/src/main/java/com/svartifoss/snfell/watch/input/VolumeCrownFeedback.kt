package com.svartifoss.snfell.watch.input

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.View
import com.matejdro.wearutils.miscutils.VibratorCompat
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.VolumeHaptics
import com.svartifoss.snfell.watch.communication.WatchInfoSender

/**
 * Ticks while the crown moves the volume, per [MiscPreferences.WEAR_VOLUME_HAPTICS]: on the player
 * and on the volume screen, which turned the same crown in silence.
 */
class VolumeCrownFeedback(private val view: View, private val prefs: SharedPreferences) {

    private val vibrator = view.context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    private var lastLimitBuzzUptime = 0L
    private val steps = CrownVolumeSteps()

    fun requestStep(before: Float, delta: Float, sensitivity: Float, timeMs: Long): Boolean {
        if (!steps.accept(delta, sensitivity, timeMs, WatchInfoSender.hasDiscreteRotaryInput())) return false
        steps.awaitConfirmation(before)
        if (delta > 0f && before >= 1f || delta < 0f && before <= 0f) turned(before, before, delta)
        return true
    }

    fun confirmed(volume: Float) {
        val before = steps.confirm(volume, SystemClock.uptimeMillis()) ?: return
        turned(before, volume, volume - before)
    }

    /**
     * The crown asked for [requested] more and took the level from [before] to [after].
     *
     * Goes through the view's haptic channel first: the platform's CLOCK_TICK is tuned by the
     * device vendor to feel like a detent, which a raw vibration of the same length never does. The
     * motor is the fallback for a watch whose haptics are switched off at the system level.
     */
    fun turned(before: Float, after: Float, requested: Float) {
        val haptics = VolumeHaptics.fromPref(
                Preferences.getString(prefs, MiscPreferences.WEAR_VOLUME_HAPTICS))
        if (haptics == VolumeHaptics.OFF) return
        if (!Preferences.getBoolean(prefs, MiscPreferences.HAPTIC_FEEDBACK)) return

        if (haptics.ticksBetween(before, after)) {
            if (!view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)) {
                VibratorCompat.vibrate(vibrator, 12)
            }
            return
        }
        if (haptics.hitsLimit(before, after, requested)) {
            val now = SystemClock.uptimeMillis()
            if (now - lastLimitBuzzUptime >= VolumeHaptics.LIMIT_REPEAT_MS) {
                lastLimitBuzzUptime = now
                VibratorCompat.vibrate(vibrator, 35)
            }
        }
    }
}
