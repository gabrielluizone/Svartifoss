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
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.core.view.doOnPreDraw
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.settings.PhoneTheme

/** The phone launch animation. The app can be used as soon as its content is ready. */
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
    fun show(activity: Activity, firstLaunch: Boolean, loadContent: (ViewGroup?) -> Unit) {
        // Only the starting window needs the static outline, including when motion is off.
        val background = PhoneTheme.background(activity)
        activity.window.setBackgroundDrawable(ColorDrawable(background))
        if (!firstLaunch || !animationsEnabled(activity)) return loadContent(null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            useSystemSplash(activity)
            return loadContent(null)
        }

        val mark = activity.getDrawable(R.drawable.traco) as AnimatedVectorDrawable
        mark.setTint(LyraAccent.resolve(activity))
        val overlay = ImageView(activity).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            scaleType = ImageView.ScaleType.CENTER
            setBackgroundColor(background)
            setImageDrawable(mark)
        }
        activity.setContentView(overlay)
        val content = requireNotNull(activity.findViewById<ViewGroup>(android.R.id.content))
        mark.registerAnimationCallback(object : Animatable2.AnimationCallback() {
            override fun onAnimationEnd(drawable: Drawable) {
                if (remove != null) fade(overlay, 0L)
            }
        })
        remove = {
            overlay.animate().cancel()
            mark.clearAnimationCallbacks()
            mark.stop()
            content.removeView(overlay)
        }

        // The first frame can be seconds late on a cold start. Give RenderThread a fresh
        // frame for the vector before the Watch tab starts inflating on the UI thread.
        content.doOnPreDraw {
            content.postOnAnimation {
                if (remove != null) mark.start()
                content.post { loadContent(content) }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun useSystemSplash(activity: Activity) {
        activity.splashScreen.setOnExitAnimationListener { splash ->
            remove = {
                splash.animate().cancel()
                splash.remove()
            }
            // The system started the same vector before the activity was created.
            val duration = splash.iconAnimationDuration?.toMillis() ?: 0L
            val start = splash.iconAnimationStart?.toEpochMilli()
            val elapsed = if (start == null) duration else System.currentTimeMillis() - start
            fade(splash, (duration - elapsed).coerceIn(0L, duration))
        }
    }

    private fun fade(view: View, remaining: Long) {
        view.animate().alpha(0f).scaleX(1.12f).scaleY(1.12f)
                .setStartDelay(remaining)
                .setDuration(280L)
                .setInterpolator(FastOutSlowInInterpolator())
                .withEndAction { dismiss() }
                .start()
    }

    fun dismiss() {
        val finish = remove ?: return
        remove = null
        finish()
    }
}
