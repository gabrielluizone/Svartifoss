package com.svartifoss.snfell.view

import android.app.Activity
import android.app.Application
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.marginBottom
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.svartifoss.snfell.R

/**
 * Every screen of the phone app is drawn behind the status and navigation bars, which are
 * transparent.
 *
 * Android 15 does this to every app that targets it, ready or not, and a screen that ignores it has
 * its title under the clock. Doing the same from 8.1, the first version whose navigation bar can
 * have dark marks, leaves one behaviour to look after. Before that the bar stays black and Android
 * itself keeps the screens clear of it.
 *
 * A screen needs to do nothing: its content is kept clear of the bars here. One whose list goes
 * down to the end calls [runBehind], and one that lays itself out around the bars is [Handled].
 */
object SystemBars : Application.ActivityLifecycleCallbacks {

    /** A screen that places its own content around the bars. */
    interface Handled

    private class Behind(val list: ViewGroup, val floating: View?) {
        val listPadding = list.paddingBottom
        val floatingMargin = floating?.marginBottom ?: 0
    }

    fun install(application: Application) = application.registerActivityLifecycleCallbacks(this)

    /** What the bars, a cutout and an open keyboard take from each side. */
    @Suppress("DEPRECATION") // The one reading that counts the keyboard only where the screen resizes.
    fun taken(insets: WindowInsetsCompat): Insets = Insets.max(
            insets.systemWindowInsets, insets.getInsets(WindowInsetsCompat.Type.displayCutout()))

    /**
     * Lets [list], the last thing on its screen, go on behind the navigation bar, with room at its
     * end to scroll clear of it. A button [floating] over the list stays above the bar.
     */
    fun runBehind(activity: Activity, list: ViewGroup, floating: View? = null) {
        val content = activity.findViewById<View>(android.R.id.content) ?: return
        if ((content.getTag(R.id.tag_runs_behind_bar) as? Behind)?.list === list) return
        list.clipToPadding = false
        content.setTag(R.id.tag_runs_behind_bar, Behind(list, floating))
        ViewCompat.requestApplyInsets(content)
    }

    /** Takes the colour out of both bars of [window]. */
    fun clear(window: Window) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Or Android lays a veil of its own behind the three buttons.
            window.isNavigationBarContrastEnforced = false
        }
    }

    /** Late enough for the screen to have its content, and still before anything is drawn. */
    override fun onActivityStarted(activity: Activity) {
        if (activity !is AppCompatActivity || !coversTheScreen(activity)) return
        val content = activity.findViewById<View>(android.R.id.content) ?: return
        if (content.getTag(R.id.tag_bars_handled) != null) return
        content.setTag(R.id.tag_bars_handled, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            WindowCompat.setDecorFitsSystemWindows(activity.window, false)
            clear(activity.window)
        }
        if (activity is Handled) return
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            fit(view, insets)
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(content)
    }

    private fun fit(content: View, insets: WindowInsetsCompat) {
        val taken = taken(insets)
        val behind = content.getTag(R.id.tag_runs_behind_bar) as? Behind
        // An open keyboard is not something to scroll behind.
        val keyboard = insets.isVisible(WindowInsetsCompat.Type.ime())
        val below = if (behind == null || keyboard) 0 else taken.bottom
        content.setPadding(taken.left, taken.top, taken.right, taken.bottom - below)
        if (behind == null) return
        behind.list.updatePadding(bottom = behind.listPadding + below)
        behind.floating?.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            bottomMargin = behind.floatingMargin + below
        }
    }

    /** False for a dialog, and for a window that floats over another app. */
    private fun coversTheScreen(activity: Activity): Boolean {
        if (activity.window.isFloating) return false
        val style = activity.theme.obtainStyledAttributes(
                intArrayOf(android.R.attr.windowIsTranslucent))
        return try {
            !style.getBoolean(0, false)
        } finally {
            style.recycle()
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
