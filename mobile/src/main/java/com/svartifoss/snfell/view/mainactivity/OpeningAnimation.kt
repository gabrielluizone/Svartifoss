package com.svartifoss.snfell.view.mainactivity

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.core.view.doOnPreDraw
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.settings.PhoneTheme
import kotlinx.coroutines.launch

/** Trace while loading, then close and fill the same three contours once. */
internal class OpeningAnimation {
    private var remove: (() -> Unit)? = null

    private fun animationsEnabled(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }

    /** A legacy splash gives the caller its parent so the app can be added underneath it.
     *  Restored activities and the system splash keep the normal synchronous setContentView. */
    fun show(activity: ComponentActivity, firstLaunch: Boolean, loadContent: (ViewGroup?) -> Unit) {
        val background = PhoneTheme.background(activity)
        activity.window.setBackgroundDrawable(ColorDrawable(background))
        if (!firstLaunch || !animationsEnabled(activity)) return loadContent(null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            useSystemSplash(activity)
            return loadContent(null)
        }

        val accent = SvtfsAccent.resolve(activity)
        showOverlay(activity, background, accent, loadContent)
    }

    /** Play the same trace and finish over the current screen without replacing its content. */
    fun preview(activity: ComponentActivity, accent: Int) {
        if (!animationsEnabled(activity)) {
            Notice.info(activity, R.string.dev_animations_off)
            return
        }
        showOverlay(activity, PhoneTheme.background(activity), accent, null)
    }

    private fun showOverlay(
            activity: ComponentActivity, background: Int, accent: Int, loadContent: ((ViewGroup?) -> Unit)?
    ) {
        val preview = loadContent == null
        val mark = activity.getDrawable(R.drawable.traco) as AnimatedVectorDrawable
        mark.setTint(accent)
        val overlay = FrameLayout(activity).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            setBackgroundColor(background)
        }
        val icon = ImageView(activity).apply { setImageDrawable(mark) }
        overlay.addView(icon, FrameLayout.LayoutParams(mark.intrinsicWidth, mark.intrinsicHeight, Gravity.CENTER))
        if (preview) {
            activity.addContentView(overlay, ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            overlay.setOnClickListener { dismiss() }
        } else activity.setContentView(overlay)
        val content = requireNotNull(activity.findViewById<ViewGroup>(android.R.id.content))
        remove = {
            mark.stop()
            content.removeView(overlay)
        }

        if (loadContent == null) {
            overlay.doOnPreDraw {
                mark.start()
                overlay.postDelayed({ finish(overlay, icon, accent, drawnScale = 1f) }, 650L)
            }
            return
        }

        // Give RenderThread a fresh frame before the Watch tab starts inflating. A phone
        // backgrounded during that frame must wait until fragment transactions are safe again.
        content.doOnPreDraw {
            content.postOnAnimation {
                if (remove != null) mark.start()
                content.post {
                    activity.lifecycleScope.launch {
                        activity.lifecycle.withResumed {
                            loadContent(content)
                            content.doOnPreDraw { finish(overlay, icon, accent, drawnScale = 1f) }
                        }
                    }
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun useSystemSplash(activity: Activity) {
        activity.splashScreen.setOnExitAnimationListener { splash ->
            remove = { splash.remove() }
            val icon = splash.iconView
            if (icon == null) dismiss()
            else finish(splash, icon, SvtfsAccent.resolve(activity), SYSTEM_ICON_DRAWN_SCALE)
        }
    }

    /** Cover the gaps at the loop's current position with the same vector, drawn over the
     *  same box the loop is drawn in. [drawnScale] is how much larger than its view that box
     *  is: 1 for our own overlay, [SYSTEM_ICON_DRAWN_SCALE] for the system splash.
     *  A system icon can be a SurfaceView, so leave its drawable to the platform. */
    private fun finish(splash: FrameLayout, icon: View, accent: Int, drawnScale: Float) {
        val release = remove ?: return
        val fill = splash.context.getDrawable(R.drawable.traco_finish) as AnimatedVectorDrawable
        fill.setTint(accent)
        val complete = ImageView(splash.context).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setImageDrawable(fill)
        }
        val width = (icon.width.takeIf { it > 0 } ?: icon.layoutParams.width)
        val height = (icon.height.takeIf { it > 0 } ?: icon.layoutParams.height)
        splash.addView(complete, FrameLayout.LayoutParams(drawnSize(width, drawnScale),
                drawnSize(height, drawnScale), Gravity.CENTER))
        remove = {
            splash.animate().cancel()
            icon.animate().cancel()
            fill.clearAnimationCallbacks()
            fill.stop()
            release()
        }
        fill.registerAnimationCallback(object : Animatable2.AnimationCallback() {
            override fun onAnimationEnd(drawable: Drawable) {
                if (remove == null) return
                splash.animate().alpha(0f).setDuration(160L)
                        .setInterpolator(FastOutSlowInInterpolator())
                        .withEndAction { dismiss() }
                        .start()
            }
        })
        complete.doOnPreDraw {
            centreOn(complete, icon)
            if (remove != null) {
                fill.start()
                icon.animate().alpha(0f).setDuration(100L).start()
            }
        }
    }

    /** The system splash's icon is not always in the middle of the window (a branding image or
     *  the bars can move it), so put the fill's centre on the loop's centre. */
    private fun centreOn(view: View, target: View) {
        if (target.width <= 0 || target.height <= 0) return
        val at = IntArray(2)
        val goal = IntArray(2)
        view.getLocationInWindow(at)
        target.getLocationInWindow(goal)
        view.translationX = (goal[0] + target.width / 2f) - (at[0] - view.translationX + view.width / 2f)
        view.translationY = (goal[1] + target.height / 2f) - (at[1] - view.translationY + view.height / 2f)
    }

    fun dismiss() {
        val finish = remove ?: return
        remove = null
        finish()
    }
}

/** The system splash draws `windowSplashScreenAnimatedIcon` the way it draws an adaptive icon's
 *  foreground (SystemUI's SplashscreenIconDrawableFactory): over a box 1.5 times its icon view,
 *  centred, so the view only shows the middle two thirds (the 72dp of a 108dp icon). An
 *  ImageView the size of that view fits the whole viewport inside it instead, which drew the
 *  finished mark at two thirds of the loop's size on every Android 12+ phone. */
internal const val SYSTEM_ICON_DRAWN_SCALE = 1.5f

/** Size of the box a vector is drawn over when its view is [viewSize] and the drawing is
 *  [scale] times larger. A non-positive size (a layout constant) is passed through. */
internal fun drawnSize(viewSize: Int, scale: Float): Int =
        if (viewSize <= 0) viewSize else Math.round(viewSize * scale)
