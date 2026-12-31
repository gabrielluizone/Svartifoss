package com.svartifoss.snfell.quickstart

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Opens the welcome screen ([WelcomeActivity]) once, the first time a new install is opened
 * ([QuickStartPolicy]). Its Get started goes on to [QuickStartActivity], so a new install sees the
 * welcome and then the guide; the help screen opens the guide alone.
 *
 * The one thing kept is whether it was shown, in a preferences file of its own: not the default
 * file, which is mirrored to the watch. It is written before the guide opens, so once means once
 * even if the app is killed while it is up.
 *
 * `MainActivity` also asks [isDue] before it opens the setup check by itself, so a new install sees
 * the guide first and the check after it, instead of the check covering the guide.
 */
object QuickStartPrompt {

    private const val PREFS = "quick_start"
    private const val KEY_SEEN = "seen"

    /** How long the screen has to stay put before the guide opens over it. */
    private const val SETTLE_MS = 1_200L

    /** How many times it waits for the screen to have the window's focus before trying again at
     *  the next opening, so a dialog or the shade does not stop it for good. */
    private const val ATTEMPTS = 8

    /** Wires the prompt to [activity] for as long as it lives. Call once, from `onCreate`. */
    fun attach(activity: AppCompatActivity) {
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                consider(activity)
            }
        }
    }

    /** True while a new install has still to see the guide. */
    fun isDue(context: Context): Boolean = decide(context) == QuickStartPolicy.Action.SHOW

    private suspend fun consider(activity: AppCompatActivity) {
        when (decide(activity)) {
            QuickStartPolicy.Action.NOTHING -> return
            QuickStartPolicy.Action.REMEMBER -> remember(prefs(activity))
            QuickStartPolicy.Action.SHOW -> repeat(ATTEMPTS) {
                delay(SETTLE_MS)
                if (isShowable(activity)) {
                    remember(prefs(activity))
                    Timber.i("Showing the welcome screen")
                    WelcomeActivity.open(activity)
                    return
                }
            }
        }
    }

    private fun decide(context: Context): QuickStartPolicy.Action {
        val seen = prefs(context).getBoolean(KEY_SEEN, false)
        if (seen) return QuickStartPolicy.Action.NOTHING
        // Without the package's own dates nothing says this is a new install, so it is not owed.
        val info = packageInfo(context) ?: return QuickStartPolicy.Action.REMEMBER
        return QuickStartPolicy.decide(seen, isUpdateInstall = info.lastUpdateTime > info.firstInstallTime)
    }

    private fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun remember(prefs: SharedPreferences) = prefs.edit { putBoolean(KEY_SEEN, true) }

    private fun isShowable(activity: AppCompatActivity): Boolean =
            activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && activity.hasWindowFocus()

    private fun packageInfo(context: Context): PackageInfo? = try {
        context.packageManager.getPackageInfo(context.packageName, 0)
    } catch (e: PackageManager.NameNotFoundException) {
        Timber.w(e, "Could not read own package info")
        null
    }
}
