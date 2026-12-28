package com.svartifoss.snfell.common

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The cover shape of a layout without a shape setting of its own, [MiscPreferences.WEAR_COVER_SHAPE]:
 * which layouts take it, and whether it cuts a window of theirs or the picture behind the text.
 */
object CoverCut {
    /** [MiscPreferences.WEAR_COVER_SHAPE] for the layout as it was drawn. */
    const val AS_DESIGNED = "follow"

    /** Layouts whose cover has a shape setting of its own, or is drawn in a way of its own. */
    private val OWN = setOf("carousel", "note", "chat", "metadata", "vinyl", "halo", "depth")

    /** Layouts other than the drawn ones that show the cover in a window of their own. */
    private val WINDOWED = setOf("frame", "ribbon")

    fun isOffered(face: String): Boolean = face !in OWN

    fun hasWindow(face: String): Boolean =
            face in WINDOWED || SceneFaces.of(face)?.hasCoverWindow == true

    /** The shape that [value] asks of [face], or null for the layout as it was designed. */
    fun shapeOf(face: String, value: String?): CoverShape? =
            CoverShape.parse(value).takeIf { isOffered(face) }

    /** How far the outline of [shape] reaches from the middle of its square, as a part of the side. */
    fun reach(shape: CoverShape): Float = when {
        shape.isLobed || shape.isMoon -> .5f
        shape.isSuperellipse -> (.5 * sqrt(2.0) * 2.0.pow(-1.0 / Superellipse.EXPONENT)).toFloat()
        // The farthest point lies in the sharpest corner.
        else -> minOf(shape.topLeft, shape.topRight, shape.bottomRight, shape.bottomLeft)
                .let { corner -> sqrt(2f) * (.5f - corner) + corner }
    }

    /** The square whose [shape] touches the disc of [radius] around [x], [y] from inside. */
    fun inDisc(shape: CoverShape, x: Float, y: Float, radius: Float): RectF {
        val half = radius / reach(shape) / 2f
        return RectF(x - half, y - half, x + half, y + half)
    }

    /** [shape] in the disc of [radius] around [x], [y], its square [outset] wider all round. */
    fun discPath(shape: CoverShape, x: Float, y: Float, radius: Float, outset: Float = 0f): Path =
            CoverShapePaths.path(shape, inDisc(shape, x, y, radius).apply { inset(-outset, -outset) })
}

/**
 * Darkens what lies outside a [CoverShape] on a round screen, as the Cookie layout cuts its cover,
 * for a layout without a window of its own. One is kept for each place that draws it.
 */
class CoverFrame {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt() }
    private val moon = MoonShadow()
    private val around = Path()
    private val box = RectF()
    private var made: CoverShape? = null
    private var madeSize = 0f

    /**
     * On a screen [size] wide whose corner is at 0, 0. [heard] says how much of a moon is lit, and
     * [alpha] is for a drawable that fades.
     */
    fun draw(canvas: Canvas, shape: CoverShape, size: Float, heard: Float, alpha: Int = 255) {
        if (shape != made || size != madeSize) {
            made = shape
            madeSize = size
            box.set(CoverCut.inDisc(shape, size / 2f, size / 2f, size * EDGE))
            around.rewind()
            around.fillType = Path.FillType.EVEN_ODD
            around.addRect(0f, 0f, size, size, Path.Direction.CW)
            around.addPath(CoverShapePaths.path(shape, box))
        }
        if (shape.isMoon) {
            // A little wider than the cut, or a bright hair is left along the dark side.
            box.inset(-1f, -1f)
            moon.draw(canvas, box, heard)
            box.inset(1f, 1f)
        }
        paint.alpha = alpha
        canvas.drawPath(around, paint)
    }

    private companion object {
        /** How far the shape reaches, as a part of the screen's width: what Cookie leaves. */
        const val EDGE = 110f / 225f
    }
}
