package com.svartifoss.snfell.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ReplacementSpan
import androidx.core.content.ContextCompat
import com.svartifoss.snfell.BuildConfig
import com.svartifoss.snfell.R

/** An installed version with its version code set apart as code, the way Markdown marks it. */
object VersionLabel {
    fun of(context: Context, name: String, code: Int?): CharSequence {
        val label = SpannableStringBuilder(name)
        if (code != null) {
            label.append(' ')
            val start = label.length
            label.append(code.toString())
            label.setSpan(CodePill(ContextCompat.getColor(context, R.color.lyra_divider),
                    context.resources.displayMetrics.density),
                    start, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return label
    }

    /** The Play Store build is the app itself, so only the GitHub one says where it came from. */
    fun phone(context: Context): CharSequence {
        val label = SpannableStringBuilder(of(context, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
        if (BuildConfig.FLAVOR != "play") label.append(" · GitHub")
        return label
    }
}

private class CodePill(private val fill: Int, private val density: Float) : ReplacementSpan() {
    private fun codePaint(paint: Paint) = Paint(paint).apply {
        typeface = Typeface.MONOSPACE
        textSize = paint.textSize * .9f
    }

    override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int,
                         fm: Paint.FontMetricsInt?): Int {
        if (fm != null) paint.getFontMetricsInt(fm)
        return (codePaint(paint).measureText(text, start, end) + 12 * density).toInt()
    }

    override fun draw(canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float,
                      top: Int, y: Int, bottom: Int, paint: Paint) {
        val code = codePaint(paint)
        val width = code.measureText(text, start, end) + 12 * density
        val box = RectF(x, y + code.ascent() - density, x + width, y + code.descent() + density)
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill }
        canvas.drawRoundRect(box, 5 * density, 5 * density, background)
        canvas.drawText(text, start, end, x + 6 * density, y.toFloat(), code)
    }
}
