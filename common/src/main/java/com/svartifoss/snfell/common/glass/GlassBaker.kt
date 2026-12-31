package com.svartifoss.snfell.common.glass

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Where the coordinates of a cut start on the screen, in dp, and how far they are turned. */
data class GlassPlace(val x: Float, val y: Float, val degrees: Float = 0f) {

    /** The place of a cut that is turned by [more] degrees around a point of it. */
    fun turned(more: Float, aroundX: Float, aroundY: Float): GlassPlace {
        if (more == 0f) return this
        fun corner(turn: Float): Pair<Float, Float> {
            val angle = Math.toRadians(turn.toDouble())
            val c = cos(angle).toFloat()
            val s = sin(angle).toFloat()
            return c * aroundX - s * aroundY to s * aroundX + c * aroundY
        }
        val (fromX, fromY) = corner(degrees)
        val (toX, toY) = corner(degrees + more)
        return GlassPlace(x + fromX - toX, y + fromY - toY, degrees + more)
    }

    companion object {
        /** The cut is given in the coordinates of the screen itself. */
        val SCREEN = GlassPlace(0f, 0f)
    }
}

/** Everything that decides how a sheet of glass looks, apart from the picture behind it. */
data class GlassOrder(
        val style: GlassStyle,
        val cut: GlassCut,
        /** One for each piece of the cut. */
        val tints: List<GlassTint>,
        val place: GlassPlace = GlassPlace.SCREEN
)

/**
 * Works out what a sheet of glass looks like, as small pictures with one pixel for each dp.
 *
 * The bend of the glass is the slope of its own edge: the nearer a point is to the edge, the
 * further inwards it shows the picture from. That needs nothing but the distance to the edge, so it
 * works on every version of Android, on both apps and in a plain test, where a shader on the
 * graphics chip would need Android 13. What has to be sharp, the outline and the line of light, is
 * drawn over these pictures as a path, or worked out by [GlassCutter] while the glass parts.
 *
 * One baker is used again and again, so a frame of an animation allocates almost nothing.
 */
class GlassBaker {
    var left = 0
        private set
    var top = 0
        private set
    var width = 0
        private set
    var height = 0
        private set

    /** The glass itself, opaque. It reaches a little past the outline that cuts it. */
    var body = IntArray(0)
        private set

    /** White, as strong as the light along the edge is at that point. */
    var light = IntArray(0)
        private set

    /** The distance to the edge at every pixel, for [GlassCutter] while the glass parts. */
    internal var field = FloatArray(0)
        private set

    /** The shadow, with one pixel for two dp. */
    var shadow = IntArray(0)
        private set
    var shadowLeft = 0
        private set
    var shadowTop = 0
        private set
    var shadowWidth = 0
        private set
    var shadowHeight = 0
        private set

    // The cut, taken apart into numbers.
    private var recipe = GlassStyle.CLEAR.recipe
    private var parted = 1f
    private var cutTop = 0f
    private var cutHeight = 1f
    private val thick = FloatArray(MAX_PIECES)

    // The pieces stand beside one another, so what a column of pixels is made of is worked out once.
    private var columnRed = FloatArray(0)
    private var columnGreen = FloatArray(0)
    private var columnBlue = FloatArray(0)
    private var columnOwn = FloatArray(0)
    private var columnFrom = FloatArray(0)

    // One row of pixels on its way through bakeColumns().
    private var distances = FloatArray(0)
    private var distancesOfWhole = FloatArray(0)
    private var us = FloatArray(0)
    private var vs = FloatArray(0)
    private var pullUs = FloatArray(0)
    private var pullVs = FloatArray(0)
    private var outXs = FloatArray(0)
    private var outYs = FloatArray(0)
    private var outXsOfWhole = FloatArray(0)
    private var outYsOfWhole = FloatArray(0)
    private var glows = FloatArray(0)
    private var seen = IntArray(0)

    // The picture behind it and how a point of the cut is found in it.
    private var behind = GlassBehind.plain(0)
    private var placeX = 0f
    private var placeY = 0f
    private var turnCos = 1f
    private var turnSin = 0f

    private val samples = LongArray(SAMPLES * SAMPLES)
    private val slope = FloatArray(2)

    fun bake(order: GlassOrder, picture: GlassBehind) {
        val cut = order.cut
        val pieces = cut.pieces
        require(pieces.size <= MAX_PIECES && pieces.size == order.tints.size)
        recipe = order.style.recipe
        behind = picture
        placeX = order.place.x
        placeY = order.place.y
        val turn = Math.toRadians(order.place.degrees.toDouble())
        turnCos = cos(turn).toFloat()
        turnSin = sin(turn).toFloat()
        parted = if (cut.whole == null) 1f else cut.parted.coerceIn(0f, 1f)
        cutTop = cut.top
        cutHeight = cut.bottom - cut.top

        left = floor(cut.left).toInt() - MARGIN
        top = floor(cut.top).toInt() - MARGIN
        width = ceil(cut.right).toInt() + MARGIN - left
        height = ceil(cut.bottom).toInt() + MARGIN - top
        val size = width * height
        if (body.size < size) {
            body = IntArray(size)
            light = IntArray(size)
        }
        body.fill(0, 0, size)
        light.fill(0, 0, size)
        if (parted < 1f && field.size < size) field = FloatArray(size)

        fillColumns(order)
        for (i in pieces.indices) bakeColumns(pieces[i], cut.whole,
                if (i == 0) 0 else columnAt(cut.border(i - 1)),
                if (i == pieces.lastIndex) width else columnAt(cut.border(i)))
        bakeShadow(cut)
    }

    /** The first column whose middle lies past [x]. */
    private fun columnAt(x: Float): Int = ceil(x - left - .5f).toInt().coerceIn(0, width)

    /** What does not change from the top of the glass to its foot: its colour and its thickness. */
    private fun fillColumns(order: GlassOrder) {
        if (columnRed.size < width) {
            val room = max(width, LEAST_ROOM)
            columnRed = FloatArray(room)
            columnGreen = FloatArray(room)
            columnBlue = FloatArray(room)
            columnOwn = FloatArray(room)
            columnFrom = FloatArray(room)
            distances = FloatArray(room)
            distancesOfWhole = FloatArray(room)
            us = FloatArray(room)
            vs = FloatArray(room)
            pullUs = FloatArray(room)
            pullVs = FloatArray(room)
            outXs = FloatArray(room)
            outYs = FloatArray(room)
            outXsOfWhole = FloatArray(room)
            outYsOfWhole = FloatArray(room)
            glows = FloatArray(room)
            seen = IntArray(room)
        }
        val cut = order.cut
        val pieces = cut.pieces
        // One piece has one thickness, and each part of it gets its own as it leaves.
        var thickest = 0f
        for (i in pieces.indices) {
            thick[i] = thicknessFor(pieces[i], order.tints[i])
            thickest = max(thickest, thick[i])
        }
        // The less they have parted, the more softly their colours run into each other.
        val mingle = if (parted >= 1f) 0f else MINGLE + MINGLES_MORE * (1f - parted)
        val enlarged = 1f / recipe.zoom - 1f
        val middleOfAll = cut.whole?.centerX ?: 0f
        var near = 0
        for (column in 0 until width) {
            val x = left + column + .5f
            while (near < pieces.lastIndex && x >= cut.border(near)) near++
            var other = near
            var shared = 0f
            if (mingle > 0f) {
                if (near > 0) {
                    other = near - 1
                    shared = .5f - (x - cut.border(near - 1)) / mingle
                }
                if (near < pieces.lastIndex) {
                    val ofNext = .5f - (cut.border(near) - x) / mingle
                    if (ofNext > shared) {
                        other = near + 1
                        shared = ofNext
                    }
                }
                shared = max(0f, shared)
            }
            val color = GlassTint.mix(order.tints[near].shownColor, order.tints[other].shownColor, shared)
            columnRed[column] = (color shr 16 and 0xFF).toFloat()
            columnGreen[column] = (color shr 8 and 0xFF).toFloat()
            columnBlue[column] = (color and 0xFF).toFloat()
            val own = thick[near] + (thick[other] - thick[near]) * shared
            columnOwn[column] = thickest + (own - thickest) * parted
            val middle = pieces[near].centerX +
                    (pieces[other].centerX - pieces[near].centerX) * shared
            columnFrom[column] = x + enlarged * (x - middleOfAll - (middle - middleOfAll) * parted)
        }
    }

    /**
     * Works out the columns that belong to one piece, row by row and each row in four short passes:
     * how far every pixel is from the edge, where in the picture it looks, what it sees there and
     * what the glass makes of it. One pass that does it all is twice as slow on a watch, since the
     * processor cannot keep that many numbers at hand.
     */
    private fun bakeColumns(piece: GlassShape, whole: GlassShape?, first: Int, last: Int) {
        val joined = whole?.takeIf { parted < 1f }
        var bevel = bevelOf(piece)
        var middleY = piece.centerY
        if (joined != null) {
            bevel = bevelOf(joined) + (bevel - bevelOf(joined)) * parted
            middleY = joined.centerY + (middleY - joined.centerY) * parted
        }
        val deepest = -max(bevel, LIT_DEPTH)
        val enlarged = 1f / recipe.zoom - 1f
        for (row in 0 until height) {
            val y = top + row + .5f
            fillDistances(piece, y, first, last, left + .5f, 1f, distances)
            if (joined != null) {
                fillDistances(joined, y, first, last, left + .5f, 1f, distancesOfWhole)
                part(first, last)
                distances.copyInto(field, row * width + first, first, last)
            }
            // The glass covers one stretch of the row, and the flat part of it is one stretch too.
            var from = first
            while (from < last && distances[from] > OUTSIDE) from++
            var to = last
            while (to > from && distances[to - 1] > OUTSIDE) to--
            if (from == to) continue
            var flatFrom = from
            while (flatFrom < to && distances[flatFrom] > deepest) flatFrom++
            var flatTo = to
            while (flatTo > flatFrom && distances[flatTo - 1] > deepest) flatTo--

            val fromY = y + enlarged * (y - middleY)
            val shine = shineAt(y)
            aim(from, to, fromY, shine)
            if (from < flatFrom) bend(piece, joined, y, row, from, flatFrom, bevel)
            if (flatTo < to) bend(piece, joined, y, row, flatTo, to, bevel)
            see(from, to)
            if (recipe.split > 0f) {
                split(from, flatFrom)
                split(flatTo, to)
            }
            color(row * width, from, to)
        }
    }

    /** The distances of a row to the edge of [shape], as [GlassShape.distance] gives them. */
    private fun fillDistances(
            shape: GlassShape, y: Float, first: Int, last: Int, start: Float, step: Float, into: FloatArray
    ) {
        if (shape.lobes != null) {
            for (column in first until last) into[column] = shape.distance(start + step * column, y)
            return
        }
        val below = y >= shape.centerY
        val middle = ceil((shape.centerX - start) / step).toInt().coerceIn(first, last)
        val aboveY = abs(y - shape.centerY) - shape.height / 2f
        // To the left of its middle the edge comes nearer to the left, and then to the right.
        val cornerLeft = min(shape.half, if (below) shape.bottomLeft else shape.topLeft)
        side(first, middle, shape.centerX - shape.width / 2f + cornerLeft - start, -step,
                aboveY + cornerLeft, cornerLeft, into)
        val cornerRight = min(shape.half, if (below) shape.bottomRight else shape.topRight)
        side(middle, last, start - shape.centerX - shape.width / 2f + cornerRight, step,
                aboveY + cornerRight, cornerRight, into)
    }

    private fun side(
            first: Int, last: Int, start: Float, step: Float, overY: Float, corner: Float, into: FloatArray
    ) {
        if (overY <= 0f) {
            for (column in first until last) into[column] = max(start + step * column, overY) - corner
        } else {
            val squared = overY * overY
            for (column in first until last) {
                val overX = start + step * column
                into[column] = (if (overX > 0f) sqrt(overX * overX + squared) else overY) - corner
            }
        }
    }

    private fun part(first: Int, last: Int) {
        val ofPiece = distances
        val ofWhole = distancesOfWhole
        val parted = parted
        for (column in first until last) {
            ofPiece[column] = ofWhole[column] + (ofPiece[column] - ofWhole[column]) * parted
        }
    }

    /** Where the pixels of a row look at the picture, as if the glass were flat. */
    private fun aim(first: Int, last: Int, fromY: Float, shine: Float) {
        val scale = behind.pixelsPerDp
        val startU = (placeX - turnSin * fromY) * scale - .5f
        val startV = (placeY + turnCos * fromY) * scale - .5f
        val stepU = turnCos * scale
        val stepV = turnSin * scale
        val froms = columnFrom
        val us = us
        val vs = vs
        val glows = glows
        for (column in first until last) {
            us[column] = startU + stepU * froms[column]
            vs[column] = startV + stepV * froms[column]
            glows[column] = shine
        }
    }

    /** Pulls them inwards where the glass curves, and works out the light along the edge. */
    private fun bend(
            piece: GlassShape, whole: GlassShape?, y: Float, row: Int, first: Int, last: Int, bevel: Float
    ) {
        fillSlopes(piece, y, first, last, outXs, outYs)
        if (whole != null) {
            fillSlopes(whole, y, first, last, outXsOfWhole, outYsOfWhole)
            partSlopes(first, last)
        }
        val scale = behind.pixelsPerDp
        val uOfX = turnCos * scale
        val uOfY = -turnSin * scale
        val vOfX = turnSin * scale
        val vOfY = turnCos * scale
        val pulled = recipe.bend * bevel / recipe.bevel
        val perDp = CURVE_STEPS / bevel
        val distances = distances
        val outXs = outXs
        val outYs = outYs
        val us = us
        val vs = vs
        val pullUs = pullUs
        val pullVs = pullVs
        val glows = glows
        for (column in first until last) {
            val at = max(0f, min(CURVE_STEPS, CURVE_STEPS + distances[column] * perDp)).toInt()
            val pull = pulled * curve[at]
            val pullU = (uOfX * outXs[column] + uOfY * outYs[column]) * pull
            val pullV = (vOfX * outXs[column] + vOfY * outYs[column]) * pull
            us[column] -= pullU
            vs[column] -= pullV
            pullUs[column] = pullU
            pullVs[column] = pullV
            glows[column] += edgeGlow[at]
        }
        val inRow = row * width
        for (column in first until last) {
            if (distances[column] >= -LIT_DEPTH) light[inRow + column] = lightFacing(outXs[column], outYs[column])
        }
    }

    /** The directions straight out along a row, as [GlassShape.slope] gives them. */
    private fun fillSlopes(
            shape: GlassShape, y: Float, first: Int, last: Int, xs: FloatArray, ys: FloatArray
    ) {
        if (shape.lobes != null) {
            for (column in first until last) {
                shape.slope(left + column + .5f, y, slope)
                xs[column] = slope[0]
                ys[column] = slope[1]
            }
            return
        }
        val below = y >= shape.centerY
        val outY = if (below) 1f else -1f
        val aboveY = abs(y - shape.centerY) - shape.height / 2f
        val middle = ceil(shape.centerX - left - .5f).toInt().coerceIn(first, last)
        val cornerLeft = min(shape.half, if (below) shape.bottomLeft else shape.topLeft)
        slopes(first, middle, shape.centerX - shape.width / 2f + cornerLeft - left - .5f, -1f,
                aboveY + cornerLeft, outY, xs, ys)
        val cornerRight = min(shape.half, if (below) shape.bottomRight else shape.topRight)
        slopes(middle, last, left + .5f - shape.centerX - shape.width / 2f + cornerRight, 1f,
                aboveY + cornerRight, outY, xs, ys)
    }

    private fun slopes(
            first: Int, last: Int, start: Float, step: Float, overY: Float, outY: Float,
            xs: FloatArray, ys: FloatArray
    ) {
        for (column in first until last) {
            val overX = start + step * column
            if (overX <= 0f && overY > 0f || overX <= overY && overY <= 0f) {
                xs[column] = 0f
                ys[column] = outY
            } else if (overY <= 0f) {
                xs[column] = step
                ys[column] = 0f
            } else {
                val length = 1f / sqrt(overX * overX + overY * overY)
                xs[column] = overX * length * step
                ys[column] = overY * length * outY
            }
        }
    }

    private fun partSlopes(first: Int, last: Int) {
        for (column in first until last) {
            val x = outXsOfWhole[column] + (outXs[column] - outXsOfWhole[column]) * parted
            val y = outYsOfWhole[column] + (outYs[column] - outYsOfWhole[column]) * parted
            val length = 1f / max(.01f, sqrt(x * x + y * y))
            outXs[column] = x * length
            outYs[column] = y * length
        }
    }

    /** The mean of the four pixels around each point. */
    private fun see(first: Int, last: Int) {
        val pixels = behind.pixels
        val wide = behind.width
        val lastU = behind.width - 1.001f
        val lastV = behind.height - 1.001f
        val us = us
        val vs = vs
        val seen = seen
        for (at in first until last) {
            val u = max(0f, min(lastU, us[at]))
            val v = max(0f, min(lastV, vs[at]))
            val column = u.toInt()
            val row = v.toInt()
            val across = ((u - column) * 256f).toInt()
            val down = ((v - row) * 256f).toInt()
            val fourth = across * down ushr 8
            val third = down - fourth
            val second = across - fourth
            val one = 256 - across - third
            val from = row * wide + column
            val a = pixels[from]
            val b = pixels[from + 1]
            val c = pixels[from + wide]
            val d = pixels[from + wide + 1]
            // Red and blue in one go, since there is room between them for what the sums carry over.
            val redBlue = (a and RED_BLUE) * one + (b and RED_BLUE) * second +
                    (c and RED_BLUE) * third + (d and RED_BLUE) * fourth
            val green = (a and GREEN) * one + (b and GREEN) * second +
                    (c and GREEN) * third + (d and GREEN) * fourth
            seen[at] = (redBlue ushr 8 and RED_BLUE) or (green ushr 8 and GREEN)
        }
    }

    /** Red is bent a little less than green, and blue a little more. The nearest pixel will do. */
    private fun split(first: Int, last: Int) {
        val split = recipe.split
        val pixels = behind.pixels
        val wide = behind.width
        val lastU = behind.width - .51f
        val lastV = behind.height - .51f
        val us = us
        val vs = vs
        val pullUs = pullUs
        val pullVs = pullVs
        val seen = seen
        for (column in first until last) {
            val apartU = pullUs[column] * split
            val apartV = pullVs[column] * split
            if (max(abs(apartU), abs(apartV)) < SPLIT_SEEN) continue
            val u = us[column] + .5f
            val v = vs[column] + .5f
            val red = pixels[max(0f, min(lastV, v + apartV)).toInt() * wide + max(0f, min(lastU, u + apartU)).toInt()]
            val blue = pixels[max(0f, min(lastV, v - apartV)).toInt() * wide + max(0f, min(lastU, u - apartU)).toInt()]
            seen[column] = (red and RED) or (seen[column] and GREEN) or (blue and BLUE)
        }
    }

    /** Stronger colours, a little milk, the glass's own colour over them and the light on top. */
    private fun color(row: Int, first: Int, last: Int) {
        val vivid = recipe.vivid
        val rest = 1f - vivid
        val seen = seen
        val body = body
        val glows = glows
        val owns = columnOwn
        val reds = columnRed
        val greens = columnGreen
        val blues = columnBlue
        for (column in first until last) {
            val color = seen[column]
            val red = (color shr 16 and 0xFF).toFloat()
            val green = (color shr 8 and 0xFF).toFloat()
            val blue = (color and 0xFF).toFloat()
            val grey = (.2126f * red + .7152f * green + .0722f * blue) * rest
            val dark = 1f - glows[column]
            val own = owns[column]
            val tinted = own * dark
            val clear = (dark - tinted) * (1f - MILK)
            val lit = (dark - tinted) * MILK * 255f + (1f - dark) * 255f + .5f
            val shownRed = max(0f, min(255f, red * vivid + grey)) * clear + reds[column] * tinted + lit
            val shownGreen = max(0f, min(255f, green * vivid + grey)) * clear + greens[column] * tinted + lit
            val shownBlue = max(0f, min(255f, blue * vivid + grey)) * clear + blues[column] * tinted + lit
            body[row + column] = OPAQUE or (shownRed.toInt() shl 16) or (shownGreen.toInt() shl 8) or
                    shownBlue.toInt()
        }
    }

    private fun bakeShadow(cut: GlassCut) {
        val reach = GlassRecipe.SHADOW_REACH
        shadowLeft = floor(cut.left - reach).toInt()
        shadowTop = floor(cut.top - reach).toInt()
        shadowWidth = ceil((cut.right + reach - shadowLeft) / 2f).toInt() + 1
        shadowHeight = ceil((cut.bottom + reach + GlassRecipe.SHADOW_DROP - shadowTop) / 2f).toInt() + 1
        val size = shadowWidth * shadowHeight
        if (shadow.size < size) shadow = IntArray(size)
        val whole = cut.whole?.takeIf { parted < 1f }
        var first = 0
        for (i in cut.pieces.indices) {
            val last = if (i == cut.pieces.lastIndex) shadowWidth
                    else ceil((cut.border(i) - shadowLeft - 1f) / 2f).toInt().coerceIn(first, shadowWidth)
            for (row in 0 until shadowHeight) {
                val y = shadowTop + 2f * row + 1f - GlassRecipe.SHADOW_DROP
                fillDistances(cut.pieces[i], y, first, last, shadowLeft + 1f, 2f, distances)
                if (whole != null) {
                    fillDistances(whole, y, first, last, shadowLeft + 1f, 2f, distancesOfWhole)
                    part(first, last)
                }
                shade(row * shadowWidth, first, last)
            }
            first = last
        }
    }

    private fun shade(row: Int, first: Int, last: Int) {
        val strength = GlassRecipe.SHADOW * 255f
        val slope = -1f / (2f * GlassRecipe.SHADOW_REACH)
        val distances = distances
        val shadow = shadow
        for (column in first until last) {
            val t = max(0f, min(1f, .5f + slope * distances[column]))
            shadow[row + column] = (strength * t * t * (3f - 2f * t) + .5f).toInt() shl 24
        }
    }

    /** How much light lies on the upper part of the glass at this height. */
    private fun shineAt(y: Float): Float {
        val down = max(0f, min(1f, (y - cutTop) / cutHeight))
        return GlassRecipe.SHINE * max(0f, 1f - down / .55f).pow(1.4f)
    }

    /** The line of light where the edge faces ([x], [y]): strongest towards the upper left. */
    private fun lightFacing(x: Float, y: Float): Int {
        val towards = (turnCos * x - turnSin * y) * LIGHT_X + (turnSin * x + turnCos * y) * LIGHT_Y
        // What goes through the glass leaves it on the other side, a little weaker.
        val facing = min(1f, .22f +
                if (towards > 0f) .78f * towards * sqrt(towards) else .48f * towards * towards)
        return ((recipe.rim * facing * 255f + .5f).toInt() shl 24) or 0xFFFFFF
    }

    /** The colour of the picture at a point of it, as a mean of the four pixels around. */
    private fun look(x: Float, y: Float): Int {
        val u = max(0f, min(behind.width - 1.001f, x))
        val v = max(0f, min(behind.height - 1.001f, y))
        val column = u.toInt()
        val row = v.toInt()
        val across = ((u - column) * 256f).toInt()
        val down = ((v - row) * 256f).toInt()
        val fourth = across * down ushr 8
        val third = down - fourth
        val second = across - fourth
        val one = 256 - across - third
        val pixels = behind.pixels
        val at = row * behind.width + column
        val a = pixels[at]
        val b = pixels[at + 1]
        val c = pixels[at + behind.width]
        val d = pixels[at + behind.width + 1]
        val redBlue = (a and RED_BLUE) * one + (b and RED_BLUE) * second +
                (c and RED_BLUE) * third + (d and RED_BLUE) * fourth
        val green = (a and GREEN) * one + (b and GREEN) * second +
                (c and GREEN) * third + (d and GREEN) * fourth
        return (redBlue ushr 8 and RED_BLUE) or (green ushr 8 and GREEN)
    }

    /** The picture behind a point of the cut. */
    private fun lookFrom(x: Float, y: Float): Int = look(
            (placeX + turnCos * x - turnSin * y) * behind.pixelsPerDp - .5f,
            (placeY + turnSin * x + turnCos * y) * behind.pixelsPerDp - .5f)

    /**
     * How much of its own colour a piece needs for its icon to be read over what is behind the
     * middle of it: over the lightest and over the darkest part, not over their mean.
     */
    private fun thicknessFor(shape: GlassShape, tint: GlassTint): Float {
        // How light the picture is under all of the piece, and what is under its icon.
        var light = 0f
        gather(shape, shape.width / 2f, shape.height / 2f)
        for (sample in samples) light += (sample ushr 32).toFloat()
        light /= samples.size * LUMINANCE_SCALE
        gather(shape, min(ICON_REACH, shape.width * .4f), min(ICON_REACH, shape.height * .4f))
        samples.sort()
        val darkest = samples[(samples.size * .08f).toInt()].toInt()
        val lightest = samples[(samples.size * .92f).toInt()].toInt()

        val least = min(GlassRecipe.THICKEST,
                recipe.thinnest + GlassRecipe.OVER_BLACK * max(0f, 1f - light / .16f))
        val now = enough(tint.color, tint.ink, darkest, lightest, least)
        val next = tint.next ?: return now
        return now + (enough(next.color, next.ink, darkest, lightest, least) - now) * tint.turned
    }

    /** Fills [samples] with the colours behind a part of [shape], each led by its luminance. */
    private fun gather(shape: GlassShape, reachX: Float, reachY: Float) {
        for (row in 0 until SAMPLES) for (column in 0 until SAMPLES) {
            val seen = lookFrom(
                    shape.centerX + (2f * column / (SAMPLES - 1) - 1f) * reachX / recipe.zoom,
                    shape.centerY + (2f * row / (SAMPLES - 1) - 1f) * reachY / recipe.zoom)
            val red = (seen shr 16 and 0xFF).toFloat()
            val green = (seen shr 8 and 0xFF).toFloat()
            val blue = (seen and 0xFF).toFloat()
            val grey = grey(red, green, blue)
            val color = (vivid(red, grey, recipe.vivid).toInt() shl 16) or
                    (vivid(green, grey, recipe.vivid).toInt() shl 8) or
                    vivid(blue, grey, recipe.vivid).toInt()
            samples[row * SAMPLES + column] =
                    ((luminance(color) * LUMINANCE_SCALE).toLong() shl 32) or color.toLong()
        }
    }

    private fun enough(color: Int, ink: Int, darkest: Int, lightest: Int, least: Float): Float {
        val inkLuminance = luminance(ink)
        fun reads(thickness: Float): Boolean =
                contrast(luminance(GlassTint.mix(darkest, color, thickness)), inkLuminance) >= recipe.contrast &&
                        contrast(luminance(GlassTint.mix(lightest, color, thickness)), inkLuminance) >= recipe.contrast
        if (reads(least)) return least
        if (!reads(GlassRecipe.THICKEST)) return GlassRecipe.THICKEST
        var low = least
        var high = GlassRecipe.THICKEST
        repeat(6) {
            val half = (low + high) / 2f
            if (reads(half)) high = half else low = half
        }
        return high
    }

    private fun bevelOf(shape: GlassShape): Float = max(1f, min(recipe.bevel, shape.half * .6f))

    internal companion object {
        const val MAX_PIECES = 3
        private const val OPAQUE = 0xFF shl 24
        private const val RED_BLUE = 0xFF00FF
        private const val RED = 0xFF0000
        private const val GREEN = 0x00FF00
        private const val BLUE = 0x0000FF

        /** Pixels left free around the glass, so that its edge can be found and cut smoothly. */
        private const val MARGIN = 2

        /** The shortest row there is room for. The shadow of a very small piece is wider than it. */
        private const val LEAST_ROOM = 32

        /** How far past its edge the glass is still worked out. */
        private const val OUTSIDE = 1.5f

        /** How far in from the edge the light is worked out. */
        private const val LIT_DEPTH = 3f

        /** Over how many dp two pieces run into each other, just before they part. */
        private const val MINGLE = 5f

        /** What is added to it while they are still one. */
        private const val MINGLES_MORE = 22f

        /** From how many pixels on the parting of the colours at the edge can be seen. */
        private const val SPLIT_SEEN = .3f

        /** How much lighter the glass is where it curves. */
        private const val EDGE_GLOW = .13f

        /** Glass is never quite clear: this much white is in everything seen through it. */
        private const val MILK = .07f

        /** The light comes from the upper left. */
        private const val LIGHT_X = -.6f
        private const val LIGHT_Y = -.8f

        private const val SAMPLES = 9
        private const val ICON_REACH = 10f
        private const val LUMINANCE_SCALE = 1_000_000f

        /** The bend and the glow from where the glass starts to curve (0) to its edge. */
        private const val CURVE_STEPS = 256f
        private val curve = FloatArray(CURVE_STEPS.toInt() + 1) {
            val edge = it / CURVE_STEPS
            1f - sqrt(1f - edge * edge)
        }
        private val edgeGlow = FloatArray(CURVE_STEPS.toInt() + 1) {
            val edge = it / CURVE_STEPS
            EDGE_GLOW * edge * edge * edge
        }

        private val linear = FloatArray(256) {
            val part = it / 255f
            if (part <= .04045f) part / 12.92f else ((part + .055f) / 1.055f).pow(2.4f)
        }

        /** The relative luminance the contrast guideline is written in. */
        fun luminance(color: Int): Float = .2126f * linear[color shr 16 and 0xFF] +
                .7152f * linear[color shr 8 and 0xFF] + .0722f * linear[color and 0xFF]

        fun contrast(a: Float, b: Float): Float = (max(a, b) + .05f) / (min(a, b) + .05f)

        private fun grey(red: Float, green: Float, blue: Float): Float =
                .2126f * red + .7152f * green + .0722f * blue

        /** One of three colours made stronger by [by], with the milk of the glass in it. */
        private fun vivid(part: Float, grey: Float, by: Float): Float {
            val strong = max(0f, min(255f, grey + (part - grey) * by))
            return strong + (255f - strong) * MILK
        }
    }
}
