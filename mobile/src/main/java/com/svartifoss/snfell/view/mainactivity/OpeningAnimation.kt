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
        val mark = activity.getDrawable(R.drawable.traco) as AnimatedVectorDrawable
        mark.setTint(accent)
        val overlay = FrameLayout(activity).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            setBackgroundColor(background)
        }
        val icon = ImageView(activity).apply { setImageDrawable(mark) }
        overlay.addView(icon, FrameLayout.LayoutParams(mark.intrinsicWidth, mark.intrinsicHeight, Gravity.CENTER))
        activity.setContentView(overlay)
        val content = requireNotNull(activity.findViewById<ViewGroup>(android.R.id.content))
        remove = {
            mark.stop()
            content.removeView(overlay)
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
                            content.doOnPreDraw { finish(overlay, icon, accent) }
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
            if (icon == null) dismiss() else finish(splash, icon, SvtfsAccent.resolve(activity))
        }
    }

    /** Cover the gaps at the loop's current position. Both vectors share the same bounds.
     *  A system icon can be a SurfaceView, so leave its drawable to the platform. */
    private fun finish(splash: FrameLayout, icon: View, accent: Int) {
        val release = remove ?: return
        val fill = splash.context.getDrawable(R.drawable.traco_finish) as AnimatedVectorDrawable
        fill.setTint(accent)
        val complete = ImageView(splash.context).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setImageDrawable(fill)
        }
        splash.addView(complete, FrameLayout.LayoutParams(icon.layoutParams.width,
                icon.layoutParams.height, Gravity.CENTER))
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
            if (remove != null) {
                fill.start()
                icon.animate().alpha(0f).setDuration(100L).start()
            }
        }
    }

    fun dismiss() {
        val finish = remove ?: return
        remove = null
        finish()
    }
}
