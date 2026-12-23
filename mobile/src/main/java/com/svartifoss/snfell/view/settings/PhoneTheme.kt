package com.svartifoss.snfell.view.settings

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.google.android.material.color.MaterialColors
import com.svartifoss.snfell.R

/** The phone app's light or dark mode, and True Black, which only darkens the page of the dark one:
 *  raised surfaces keep their colour, or cards and dialogs would lose their edges. */
object PhoneTheme : Application.ActivityLifecycleCallbacks {
    const val KEY = "app_theme"
    const val TRUE_BLACK_KEY = "app_true_black"

    fun install(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        change(PreferenceManager.getDefaultSharedPreferences(application).getString(KEY, "system"))
    }

    internal fun nightMode(value: String?): Int = when (value) {
        "light" -> AppCompatDelegate.MODE_NIGHT_NO
        "dark" -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    fun change(theme: String?) = AppCompatDelegate.setDefaultNightMode(nightMode(theme))

    /** Called from super.onCreate, before the phone activities inflate the content views. The
     *  activity is created again when light gives way to dark, so this is asked each time. */
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity is AppCompatActivity && isDark(activity) &&
                PreferenceManager.getDefaultSharedPreferences(activity).getBoolean(TRUE_BLACK_KEY, false)) {
            activity.theme.applyStyle(R.style.LyraOled, true)
        }
    }

    fun isDark(context: Context): Boolean = context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    fun background(context: Context): Int = MaterialColors.getColor(
            context, R.attr.lyraPageBackground, ContextCompat.getColor(context, R.color.lyra_background))

    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
