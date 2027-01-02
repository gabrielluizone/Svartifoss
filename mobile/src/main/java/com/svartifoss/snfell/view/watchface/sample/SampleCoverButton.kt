package com.svartifoss.snfell.view.watchface.sample

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.view.ViewCompat
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.animationsEnabled
import com.svartifoss.snfell.view.settings.PhoneTheme
import kotlin.math.max
import kotlin.math.min

/**
 * The covers beside a preview of the watch, as a small pile: the one the preview is drawn on lies
 * on top and the one a tap brings up shows under it. The arrow on its corner says that there are
 * more. It knows nothing of songs; whoever owns the preview hands it both pictures.
 */
class SampleCoverButton @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : View(context, attrs) {

    private var top: Bitmap? = null
    private var under: Bitmap? = null

    /** The cover on its way off the pile, and how far it is. */
    private var leaving: Bitmap? = null
    private var turned = 1f
    private var turning: ValueAnimator? = null

    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val card = RectF()
    private val fit = Matrix()
    private val arrow = Path()

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.preview_cover_change)
    }

    /** [name] is what the preview shows now, for a screen reader. */
    fun show(cover: Bitmap?, next: Bitmap?, name: String) {
        ViewCompat.setStateDescription(this, name)
        if (cover === top && next === under) return
        val changed = top != null && cover !== top
        leaving = top.takeIf { changed }
        top = cover
        under = next
        turning?.cancel()
        if (changed && isLaidOut && isShown && animationsEnabled(context)) {
            turning = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = TURN_MS
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    turned = it.animatedValue as Float
                    if (turned >= 1f) leaving = null
                    invalidate()
                }
                start()
            }
        } else {
            turned = 1f
            leaving = null
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        turning?.cancel()
        turned = 1f
        leaving = null
        super.onDetachedFromWindow()
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        animate().scaleX(if (isPressed) PRESSED else 1f).scaleY(if (isPressed) PRESSED else 1f)
                .setDuration(PRESS_MS).start()
    }

    override fun onDraw(canvas: Canvas) {
        val side = min(width, height).toFloat()
        if (side <= 0f) return
        val mirrored = layoutDirection == LAYOUT_DIRECTION_RTL
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        if (mirrored) canvas.scale(-1f, 1f)
        // The cover that was under the pile has come up to the top of it.
        drawCard(canvas, under, side, mirrored, x = .11f, y = -.10f, degrees = 13f, alpha = turned)
        drawCard(canvas, top, side, mirrored, x = .11f - .15f * turned, y = -.10f + .13f * turned,
                degrees = 13f - 19f * turned, alpha = 1f)
        leaving?.let {
            drawCard(canvas, it, side, mirrored, x = -.04f - .34f * turned, y = .03f + .06f * turned,
                    degrees = -6f - 16f * turned, alpha = 1f - turned)
        }
        drawArrow(canvas, side)
        canvas.restore()
    }

    private fun drawCard(
            canvas: Canvas, cover: Bitmap?, side: Float, mirrored: Boolean,
            x: Float, y: Float, degrees: Float, alpha: Float
    ) {
        val half = side * CARD / 2f
        val corner = half * .44f
        canvas.save()
        canvas.translate(x * side, y * side)
        canvas.rotate(degrees)
        // The page shows as an edge between the covers, and between the pile and the watch.
        inkPaint.style = Paint.Style.FILL
        inkPaint.color = page()
        inkPaint.alpha = (alpha * 255f).toInt()
        val edge = side * EDGE
        card.set(-half - edge, -half - edge, half + edge, half + edge)
        canvas.drawRoundRect(card, corner + edge, corner + edge, inkPaint)
        card.set(-half, -half, half, half)
        if (cover != null && !cover.isRecycled) {
            val scale = max(half * 2f / cover.width, half * 2f / cover.height)
            fit.setScale(if (mirrored) -scale else scale, scale, cover.width / 2f, cover.height / 2f)
            fit.postTranslate(-cover.width / 2f, -cover.height / 2f)
            cardPaint.shader = BitmapShader(cover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    .apply { setLocalMatrix(fit) }
            cardPaint.alpha = (alpha * 255f).toInt()
            canvas.drawRoundRect(card, corner, corner, cardPaint)
            cardPaint.shader = null
        }
        canvas.restore()
    }

    private fun drawArrow(canvas: Canvas, side: Float) {
        val x = side * .24f
        val y = side * .24f
        val radius = side * .15f
        inkPaint.style = Paint.Style.FILL
        inkPaint.color = page()
        canvas.drawCircle(x, y, radius + side * EDGE, inkPaint)
        val accent = SvtfsAccent.resolve(context)
        inkPaint.color = accent
        canvas.drawCircle(x, y, radius, inkPaint)
        inkPaint.style = Paint.Style.STROKE
        inkPaint.strokeCap = Paint.Cap.ROUND
        inkPaint.strokeJoin = Paint.Join.ROUND
        inkPaint.strokeWidth = side * .042f
        inkPaint.color = SvtfsAccent.foregroundFor(accent)
        arrow.rewind()
        arrow.moveTo(x - radius * .2f, y - radius * .44f)
        arrow.lineTo(x + radius * .26f, y)
        arrow.lineTo(x - radius * .2f, y + radius * .44f)
        canvas.drawPath(arrow, inkPaint)
    }

    private fun page(): Int = PhoneTheme.background(context)

    private companion object {
        const val TURN_MS = 260L
        const val PRESS_MS = 90L
        const val PRESSED = .92f

        /** A cover's side, and the page's edge round it, as shares of the button. */
        const val CARD = .56f
        const val EDGE = .035f
    }
}
