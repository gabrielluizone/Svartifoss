package com.svartifoss.snfell.view

import android.app.Activity
import android.app.Application
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.marginBottom
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.PhoneTheme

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

    /**
     * A full-screen dialog of an activity, drawn behind the bars as the activity is, with [content]
     * kept clear of them. A dialog is not an activity, so [onActivityStarted] never sees it.
     * [darkMarks] is for a light page, whose bar marks must be dark.
     */
    fun fillDialog(window: Window, content: View, darkMarks: Boolean) {
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // A dialog window is otherwise placed between the bars, showing the screen under it
            // behind them.
            window.attributes = window.attributes.also { it.fitInsetsTypes = 0 }
        }
        clear(window)
        WindowCompat.getInsetsController(window, content).apply {
            isAppearanceLightStatusBars = darkMarks
            isAppearanceLightNavigationBars = darkMarks
        }
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val taken = taken(insets)
            view.setPadding(taken.left, taken.top, taken.right, taken.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    /** How high the three navigation buttons are, or 0 with gestures, which only draw a thin line. */
    fun buttons(insets: WindowInsetsCompat): Int =
            insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom

    /**
     * Fades what passes behind the navigation buttons into the page, over the last [height] pixels
     * of [content], so that neither is hard to read. 0 takes it away.
     */
    fun veil(content: FrameLayout, height: Int) {
        val veil = content.findViewById<View>(R.id.bar_veil)
                ?: if (height == 0) return else View(content.context).apply {
                    id = R.id.bar_veil
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    val page = PhoneTheme.background(context)
                    background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                            intArrayOf(0x00, 0xB8, 0xE0).map { ColorUtils.setAlphaComponent(page, it) }.toIntArray())
                    content.addView(this, FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT, height, Gravity.BOTTOM))
                }
        veil.isVisible = height > 0
        if (veil.layoutParams.height != height) veil.updateLayoutParams { this.height = height }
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
        veil(content as FrameLayout, if (below > 0) buttons(insets) else 0)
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
