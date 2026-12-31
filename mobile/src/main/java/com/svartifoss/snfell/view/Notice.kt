package com.svartifoss.snfell.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.R
import timber.log.Timber

/**
 * Everything the phone app says in passing: what it has just done, what went wrong, and the way back
 * when there is one. It takes the place of the system's Toast and of Material's Snackbar, which looked
 * like two other apps, one of them a white slab over a dark page.
 *
 * It is a window of its own over whichever screen is in front, so it also shows over a dialog and
 * needs no layout to take part. A notice given while a screen closes appears on the next one, as a
 * Toast would, and one that finds no screen of the app at all becomes a Toast.
 */
object Notice : Application.ActivityLifecycleCallbacks {
    /**
     * What the button of a notice says and does. [run] gets the screen in front, because the page
     * that gave the notice may be gone when somebody presses it.
     */
    class Action(@StringRes val label: Int, val run: (Activity) -> Unit)

    private enum class Kind(val icon: Int) {
        DONE(R.drawable.ic_check_circle),
        INFO(R.drawable.ic_notice_info),
        ERROR(R.drawable.ic_notice_error)
    }

    private class Message(
            val kind: Kind,
            /** Read from the screen that shows it, which may speak another language than the one
             *  that gave it: the user has just changed it, or the notice comes from a service. */
            val text: (Context) -> CharSequence,
            val detail: CharSequence?,
            val picture: Drawable?,
            val action: Action?
    ) {
        val givenAt = SystemClock.uptimeMillis()
    }

    private class Shown(val activity: Activity, val card: View, val message: Message, val lifted: List<View>,
                        val follow: ViewTreeObserver.OnGlobalLayoutListener)

    private val main = Handler(Looper.getMainLooper())
    private var front: Activity? = null
    private var shown: Shown? = null
    private var waiting: Message? = null
    private val expire = Runnable { dismiss() }

    fun install(application: Application) = application.registerActivityLifecycleCallbacks(this)

    /** Something was done. [detail] names what it was done to, and [picture] shows it. */
    fun done(context: Context, text: CharSequence, detail: CharSequence? = null,
             picture: Drawable? = null, action: Action? = null) =
            give(context, Message(Kind.DONE, { text }, detail, picture, action))

    fun done(context: Context, @StringRes text: Int) = give(context, Kind.DONE, text)

    /** Something worth knowing, with nothing done and nothing wrong. */
    fun info(context: Context, text: CharSequence, picture: Drawable? = null, action: Action? = null,
             detail: CharSequence? = null) =
            give(context, Message(Kind.INFO, { text }, detail, picture, action))

    fun info(context: Context, @StringRes text: Int) = give(context, Kind.INFO, text)

    /** Something did not work. */
    fun error(context: Context, text: CharSequence) =
            give(context, Message(Kind.ERROR, { text }, null, null, null))

    fun error(context: Context, @StringRes text: Int) = give(context, Kind.ERROR, text)

    private fun give(context: Context, kind: Kind, @StringRes text: Int) =
            give(context, Message(kind, { it.getText(text) }, null, null, null))

    private fun give(context: Context, message: Message) {
        val appContext = context.applicationContext
        main.post {
            deliver(message)
            if (waiting !== message) return@post
            main.postDelayed({
                if (waiting === message) {
                    waiting = null
                    Toast.makeText(appContext, message.text(context), Toast.LENGTH_LONG).show()
                }
            }, WAIT_FOR_SCREEN_MS)
        }
    }

    /** Shows [message] on the screen in front, or keeps it for the next one. */
    private fun deliver(message: Message) {
        val activity = front?.takeUnless { it.isFinishing }
        if (activity == null) {
            waiting = message
            return
        }
        val decor = activity.window.decorView
        if (decor.isLaidOut) show(activity, message)
        // After the first frame, when there is a height to place it on.
        else decor.post { if (front === activity) show(activity, message) else deliver(message) }
    }

    private fun show(activity: Activity, message: Message) {
        dismiss(animate = false)
        val card = LayoutInflater.from(activity).inflate(R.layout.view_notice, null) as NoticeCard
        val surface = ContextCompat.getColor(activity, R.color.notice_surface)
        val accent = SvtfsAccent.contrastSafe(SvtfsAccent.resolve(activity), surface, minimumContrast = 3.0)
        val said = message.text(activity)
        card.findViewById<TextView>(R.id.notice_text).text = said
        card.findViewById<TextView>(R.id.notice_detail).apply {
            text = message.detail
            visibility = if (message.detail.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        card.findViewById<ImageView>(R.id.notice_icon).apply {
            if (message.picture != null) {
                showRoundCover(message.picture)
            } else {
                setImageResource(message.kind.icon)
                setColorFilter(accent)
            }
        }
        val lasts = timeFor(activity, message, said)
        card.findViewById<MaterialButton>(R.id.notice_action).apply {
            val action = message.action
            visibility = if (action == null) View.GONE else View.VISIBLE
            if (action != null) {
                setText(action.label)
                backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
                setTextColor(SvtfsAccent.foregroundFor(accent))
                setOnClickListener {
                    dismiss()
                    action.run(activity)
                }
                card.countDown(lasts, accent)
            }
        }
        // A tap beside the button puts it away for somebody who has read it, and so does pulling it
        // in any direction.
        card.setOnClickListener { dismiss() }
        ViewCompat.setAccessibilityPaneTitle(card, listOfNotNull(said, message.detail).joinToString(". "))

        val density = activity.resources.displayMetrics.density
        val margin = (12 * density).toInt()
        val decor = activity.window.decorView
        val width = minOf(decor.width - 2 * margin, (MAX_WIDTH_DP * density).toInt())
        card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
        // Measured from the top of the screen, because the system decides differently from version to
        // version whether the bottom of such a window is above or below the navigation bar.
        val params = WindowManager.LayoutParams(
                width, card.measuredHeight, WindowManager.LayoutParams.TYPE_APPLICATION,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = floorOf(activity) - margin - card.measuredHeight
            windowAnimations = R.style.NoticeAnimation
            title = "Notice"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        try {
            activity.windowManager.addView(card, params)
        } catch (e: RuntimeException) {
            // The screen went away between the check and here.
            Timber.w(e, "A notice could not be shown")
            return
        }
        // The round buttons above the bottom bar make room, or the card would lie on them.
        val lifted = listOf(R.id.fab, R.id.fab_play).mapNotNull { activity.findViewById(it) }
        lifted.forEach { it.animate().translationY(-(card.measuredHeight + margin).toFloat()).setDuration(LIFT_MS) }
        var rest = params.y
        val drag = Drag(activity, card, params, lasts) { rest }
        card.dragListener = drag
        // Stays on that floor when it moves, as it does while a keyboard closes.
        val follow = ViewTreeObserver.OnGlobalLayoutListener {
            val y = floorOf(activity) - margin - card.measuredHeight
            if (y != rest) {
                rest = y
                // A finger or the way out has it in hand, and puts it back there itself.
                if (drag.idle) {
                    params.y = y
                    move(activity, card, params)
                }
            }
        }
        decor.viewTreeObserver.addOnGlobalLayoutListener(follow)
        shown = Shown(activity, card, message, lifted, follow)
        main.postDelayed(expire, lasts)
    }

    /**
     * Moves the window with the finger, because a view cannot be drawn outside its own window, and
     * then out of the screen or back to its place.
     */
    private class Drag(
            private val activity: Activity,
            private val card: View,
            private val params: WindowManager.LayoutParams,
            lasts: Long,
            private val restY: () -> Int
    ) : NoticeCard.DragListener {
        private val density = activity.resources.displayMetrics.density
        private val until = SystemClock.uptimeMillis() + lasts
        private var animator: ValueAnimator? = null
        private var held = false
        val idle get() = !held && animator == null

        override fun onDragStart() {
            held = true
            animator?.cancel()
            // It does not go by itself out of somebody's hand.
            main.removeCallbacks(expire)
        }

        override fun onDrag(dx: Float, dy: Float) = place(dx, dy)

        override fun onDragEnd(dx: Float, dy: Float, velocityX: Float, velocityY: Float) {
            held = false
            val sideways = dx != 0f
            val from = if (sideways) dx else dy
            val way = NoticeDrag.leaves(from, if (sideways) velocityX else velocityY, density)
            val to = if (way == 0) 0f else way * reach(sideways)
            animator = ValueAnimator.ofFloat(from, to).apply {
                duration = LIFT_MS
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    val at = it.animatedValue as Float
                    if (sideways) place(at, 0f) else place(0f, at)
                }
                addListener(object : AnimatorListenerAdapter() {
                    private var stopped = false

                    override fun onAnimationCancel(animation: Animator) {
                        stopped = true
                    }

                    override fun onAnimationEnd(animation: Animator) {
                        animator = null
                        if (stopped || shown?.card !== card) return
                        if (way != 0) dismiss(animate = false)
                        else main.postDelayed(expire, (until - SystemClock.uptimeMillis()).coerceAtLeast(AFTER_DRAG_MS))
                    }
                })
                start()
            }
        }

        private fun place(dx: Float, dy: Float) {
            if (shown?.card !== card) return
            params.x = dx.toInt()
            params.y = restY() + dy.toInt()
            params.alpha = NoticeDrag.alpha(if (dx != 0f) dx else dy, reach(dx != 0f))
            move(activity, card, params)
        }

        /** How far it goes before it is out of sight. */
        private fun reach(sideways: Boolean): Float =
                if (sideways) card.width.toFloat() else 2f * card.height
    }

    private fun move(activity: Activity, card: View, params: WindowManager.LayoutParams) = try {
        activity.windowManager.updateViewLayout(card, params)
    } catch (e: RuntimeException) {
        Timber.w(e, "A notice was already gone")
    }

    /** Where a notice may reach down to: the top of the bottom bar, or else of the keyboard or the
     *  navigation bar. */
    private fun floorOf(activity: Activity): Int {
        val bottomBar = activity.findViewById<View>(R.id.bottom_container)?.takeIf { it.isShown }
        if (bottomBar != null) {
            val at = IntArray(2)
            bottomBar.getLocationInWindow(at)
            return at[1]
        }
        val decor = activity.window.decorView
        val bars = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        return decor.height - (ViewCompat.getRootWindowInsets(decor)?.getInsets(bars)?.bottom ?: 0)
    }

    private fun timeFor(context: Context, message: Message, text: CharSequence): Long {
        val length = text.length + (message.detail?.length ?: 0)
        val base = if (message.action != null) UNDO_MS
                else (READ_MS + length * READ_PER_LETTER_MS).coerceAtMost(LONGEST_READ_MS)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return base
        // Somebody using a screen reader, or who asked Android for more time, gets it.
        var needs = AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_ICONS
        if (message.action != null) needs = needs or AccessibilityManager.FLAG_CONTENT_CONTROLS
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        return manager.getRecommendedTimeoutMillis(base.toInt(), needs).toLong()
    }

    private fun dismiss(animate: Boolean = true) {
        val was = shown ?: return
        shown = null
        main.removeCallbacks(expire)
        was.activity.window.decorView.viewTreeObserver.removeOnGlobalLayoutListener(was.follow)
        was.lifted.forEach { it.animate().translationY(0f).setDuration(if (animate) LIFT_MS else 0) }
        try {
            if (animate) was.activity.windowManager.removeView(was.card)
            else was.activity.windowManager.removeViewImmediate(was.card)
        } catch (e: RuntimeException) {
            Timber.w(e, "A notice was already gone")
        }
    }

    override fun onActivityResumed(activity: Activity) {
        front = activity
        val message = waiting ?: return
        waiting = null
        // The app may have been out of sight for hours since, and then it is no news.
        if (SystemClock.uptimeMillis() - message.givenAt < TOO_OLD_MS) deliver(message)
    }

    override fun onActivityPaused(activity: Activity) {
        if (front === activity) front = null
        val was = shown?.takeIf { it.activity === activity } ?: return
        if (!activity.isFinishing && !activity.isChangingConfigurations) return
        // Said right before the screen closed, or was built again in another language or theme:
        // nobody has read it yet. An undo does not travel, because it may change that very screen.
        if (was.message.action == null && SystemClock.uptimeMillis() - was.message.givenAt < READ_MS) {
            waiting = was.message
        }
        dismiss(animate = false)
    }

    override fun onActivityStopped(activity: Activity) = gone(activity)
    override fun onActivityDestroyed(activity: Activity) = gone(activity)

    private fun gone(activity: Activity) {
        if (shown?.activity === activity) dismiss(animate = false)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    private const val UNDO_MS = 7_000L
    private const val READ_MS = 2_500L
    private const val READ_PER_LETTER_MS = 45L
    private const val LONGEST_READ_MS = 8_000L
    private const val WAIT_FOR_SCREEN_MS = 1_500L
    private const val TOO_OLD_MS = 6_000L
    private const val LIFT_MS = 180L
    private const val AFTER_DRAG_MS = 1_500L
    private const val MAX_WIDTH_DP = 560
}
