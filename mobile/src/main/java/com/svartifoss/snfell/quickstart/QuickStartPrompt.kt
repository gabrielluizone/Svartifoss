package com.svartifoss.snfell.quickstart

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.common.MiscPreferences
import timber.log.Timber

/** Decides the first screen before the launcher creates any of its normal UI.
 * The marker is phone-local and does not travel in the watch preference snapshot. */
object QuickStartPrompt {

    private const val PREFS = "quick_start"
    private const val KEY_SEEN = "seen"

    /**
     * Check the same setting as GlobalActionConfig before it imports the shipped defaults.
     * Clearing data leaves the package dates intact. Persist the pending welcome even if a
     * background service starts the process first and the user opens the app much later.
     */
    fun beforeDefaults(context: Context) {
        if (PreferenceManager.getDefaultSharedPreferences(context)
                        .contains(MiscPreferences.WEAR_SCREEN_FACE.key)) return
        val file = prefs(context)
        if (!file.contains(KEY_SEEN)) file.edit { putBoolean(KEY_SEEN, false) }
    }

    /** Previously installed versions without a marker only need to record the decision. */
    fun shouldOpen(context: Context): Boolean = when (decide(context)) {
        QuickStartPolicy.Action.NOTHING -> false
        QuickStartPolicy.Action.REMEMBER -> {
            markSeen(context)
            false
        }
        QuickStartPolicy.Action.SHOW -> true
    }

    fun markSeen(context: Context) = prefs(context).edit { putBoolean(KEY_SEEN, true) }

    private fun decide(context: Context): QuickStartPolicy.Action {
        val file = prefs(context)
        val seen = if (file.contains(KEY_SEEN)) file.getBoolean(KEY_SEEN, false) else null
        // Only installations predating the welcome marker need the package dates.
        val info = if (seen == null) packageInfo(context) else null
        return QuickStartPolicy.decide(seen, isUpdateInstall = info == null || info.lastUpdateTime > info.firstInstallTime)
    }

    private fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun packageInfo(context: Context): PackageInfo? = try {
        context.packageManager.getPackageInfo(context.packageName, 0)
    } catch (e: PackageManager.NameNotFoundException) {
        Timber.w(e, "Could not read own package info")
        null
    }
}
