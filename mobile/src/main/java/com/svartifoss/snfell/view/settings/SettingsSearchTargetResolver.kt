package com.svartifoss.snfell.view.settings

import com.svartifoss.snfell.common.ExpressiveWindows
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.music.PlaybackNotificationPolicy

/**
 * Keeps Settings Search actionable when a result is disabled by another preference.
 *
 * The resolver never changes stored state. It points at the prerequisite row so users can decide
 * whether to enable the feature, matching the conditional routing used by Watch appearance.
 */
internal object SettingsSearchTargetResolver {

    data class Target(val key: String, val redirected: Boolean)

    /** What the app's accent is made of, while the system does not give it. */
    val OWN_ACCENT_ROWS = setOf(
            "dynamic_accent_color", "desaturated_color", "accent_follows_watch", "custom_accent_color")

    /** The parts of the look of the watch's lists, which count only while that look is on. */
    private val WINDOW_PARTS = ExpressiveWindows.PARTS.map { it.key }

    fun resolve(
            key: String,
            usesSystemColors: Boolean,
            expressive: Boolean = false,
            readString: (key: String, default: String) -> String,
            readBoolean: (key: String, default: Boolean) -> Boolean
    ): Target {
        val prerequisite = when {
            key in OWN_ACCENT_ROWS && expressive -> PhoneTheme.DESIGN_KEY
            key in OWN_ACCENT_ROWS && usesSystemColors -> PhoneTheme.SYSTEM_COLORS_KEY
            key == "update_include_prereleases" &&
                    !readBoolean("update_check_enabled", true) -> "update_check_enabled"
            (key == "desaturated_color" || key == "accent_follows_watch") &&
                    !readBoolean("dynamic_accent_color", true) -> "dynamic_accent_color"
            key == PlaybackNotificationPolicy.CLOSE_KEY &&
                    readString(PlaybackNotificationPolicy.DURATION_KEY, PlaybackNotificationPolicy.DEFAULT) ==
                    PlaybackNotificationPolicy.ALWAYS -> PlaybackNotificationPolicy.DURATION_KEY
            key == "notification_timeout" &&
                    !readBoolean("enable_notification_popup", false) ->
                "enable_notification_popup"
            key == "wear_volume_haptics" &&
                    !readBoolean("haptic_feedback", true) -> "haptic_feedback"
            key in WINDOW_PARTS &&
                    !readBoolean(MiscPreferences.WEAR_WINDOWS_EXPRESSIVE.key, false) ->
                MiscPreferences.WEAR_WINDOWS_EXPRESSIVE.key
            key == "auto_start_apps_blacklist" &&
                    readString("auto_start_mode", "OFF") == "OFF" -> "auto_start_mode"
            else -> null
        }
        return Target(prerequisite ?: key, prerequisite != null)
    }
}
