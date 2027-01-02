package com.svartifoss.snfell.quickstart

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.animation.LinearInterpolator
import android.window.SplashScreenView
import androidx.annotation.RequiresApi
import androidx.core.view.doOnPreDraw
import com.svartifoss.snfell.view.mainactivity.SYSTEM_ICON_DRAWN_SCALE
import com.svartifoss.snfell.view.mainactivity.drawnSize
import java.time.Duration
import java.time.Instant

/**
 * The introduction of a new install: the opening's logo becomes the logo of the welcome screen.
 *
 * The opening's strokes move in the middle of the screen until they have been drawn once and the
 * first photo is ready ([photoReady]). Then one clock ([WelcomeIntroMotion]) closes and fills the
 * logo, takes it up to [home] and hands every moment to [place], which moves the screen's own parts
 * and is told how many pixels the logo is still below its place.
 *
 * Below Android 12 the strokes are [WelcomeIntroView]'s. From there on they are the system splash's,
 * which then leaves everything after them to the same view, at the same spot and in the same
 * colours, so the two cannot be told apart.
 *
 * It only ever runs forwards, to the screen at rest: [skip] hurries there, [finish] is there at once.
 */
internal class WelcomeIntro(
        private val activity: Activity,
        private val view: WelcomeIntroView,
        private val home: View,
        private val place: (frame: WelcomeIntroFrame, below: Float) -> Unit,
        private val onEnd: () -> Unit
) {
    /** The system's splash, once it is ours to take away. */
    private class Splash(val icon: View, val remove: () -> Unit)

    private var splash: Splash? = null
    private var opening: MarkPlace? = null

    private var traced = false
    private var photoReady = false
    private var moving = false
    private var over = false

    private var clock: ValueAnimator? = null
    private var now = 0f
    private var frame = WelcomeIntroMotion.at(now)

    /** Whether the buttons can be seen, so that a touch on one of them is meant for it. */
    val showsActions get() = frame.actions > 0f

    /** Whether the strokes of the opening are still moving, and nothing else has begun. */
    val traces get() = !moving && !over

    /** Whether the opening's background still covers most of the photo. */
    val coversPhoto get() = frame.curtain > 0.5f

    private val traceWithoutSplash = Runnable { if (splash == null && !moving && !over) trace() }
    private val goWithoutPhoto = Runnable { photoReady() }

    /** [afterSplash] says that this is a real first open, where the system's splash comes before. */
    fun start(afterSplash: Boolean) {
        place(frame, 0f)
        if (afterSplash && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity.splashScreen.setOnExitAnimationListener(::takeOver)
            // The system may also show no splash at all, and then nobody calls.
            view.doOnPreDraw { view.postDelayed(traceWithoutSplash, SPLASH_WAIT_MS) }
        } else trace()
    }

    fun photoReady() {
        photoReady = true
        goOn()
    }

    /** Shows the rest of it in a moment. */
    fun skip() = run(WelcomeIntroMotion.SKIP_MS)

    /** Shows the screen as it is at the end, now. */
    fun finish() {
        if (over) return
        over = true
        stopClock()
        view.strokes.stop()
        show(WelcomeIntroMotion.TOTAL_MS.toFloat())
        onEnd()
    }

    private fun trace() {
        view.loop.setImageDrawable(view.strokes)
        // As in the opening, the strokes start on a frame of their own once the screen is up.
        view.doOnPreDraw {
            view.postOnAnimation {
                if (over || moving || splash != null) return@postOnAnimation
                view.strokes.start()
                waitForStrokes(WelcomeIntroMotion.TRACE_MS)
            }
        }
        view.invalidate()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun takeOver(system: SplashScreenView) {
        val icon = system.iconView
        if (icon == null || over || moving) {
            system.remove()
            if (icon == null) traceWithoutSplash.run()
            return
        }
        view.strokes.stop()
        view.loop.setImageDrawable(null)
        // The same colour goes on right behind it, so only the strokes are left of the splash.
        (system.background as? ColorDrawable)?.let { view.curtain = it.color }
        system.setBackgroundColor(Color.TRANSPARENT)
        splash = Splash(icon) { system.remove() }

        val shown = system.iconAnimationStart?.let { Duration.between(it, Instant.now()).toMillis() } ?: 0L
        val scale = Settings.Global.getFloat(
                activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f).coerceAtLeast(0.1f)
        waitForStrokes(WelcomeIntroMotion.TRACE_MS - (shown / scale).toLong())
    }

    /** With an animator rather than a delay, so it lasts as long as the strokes do at any speed the
     *  system's animations are set to. */
    private fun waitForStrokes(ms: Long) {
        stopClock()
        view.prepare(openingPlace())
        view.postDelayed(goWithoutPhoto, WelcomeIntroMotion.LONGEST_TRACE_MS)
        clock = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms.coerceIn(0L, WelcomeIntroMotion.TRACE_MS)
            doOnEnd {
                traced = true
                goOn()
            }
            start()
        }
    }

    private fun goOn() {
        if (traced && photoReady && !moving) run(((WelcomeIntroMotion.TOTAL_MS - now)).toLong())
    }

    /** What is left, in [ms]. */
    private fun run(ms: Long) {
        if (over) return
        moving = true
        stopClock()
        clock = ValueAnimator.ofFloat(now, WelcomeIntroMotion.TOTAL_MS.toFloat()).apply {
            duration = ms
            interpolator = LinearInterpolator()
            addUpdateListener { show(it.animatedValue as Float) }
            doOnEnd { finish() }
            start()
        }
    }

    private fun show(ms: Float) {
        now = ms
        frame = WelcomeIntroMotion.at(ms)
        val from = opening ?: openingPlace().also { opening = it }
        val home = homePlace()
        val logo = from.towards(home, frame.rise)
        view.show(frame, logo)
        splash?.let {
            it.icon.alpha = frame.loop
            if (frame.loop == 0f) {
                it.remove()
                splash = null
            }
        }
        place(frame, logo.y - home.y)
    }

    /** Where the opening draws the logo. The splash's icon is not always in the middle of the
     *  window, and it is drawn larger than its view. */
    private fun openingPlace(): MarkPlace {
        val icon = splash?.icon ?: return placeOf(MarkDrawing.OPENING, view, view.strokes.intrinsicWidth)
        val laidOut = icon.width > 0
        val width = if (laidOut) icon.width else icon.layoutParams.width
        return placeOf(MarkDrawing.OPENING, if (laidOut) icon else view,
                drawnSize(width, SYSTEM_ICON_DRAWN_SCALE))
    }

    private fun homePlace() = placeOf(MarkDrawing.WELCOME, home, home.width)

    /** [drawing] in a square of this [side] around the middle of [target]. */
    private fun placeOf(drawing: MarkDrawing, target: View, side: Int): MarkPlace {
        val at = IntArray(2)
        val origin = IntArray(2)
        target.getLocationInWindow(at)
        view.getLocationInWindow(origin)
        return MarkPlace.of(drawing, at[0] - origin[0] + target.width / 2f,
                at[1] - origin[1] + target.height / 2f, side.toFloat())
    }

    private fun stopClock() {
        view.removeCallbacks(traceWithoutSplash)
        view.removeCallbacks(goWithoutPhoto)
        clock?.removeAllListeners()
        clock?.cancel()
        clock = null
    }

    private fun ValueAnimator.doOnEnd(then: () -> Unit) = addListener(object : AnimatorListenerAdapter() {
        override fun onAnimationEnd(animation: Animator) = then()
    })

    private companion object {
        /** How long after the first frame the system may take to hand its splash over. */
        const val SPLASH_WAIT_MS = 700L
    }
}
