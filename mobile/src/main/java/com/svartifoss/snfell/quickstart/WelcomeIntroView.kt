package com.svartifoss.snfell.quickstart

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.AnimatedVectorDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import com.svartifoss.snfell.R
import kotlin.math.roundToInt

/**
 * What [WelcomeIntro] draws between the photo and the words: the opening's background, its moving
 * strokes in the middle, and the logo on its way up.
 *
 * The logo is drawn from its outlines and not as a scaled picture, so it is as sharp at the size of
 * the opening as at the size it lands on.
 */
@SuppressLint("ViewConstructor")
internal class WelcomeIntroView(context: Context, curtain: Int, private val accent: Int) : FrameLayout(context) {

    /** The opening's background, drawn over the photo until the logo leaves. A system splash decides
     *  its own, and this goes on with it. */
    var curtain: Int = curtain
        set(value) {
            field = value
            invalidate()
        }

    val strokes: AnimatedVectorDrawable =
            (context.getDrawable(R.drawable.traco) as AnimatedVectorDrawable).apply { setTint(accent) }

    /** The strokes of an opening of our own. A system splash brings its own, and this stays empty. */
    val loop = ImageView(context).also {
        addView(it, LayoutParams(strokes.intrinsicWidth, strokes.intrinsicHeight, Gravity.CENTER))
    }

    @SuppressLint("RestrictedApi") // The parser VectorDrawableCompat itself reads these with.
    private val outlines = listOf(R.string.traco_right, R.string.traco_middle, R.string.traco_note)
            .map { PathParser.createPathFromPathData(context.getString(it)) }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var frame = WelcomeIntroMotion.at(-1f)
    private var place: MarkPlace? = null

    init {
        setWillNotDraw(false)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    fun show(frame: WelcomeIntroFrame, place: MarkPlace) {
        this.frame = frame
        this.place = place
        loop.alpha = frame.loop
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (frame.curtain > 0f) canvas.drawColor(faded(curtain, frame.curtain))
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val place = place ?: return
        val color = ColorUtils.blendARGB(accent, Color.WHITE,
                WelcomeIntroMotion.white(frame.curtain, light = ColorUtils.calculateLuminance(curtain) > 0.5))
        val line = MarkPlace.LINE * (1f - frame.rise)
        canvas.save()
        canvas.translate(place.x, place.y)
        canvas.scale(place.unit, place.unit)
        canvas.translate(-MarkPlace.MIDDLE_X, -MarkPlace.MIDDLE_Y)
        if (frame.fill > 0f) {
            paint.style = Paint.Style.FILL
            paint.color = faded(color, frame.fill)
            outlines.forEach { canvas.drawPath(it, paint) }
        }
        // The logo at the top has no line around it, so the line thins away on the way there.
        if (frame.outline > 0f && line > THINNEST_LINE) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = line
            paint.color = faded(color, frame.outline)
            outlines.forEach { canvas.drawPath(it, paint) }
        }
        canvas.restore()
    }

    private fun faded(color: Int, alpha: Float) = ColorUtils.setAlphaComponent(color, (alpha * 255).roundToInt().coerceIn(0, 255))

    private companion object {
        /** Canvas draws a line of no width one pixel wide. */
        const val THINNEST_LINE = 0.05f
    }
}
