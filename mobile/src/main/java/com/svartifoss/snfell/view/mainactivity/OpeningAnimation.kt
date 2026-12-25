package com.svartifoss.snfell.view.mainactivity

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.drawable.AnimatedVectorDrawable
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.core.view.doOnPreDraw
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.PhoneTheme

/** Traço draws the three contours on launch. */
internal class OpeningAnimation {
    private var startDrawing: (() -> Unit)? = null
    private var remove: (() -> Unit)? = null

    private fun animationsEnabled(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }

    private fun newMark(context: Context) =
            context.getDrawable(R.drawable.traco) as AnimatedVectorDrawable

    fun show(activity: Activity) {
        if (!animationsEnabled(activity)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            useSystemSplash(activity)
        } else {
            val content = requireNotNull(activity.findViewById<ViewGroup>(android.R.id.content))
            val mark = newMark(activity)
            val overlay = ImageView(activity).apply {
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                scaleType = ImageView.ScaleType.CENTER
                setBackgroundColor(PhoneTheme.background(activity))
                setImageDrawable(mark)
            }
            content.addView(overlay, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            // On Android 10 the launcher can still cover most of the stroke at first draw.
            // Start both clocks together once the window has finished entering. Some launches
            // skip the transition callback, so allow at most one usual window transition.
            val fallback = Runnable { onWindowEntered() }
            overlay.doOnPreDraw { overlay.postOnAnimationDelayed(fallback, 350L) }
            startDrawing = {
                overlay.removeCallbacks(fallback)
                mark.start()
                fade(overlay, activity.resources.getInteger(R.integer.traco_duration).toLong())
            }
            remove = {
                overlay.removeCallbacks(fallback)
                overlay.animate().cancel()
                mark.stop()
                content.removeView(overlay)
            }
        }
    }

    fun onWindowEntered() {
        val start = startDrawing ?: return
        startDrawing = null
        start()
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
        startDrawing = null
        val finish = remove ?: return
        remove = null
        finish()
    }
}
