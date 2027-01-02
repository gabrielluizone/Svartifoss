package com.svartifoss.snfell.view.buttonconfig

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.GestureFigure
import com.svartifoss.snfell.common.GesturePlace
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.settings.PhoneTheme

/**
 * A small watch that lights the input being set up, so its place is seen and not read. Light in the
 * light theme and black in the dark one, as the watch behind this window in Controls.
 */
class InputPlaceView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : View(context, attrs) {
    private val glass = if (PhoneTheme.isDark(context)) GestureFigure.Glass.BLACK else lightGlass()
    private val figure = GestureFigure(glass)
    private var place: GesturePlace? = null
    private var accent = 0

    /** [accent] is moved until it can be read on the watch. */
    fun show(input: ButtonInfo, accent: Int) {
        place = GesturePlace.of(input)
        this.accent = SvtfsAccent.contrastSafe(accent, glass.body, minimumContrast = 4.5)
        invalidate()
    }

    /** The page colour, because the window is a shade darker, with marks as strong as on black. */
    private fun lightGlass(): GestureFigure.Glass {
        val body = ContextCompat.getColor(context, R.color.svtfs_background)
        val ink = ContextCompat.getColor(context, R.color.controls_watch_ink)
        fun mark(strength: Float) = ColorUtils.blendARGB(body, ink, strength)
        return GestureFigure.Glass(body, rim = mark(0.35f), content = mark(0.48f), buttons = mark(0.23f))
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        figure.draw(
                canvas, (width - size) / 2f, (height - size) / 2f, size, place,
                accent = accent, showsPlayer = true)
    }
}
