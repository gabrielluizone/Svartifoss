package com.svartifoss.snfell.watch.input

import android.content.SharedPreferences
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.AppearanceNumericRanges
import com.svartifoss.snfell.common.MiscPreferences

/**
 * The user's crown sensitivity and deadzone, read the same way by every screen the crown adjusts.
 *
 * The volume and progress screens used the player's base scale without either setting, so with
 * the default sensitivity of 40 they moved about two and a half times faster than the player's
 * own overlays, and a lowered sensitivity changed nothing exactly where precision matters.
 */
object CrownSensitivity {
    /** Base step per scaled crown pixel, before the sensitivity multiplier. */
    const val BASE_SCALE = 0.0011f

    fun multiplier(preferences: SharedPreferences): Float =
            Preferences.getInt(preferences, MiscPreferences.ROTATING_CROWN_SENSITIVITY) / 100f

    fun deadzone(preferences: SharedPreferences): Float =
            AppearanceNumericRanges.clamp(
                    MiscPreferences.ROTARY_DEADZONE.key,
                    Preferences.getInt(preferences, MiscPreferences.ROTARY_DEADZONE)).toFloat()

    /** The change one crown event makes, or 0 for a nudge inside the deadzone. */
    fun scaled(delta: Float, preferences: SharedPreferences): Float {
        if (kotlin.math.abs(delta) < deadzone(preferences)) return 0f
        return delta * BASE_SCALE * multiplier(preferences)
    }
}
