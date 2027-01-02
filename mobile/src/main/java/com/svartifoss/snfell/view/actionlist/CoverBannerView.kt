package com.svartifoss.snfell.view.actionlist

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.ColorUtils
import com.svartifoss.snfell.view.settings.PhoneTheme

/** A whole cover across the page, running into it at the bottom so a name can be read there. */
class CoverBannerView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : AppCompatImageView(context, attrs) {
    private val fade = Paint()

    /** Square, as covers are. Only a screen too low for that and the rows below it cuts some off. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val tallest = (resources.displayMetrics.heightPixels * MAX_SCREEN_SHARE).toInt()
        setMeasuredDimension(width, minOf(width, tallest))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val page = PhoneTheme.background(context)
        // Measured from the bottom, where the name is. Everything above stays as it is.
        val top = h - FADE_DP * resources.displayMetrics.density
        fade.shader = LinearGradient(0f, top, 0f, h.toFloat(),
                intArrayOf(0, 90, 180, 235, 255).map { ColorUtils.setAlphaComponent(page, it) }.toIntArray(),
                floatArrayOf(0f, .25f, .48f, .72f, 1f), Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fade)
    }

    /** The average colour of the picture behind [mark], a view laid over this one. Null before
     *  there is a picture, or while nothing is laid out. */
    fun colorBehind(mark: View): Int? {
        val bitmap = (drawable as? BitmapDrawable)?.bitmap ?: return null
        if (width == 0 || mark.width == 0) return null
        val toPicture = Matrix()
        if (!imageMatrix.invert(toPicture)) return null
        val area = RectF(mark.left.toFloat(), mark.top.toFloat(), mark.right.toFloat(), mark.bottom.toFloat())
        area.offset(-left.toFloat(), -top.toFloat())
        toPicture.mapRect(area)
        // The matrix speaks of the drawable, whose size follows the density of its bitmap.
        val scaleX = bitmap.width / drawable.intrinsicWidth.toFloat()
        val scaleY = bitmap.height / drawable.intrinsicHeight.toFloat()
        var red = 0
        var green = 0
        var blue = 0
        for (row in 0 until ROWS) for (column in 0 until COLUMNS) {
            val x = (area.left + area.width() * (column + .5f) / COLUMNS) * scaleX
            val y = (area.top + area.height() * (row + .5f) / ROWS) * scaleY
            val pixel = bitmap.getPixel(x.toInt().coerceIn(0, bitmap.width - 1), y.toInt().coerceIn(0, bitmap.height - 1))
            red += pixel shr 16 and 0xFF
            green += pixel shr 8 and 0xFF
            blue += pixel and 0xFF
        }
        val count = ROWS * COLUMNS
        return android.graphics.Color.rgb(red / count, green / count, blue / count)
    }

    private companion object {
        const val MAX_SCREEN_SHARE = .56f
        const val FADE_DP = 176f
        const val ROWS = 3
        const val COLUMNS = 12
    }
}

/** The artwork reaches the edges of both editors, including the rounded top corners. */
internal fun View.clipSheetCorners() {
    val radius = 28f * resources.displayMetrics.density
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height + radius.toInt(), radius)
    }
    clipToOutline = true
}

/** Keep the Done key and allow a long name to use a second line. */
internal fun EditText.editFrom(pencil: View) {
    setHorizontallyScrolling(false)
    maxLines = 2
    pencil.setOnClickListener {
        requestFocus()
        setSelection(text?.length ?: 0)
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
    }
}
