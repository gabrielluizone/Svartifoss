package com.svartifoss.snfell.watch.view.glass

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import com.svartifoss.snfell.common.MiniButtonForm
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.glass.GlassCut
import com.svartifoss.snfell.common.glass.GlassOrder
import com.svartifoss.snfell.common.glass.GlassPane
import com.svartifoss.snfell.common.glass.GlassPlace
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.glass.GlassStyle
import com.svartifoss.snfell.common.glass.GlassTint

/**
 * The background of a mini button in glass.
 *
 * The row can lie anywhere on the screen, with its buttons turned along the edge, and the glass
 * shows what is behind it there. So the drawable asks its [button] where it is whenever it is drawn.
 */
internal class GlassButtonDrawable(private val button: View) : Drawable() {
    private val pane = GlassPane()
    private val density = button.resources.displayMetrics.density
    private val corner = IntArray(2)
    private var look: Look? = null
    private var drawnAt: GlassPlace? = null
    private var strength = 255

    /** What is behind the button, softened for the style it has. Null until that is known. */
    var behind: GlassBehind? = null
        set(value) {
            if (field === value) return
            field = value
            invalidateSelf()
        }

    private data class Look(
            val style: GlassStyle, val tint: GlassTint, val corners: List<Float>, val form: MiniButtonForm?
    )

    /** [corners] are the radii in dp, clockwise from the top left. A button that is no rectangle has a
     *  [form] instead. */
    fun show(style: GlassStyle, tint: GlassTint, corners: List<Float>, form: MiniButtonForm?) {
        val next = Look(style, tint, corners, form)
        if (next == look) return
        look = next
        invalidateSelf()
    }

    /**
     * Draws the glass again when its button lies somewhere else than when it was last drawn. A view
     * that is only moved is not drawn again by itself.
     */
    fun follow() {
        // A button that swells under the finger moves its corners too, and still shows the same.
        if (drawnAt != null && button.scaleX == 1f && place() != drawnAt) invalidateSelf()
    }

    private fun place(): GlassPlace {
        button.getLocationInWindow(corner)
        var degrees = 0f
        var view: View? = button
        while (view != null) {
            degrees += view.rotation
            view = view.parent as? View
        }
        return GlassPlace(corner[0] / density, corner[1] / density, degrees)
    }

    override fun draw(canvas: Canvas) {
        val look = look ?: return
        if (bounds.isEmpty) return
        val place = place()
        drawnAt = place
        val (topLeft, topRight, bottomRight, bottomLeft) = look.corners
        val shape = look.form?.shape ?: GlassShape(0f, 0f, bounds.width() / density, bounds.height() / density,
                topLeft, topRight, bottomRight, bottomLeft)
        val turn = look.form?.degrees ?: 0f
        pane.prepare(GlassOrder(look.style, GlassCut(shape), listOf(look.tint),
                place.turned(turn, shape.centerX, shape.centerY)), behind)
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(density, density)
        canvas.rotate(turn, shape.centerX, shape.centerY)
        pane.draw(canvas, strength / 255f)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {
        if (strength == alpha) return
        strength = alpha
        invalidateSelf()
    }

    override fun getAlpha(): Int = strength

    // The colours come from the tint and the cover.
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
