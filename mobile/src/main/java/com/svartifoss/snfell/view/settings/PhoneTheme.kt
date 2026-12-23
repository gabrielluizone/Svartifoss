package com.svartifoss.snfell.view.settings

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.google.android.material.color.MaterialColors
import com.svartifoss.snfell.R

/** The OLED option changes the page colour only. Elevated Material surfaces stay distinguishable. */
object PhoneTheme : Application.ActivityLifecycleCallbacks {
    const val KEY = "app_theme"
    private const val OLED = "oled"

    fun install(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        AppCompatDelegate.setDefaultNightMode(nightMode(choice(application)))
    }

    private fun choice(context: Context): String? =
            PreferenceManager.getDefaultSharedPreferences(context).getString(KEY, "system")

    internal fun nightMode(value: String?): Int = when (value) {
        "light" -> AppCompatDelegate.MODE_NIGHT_NO
        "dark", OLED -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    internal fun needsOverlayRefresh(previous: String?, next: String?, systemDark: Boolean): Boolean {
        fun dark(value: String?) = when (nightMode(value)) {
            AppCompatDelegate.MODE_NIGHT_YES -> true
            AppCompatDelegate.MODE_NIGHT_NO -> false
            else -> systemDark
        }
        return (previous == OLED) != (next == OLED) && dark(previous) == dark(next)
    }

    fun change(activity: Activity, previous: String?, next: String) {
        val systemDark = Resources.getSystem().configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        AppCompatDelegate.setDefaultNightMode(nightMode(next))
        // AppCompat recreates the activity only when the effective night mode changes.
        if (needsOverlayRefresh(previous, next, systemDark)) activity.recreate()
    }

    /** Called from super.onCreate, before the phone activities inflate the content views. */
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity is AppCompatActivity && choice(activity) == OLED) {
            activity.theme.applyStyle(R.style.LyraOled, true)
        }
    }

    fun background(context: Context): Int = MaterialColors.getColor(
            context, R.attr.lyraPageBackground, ContextCompat.getColor(context, R.color.lyra_background))

    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
