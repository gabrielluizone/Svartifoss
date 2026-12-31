package com.svartifoss.snfell.view.credits

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable

/**
 * Initials in a filled circle, for a credits row whose person or site has no picture bundled in
 * the app: the photographers (Unsplash's images could not be fetched to bundle) and LRCLIB.
 * The circle takes the accent; the letters take whichever of black or white reads on it.
 */
internal class CreditAvatar(
        private val letters: String,
        fill: Int,
        ink: Int,
        typeface: Typeface?
) : Drawable() {

    private val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        textAlign = Paint.Align.CENTER
        this.typeface = typeface ?: Typeface.DEFAULT_BOLD
    }

    private val box = android.graphics.Rect()

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        val size = minOf(bounds.width(), bounds.height()).toFloat()
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        canvas.drawCircle(cx, cy, size / 2f, circle)
        text.textSize = size * (if (letters.length > 1) 0.38f else 0.46f)
        // Centre on the letters themselves (capitals have no descender), not on the font's line box.
        text.getTextBounds(letters, 0, letters.length, box)
        canvas.drawText(letters, cx, cy - box.exactCenterY(), text)
    }

    override fun setAlpha(alpha: Int) {
        circle.alpha = alpha
        text.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        circle.colorFilter = colorFilter
        text.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** The letters a [CreditAvatar] shows. */
internal object CreditInitials {
    /** "Filip Kvasnak" → "FK", "chmyphotography" → "C", "LRCLIB" → "L". */
    fun of(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(1).uppercase()
            else -> (words.first().take(1) + words.last().take(1)).uppercase()
        }
    }
}
