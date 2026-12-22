package com.svartifoss.snfell.watch.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

/**
 * Gives the mini buttons a finger-sized target without drawing them any larger.
 *
 * They are 46 by 38 dp at most and shrink on a small watch, while a touch target should be 48 by
 * 48. A touch that just missed one also ran whatever the quadrant underneath does. This view sits
 * under the face and right above the gesture layer, so it is only asked about touches that no
 * button, face control or centre zone wanted: the extra room never comes out of a control the face
 * draws beside the row.
 *
 * A touch it claims reaches the button as if it had landed in the middle, so the press colour, the
 * long press and the click stay the button's own. The stream also goes to [touchObserver], for the
 * reason [ClaimedGestureHost] has one: a swipe may start here.
 */
class MiniButtonTouchArea @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    var buttons: () -> List<View> = { emptyList() }
    var touchObserver: ((MotionEvent) -> Unit)? = null

    private val minimum = TouchTargets.MIN_DP * resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val point = FloatArray(2)
    private val inverse = Matrix()
    private var target: View? = null

    // The buttons are the controls, and they are where accessibility services look for them.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) target = buttonAt(event)
        val button = target ?: return false
        deliver(button, event)
        touchObserver?.invoke(event)
        if (event.actionMasked == MotionEvent.ACTION_UP ||
                event.actionMasked == MotionEvent.ACTION_CANCEL) {
            target = null
        }
        return true
    }

    private fun buttonAt(event: MotionEvent): View? {
        val shown = buttons().filter { it.isShown }
        return TouchTargets.nearest(shown.map { spotOn(it, event) }, minimum)?.let(shown::get)
    }

    /** A copy, because the observer reads the original afterwards. Once the finger leaves the
     *  target the button is told it is outside, which is how a swipe cancels its press. */
    private fun deliver(button: View, event: MotionEvent) {
        val inside = spotOn(button, event)?.let { TouchTargets.contains(it, minimum, slop) } == true
        val copy = MotionEvent.obtain(event)
        if (inside) copy.setLocation(button.width / 2f, button.height / 2f)
        else copy.setLocation(-2f * slop, -2f * slop)
        button.dispatchTouchEvent(copy)
        copy.recycle()
    }

    /** The touch in the button's own coordinates. The buttons are moved, tilted and scaled by the
     *  placement code, and so is their row, so every parent up to the shared one is undone. */
    private fun spotOn(button: View, event: MotionEvent): TouchTargets.Spot? {
        if (button.width == 0 || button.height == 0) return null
        point[0] = event.x + left
        point[1] = event.y + top
        var scale = 1f
        val chain = generateSequence(button) { it.parent as? View }.takeWhile { it !== parent }.toList()
        for (view in chain.asReversed()) {
            val container = view.parent as? View
            point[0] += (container?.scrollX ?: 0) - view.left
            point[1] += (container?.scrollY ?: 0) - view.top
            if (!view.matrix.isIdentity) {
                if (!view.matrix.invert(inverse)) return null
                inverse.mapPoints(point)
                scale *= view.scaleX
            }
        }
        return TouchTargets.Spot(
                dx = (point[0] - button.width / 2f) * scale,
                dy = (point[1] - button.height / 2f) * scale,
                width = button.width * scale,
                height = button.height * scale)
    }
}
