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
import com.svartifoss.snfell.common.VolumeLevels
import com.svartifoss.snfell.watch.communication.WatchInfoSender

/**
 * The crown on the player and on the volume screen: how far it moves the volume when it goes by the
 * output's own levels, and its ticks, per [MiscPreferences.WEAR_VOLUME_HAPTICS].
 */
class VolumeCrownFeedback(private val view: View, private val prefs: SharedPreferences) {

    private val vibrator = view.context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    private var lastLimitBuzzUptime = 0L
    private val steps = CrownVolumeSteps()

    /**
     * Where a crown event of [delta] takes the volume, which has [levels] of them and stands at
     * [before]. Null while the crown has not moved far enough for the next one.
     */
    fun stepped(before: Float, delta: Float, levels: Int, timeMs: Long): Float? {
        val by = steps.turned(delta, CrownSensitivity.multiplier(prefs), CrownSensitivity.deadzone(prefs),
                timeMs, WatchInfoSender.hasDiscreteRotaryInput())
        if (by == 0) return null
        val after = VolumeLevels.stepped(before, by, levels)
        answer(before, after, by.toFloat()) { it.ticksAtLevel(before, after) }
        return after
    }

    /**
     * The crown asked for [requested] more and took the level from [before] to [after].
     *
     * Goes through the view's haptic channel first: the platform's CLOCK_TICK is tuned by the
     * device vendor to feel like a detent, which a raw vibration of the same length never does. The
     * motor is the fallback for a watch whose haptics are switched off at the system level.
     */
    fun turned(before: Float, after: Float, requested: Float) =
            answer(before, after, requested) { it.ticksBetween(before, after) }

    private fun answer(before: Float, after: Float, requested: Float, ticks: (VolumeHaptics) -> Boolean) {
        val haptics = VolumeHaptics.fromPref(
                Preferences.getString(prefs, MiscPreferences.WEAR_VOLUME_HAPTICS))
        if (haptics == VolumeHaptics.OFF) return
        if (!Preferences.getBoolean(prefs, MiscPreferences.HAPTIC_FEEDBACK)) return

        if (ticks(haptics)) {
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
