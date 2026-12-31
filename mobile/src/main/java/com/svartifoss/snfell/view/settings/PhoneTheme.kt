package com.svartifoss.snfell.view.settings

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.google.android.material.color.MaterialColors
import com.svartifoss.snfell.R

/** The phone app's light or dark mode, whether its colours are its own or the system's, and True
 *  Black, which only darkens the page of the dark mode: raised surfaces keep their colour, or cards
 *  and dialogs would lose their edges. */
object PhoneTheme : Application.ActivityLifecycleCallbacks {
    const val KEY = "app_theme"
    const val TRUE_BLACK_KEY = "app_true_black"
    const val SYSTEM_COLORS_KEY = "app_system_colors"

    /** A country code no network has. The values-mcc998 folders hold the system's colours. */
    private const val SYSTEM_COLORS_MCC = 998

    /** Android makes a palette from the wallpaper since version 12. */
    val offersSystemColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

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
            activity.theme.applyStyle(R.style.SvtfsOled, true)
        }
    }

    fun usesSystemColors(context: Context): Boolean = offersSystemColors &&
            PreferenceManager.getDefaultSharedPreferences(context).getBoolean(SYSTEM_COLORS_KEY, false)

    /**
     * [context] with the system's colours in the place of the app's, if that is the choice.
     *
     * The layouts name the app's colours directly, so a theme could not swap them. A resource
     * qualifier can, and the country is the one that nothing else in the app looks at.
     */
    fun dress(context: Context): Context {
        if (context.resources.configuration.mcc == SYSTEM_COLORS_MCC || !usesSystemColors(context)) {
            return context
        }
        return context.createConfigurationContext(Configuration().apply { mcc = SYSTEM_COLORS_MCC })
    }

    fun isDark(context: Context): Boolean = context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    fun background(context: Context): Int = MaterialColors.getColor(
            context, R.attr.svtfsPageBackground, ContextCompat.getColor(context, R.color.svtfs_background))

    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
