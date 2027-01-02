package com.svartifoss.snfell.quickstart

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AnimatedVectorDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import com.svartifoss.snfell.R
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * What [WelcomeIntro] draws between the photo and the words: the opening's background, its moving
 * strokes in the middle, and the logo on its way up.
 *
 * The logo is drawn from its outlines at every size it passes through, into a small picture of its
 * own first, which is how Android draws a vector. A vector made smaller would blur, and the same
 * outlines drawn straight on the screen come out with rough edges that change when it lands.
 */
@SuppressLint("ViewConstructor")
internal class WelcomeIntroView(context: Context, curtain: Int, private val accent: Int) : FrameLayout(context) {

    /** The opening's background, drawn over the photo until the logo leaves. A system splash decides
     *  its own, and this goes on with it. */
    var curtain: Int = curtain
        set(value) {
            field = value
            light = isLight(value)
            invalidate()
        }
    private var light = isLight(curtain)

    val strokes: AnimatedVectorDrawable =
            (context.getDrawable(R.drawable.traco) as AnimatedVectorDrawable).apply { setTint(accent) }

    /** The strokes of an opening of our own. A system splash brings its own, and this stays empty. */
    val loop = ImageView(context).also {
        addView(it, LayoutParams(strokes.intrinsicWidth, strokes.intrinsicHeight, Gravity.CENTER))
    }

    @SuppressLint("RestrictedApi") // The parser VectorDrawableCompat itself reads these with.
    private val outlines = listOf(R.string.traco_right, R.string.traco_middle, R.string.traco_note)
            .map { PathParser.createPathFromPathData(context.getString(it)) }

    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val ink = Paint()
    private val source = Rect()
    private val target = Rect()
    private var picture: Bitmap? = null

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
        if (frame.outline <= 0f || place.unit <= 0f) return
        val reach = reachOf(place)
        // On whole pixels, with what is left over inside the picture, so it is never resampled.
        val left = floor(place.x).toInt() - reach
        val top = floor(place.y).toInt() - reach
        val picture = draw(frame, place, left, top, 2 * reach + 1)
        val whiteAt = { down: Float -> WelcomeIntroMotion.white(frame.curtain, light, down) }
        if (whiteAt(0f) == whiteAt(1f)) {
            ink.color = ColorUtils.blendARGB(accent, Color.WHITE, whiteAt(0f))
            canvas.drawBitmap(picture, left.toFloat(), top.toFloat(), ink)
            return
        }
        // The white on its way down: bands, each of one colour. Older Android versions draw a
        // picture like this in one colour only.
        for (band in 0 until BANDS) {
            val from = picture.height * band / BANDS
            val to = picture.height * (band + 1) / BANDS
            val down = ((from + to) / 2f - reach) / (2f * MarkPlace.MIDDLE_Y * place.unit) + 0.5f
            ink.color = ColorUtils.blendARGB(accent, Color.WHITE, whiteAt(down.coerceIn(0f, 1f)))
            source.set(0, from, picture.width, to)
            target.set(left, top + from, left + picture.width, top + to)
            canvas.drawBitmap(picture, source, target, ink)
        }
    }

    /** Draws the logo at [place] once where nobody sees it. The first time takes the longest, and
     *  while the strokes move there is time for it. */
    fun prepare(place: MarkPlace) {
        if (place.unit <= 0f) return
        val reach = reachOf(place)
        draw(WelcomeIntroMotion.at(WelcomeIntroMotion.CLOSE_MS + 50f), place,
                floor(place.x).toInt() - reach, floor(place.y).toInt() - reach, 2 * reach + 1)
    }

    private fun reachOf(place: MarkPlace) = ceil(MarkPlace.REACH * place.unit).toInt() + 1

    /** The logo at [place], in a picture whose corner is at [left] and [top]. */
    private fun draw(frame: WelcomeIntroFrame, place: MarkPlace, left: Int, top: Int, side: Int): Bitmap {
        // The first one is the largest: the logo only gets smaller.
        val picture = this.picture?.takeIf { it.width >= side }
                ?: Bitmap.createBitmap(side, side, Bitmap.Config.ALPHA_8).also {
                    it.density = Bitmap.DENSITY_NONE
                    this.picture = it
                }
        picture.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(picture)
        canvas.translate(place.x - left, place.y - top)
        canvas.scale(place.unit, place.unit)
        canvas.translate(-MarkPlace.MIDDLE_X, -MarkPlace.MIDDLE_Y)
        if (frame.fill > 0f) {
            pen.style = Paint.Style.FILL
            pen.color = faded(Color.BLACK, frame.fill)
            outlines.forEach { canvas.drawPath(it, pen) }
        }
        // The logo at the top has no line around it, so the line thins away on the way there.
        val line = MarkPlace.LINE * (1f - frame.rise)
        if (line > THINNEST_LINE) {
            pen.style = Paint.Style.STROKE
            pen.strokeWidth = line
            pen.color = faded(Color.BLACK, frame.outline)
            outlines.forEach { canvas.drawPath(it, pen) }
        }
        return picture
    }

    private fun isLight(color: Int) = ColorUtils.calculateLuminance(color) > 0.5

    private fun faded(color: Int, alpha: Float) = ColorUtils.setAlphaComponent(color, (alpha * 255).roundToInt().coerceIn(0, 255))

    private companion object {
        /** Canvas draws a line of no width one pixel wide. */
        const val THINNEST_LINE = 0.05f

        /** Enough that two colours side by side cannot be told apart. */
        const val BANDS = 40
    }
}
