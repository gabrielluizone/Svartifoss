package com.svartifoss.snfell.view.buttonconfig

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import com.svartifoss.snfell.common.GestureFigure
import com.svartifoss.snfell.common.GesturePlace
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo

/** A small watch that lights the input being set up, so its place is seen and not read. */
class InputPlaceView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : View(context, attrs) {
    private val figure = GestureFigure()
    private var place: GesturePlace? = null
    private var accent = 0

    fun show(input: ButtonInfo, accent: Int) {
        place = GesturePlace.of(input)
        this.accent = accent
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        figure.draw(
                canvas, (width - size) / 2f, (height - size) / 2f, size, place,
                accent = accent, showsPlayer = true)
    }
}
