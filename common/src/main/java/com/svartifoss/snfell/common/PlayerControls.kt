package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.glass.GlassLook
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** The diameter is a percentage of the display's shorter side. Buttons above this area win. */
object CenterTouchSize {
    const val DEFAULT = 30
    val range = 1..100
    const val PREVIEW_MS = 3000L

    fun scale(value: Int): Float = (value.takeIf { it in range } ?: DEFAULT) / 100f

    fun contains(x: Float, y: Float, diameter: Float): Boolean {
        val r = diameter / 2f
        val dx = x - r
        val dy = y - r
        return dx * dx + dy * dy <= r * r
    }

    // A transient message must never change the saved target or leak into another layout.
    fun preview(face: String, percent: Int) = "$face:$percent".toByteArray(Charsets.UTF_8)

    fun readPreview(face: String, data: ByteArray): Int? {
        if (data.size !in 3..64) return null
        val message = data.toString(Charsets.UTF_8)
        if (message.substringBefore(':') != face) return null
        return message.substringAfter(':', "").toIntOrNull()?.takeIf { it in range || it == 0 }
    }

    const val CURATED_DP = 52f
    fun cookieDp(screenDp: Float): Float = if (screenDp >= 225f) 62f else 48f
}

/** Geometry shared by the watch and the phone, in fractions of the screen diameter. */
object TransportRow {
    const val GLANCE = "now_playing"
    val faces = setOf(GLANCE, "kitkat")

    /** Every layout with previous, play and next in a row. Only [faces] have the opaque styles
     *  below: the other two draw a row of their own, and glass is all they can have instead. */
    val allFaces = faces + setOf("expressive", "material")
    const val FILLED = "filled"
    const val LIGHT = "light"
    const val DARK = "dark"
    const val OUTLINE = "outline"
    const val ACCENT_OUTLINE = "accent_outline"

    data class Colors(val fill: Int, val ink: Int, val sideFill: Int, val sideInk: Int) {
        val outlined get() = fill == 0
    }

    /** The glass that the row of [face] is made of, or null when its buttons are opaque. */
    fun glass(face: String, style: String?): GlassLook? = GlassLook.of(style).takeIf { face in allFaces }

    // Keep the hue of the resolved accent, including when the album is almost black.
    fun colors(style: String, accent: Int, progress: Int): Colors {
        val white = 0xFFF0F0F0.toInt()
        val black = 0xFF101012.toInt()
        return when (style) {
            OUTLINE -> Colors(0, -1, 0, -1)
            ACCENT_OUTLINE -> Colors(0, progress, 0, progress)
            DARK -> {
                val dark = Legibility.withTone(accent, 28.0)
                Colors(dark, white, dark, white)
            }
            else -> {
                val light = Legibility.withTone(accent, 80.0)
                if (style == LIGHT) Colors(light, black, light, black)
                else Colors(light, black, 0xA61E1E20.toInt(), white)
            }
        }
    }

    // Scale the Tile's typography and buttons on small round screens.
    fun tileScale(screenDp: Float) = minOf(1f, screenDp / 208f)
    const val CENTER = .28f
    const val SIDE = .23f
    const val OFFSET = .305f
    const val BAR_WIDTH = .65f
    const val TEXT_WIDTH = .68f

    data class MiniSize(val width: Float, val height: Float, val gap: Float)

    data class MiniPosition(val x: Float, val y: Float, val rotation: Float)
    /** Unobstructed space between the outside shortcuts, in fractions of the display. */
    data class TimeLane(val width: Float, val bottom: Float)
    data class MiniRow(
            val size: MiniSize, val positions: List<MiniPosition>, val top: Float, val timeLane: TimeLane?
    )

    /** Only reserve space for bottom rows that can appear alongside the time. */
    fun timeRowCounts(playing: Int, paused: Int, buttonsMode: String, timeMode: String,
                      placement: MiniButtonPlacement): Set<Int> = buildSet {
        if (placement.isRail) return@buildSet
        fun visible(playing: Boolean) = ActivityVisibility.isActive(buttonsMode, playing) &&
                ActivityVisibility.isActive(timeMode, playing)
        if (playing > 0 && visible(true)) add(playing)
        if (paused > 0 && visible(false)) add(paused)
    }

    /**
     * Fits Glance's bottom shortcuts to the bezel at their actual depth, in dp.
     *
     * [withTime] is whether the track time can appear above this row. Play never moves and the row
     * cannot go lower without shrinking, so on a small watch the time used to get what was left
     * between the two, down to less than half its size. The row now starts below a line that can
     * still be read. Three buttons lose 6% of their size to it at 192 dp and nothing at 233 dp.
     */
    fun glanceMiniRow(
            screenDp: Float, count: Int, width: Float, height: Float,
            shape: String, placement: MiniButtonPlacement, round: Boolean, withTime: Boolean = true
    ): MiniRow {
        val radius = screenDp / 2f
        val bezel = radius - 5f
        val curved = round && placement.followsCurve
        val spread = placement == MiniButtonPlacement.SPREAD
        val capsule = shape == "circle" || shape.startsWith("pill")
        val gap = if (count == 3) minOf(11f, screenDp * .055f) else minOf(18f, screenDp * .09f)
        val preferredTop = when (count) {
            1 -> .79f
            2 -> .74f
            else -> .725f
        } * screenDp
        val minTop = radius + 30f * glanceButtonUnit(screenDp) * screenDp +
                if (withTime) GLANCE_TIME_GAP_DP + SMALLEST_TIME_LINE_DP + TIME_CLEARANCE_DP else 14f

        fun sizeFor(scale: Float): MiniSize = MiniSize(width * scale, height * scale, gap)

        fun angle(x: Float): Float = if (curved) {
            val tangent = Math.toDegrees(asin((x / radius).coerceIn(0f, 1f)).toDouble()).toFloat()
            minOf(placement.maxRotationDegrees, tangent * placement.tiltFraction)
        } else 0f

        fun halfHeight(size: MiniSize, degrees: Float): Float {
            val rotation = Math.toRadians(abs(degrees).toDouble())
            val corner = if (capsule) size.height / 2f else 0f
            return ((size.height / 2f - corner) * cos(rotation) +
                    (size.width / 2f - corner) * sin(rotation)).toFloat() + corner
        }

        fun fits(size: MiniSize, x: Float, centerY: Float): Boolean {
            val y = centerY - radius
            if (!round) return x + size.width / 2f <= bezel && y + size.height / 2f <= bezel
            val rotation = Math.toRadians(-angle(x).toDouble())
            val cos = cos(rotation).toFloat()
            val sin = sin(rotation).toFloat()
            // The corners of a capsule's inner rectangle sweep a circle of half its height.
            val corner = if (capsule) size.height / 2f else 0f
            val left = corner - size.width / 2f
            val bottom = size.height / 2f - corner
            for (dx in floatArrayOf(left, -left)) for (dy in floatArrayOf(-bottom, bottom)) {
                if (hypot(x + dx * cos - dy * sin, y + dx * sin + dy * cos) + corner > bezel) {
                    return false
                }
            }
            return true
        }

        fun nominalX(size: MiniSize): Float = (count - 1) * (size.width + gap) / 2f

        // Try the chosen dimensions at a shallower depth before scaling the whole shape.
        val size = sizeFor(fitUpTo(0f, 1f) { scale ->
            val button = sizeFor(scale)
            val x = nominalX(button)
            fits(button, x, minTop + halfHeight(button, angle(x)))
        })
        val nominalX = nominalX(size)
        val minY = minTop + halfHeight(size, angle(nominalX))
        val y = fitUpTo(minY, maxOf(minY, preferredTop + size.height / 2f)) { fits(size, nominalX, it) }
        val x = if (spread && count > 1) fitUpTo(nominalX, bezel) {
            y - halfHeight(size, angle(it)) >= minTop && fits(size, it, y)
        } else nominalX
        val rise = if (curved && count == 3) minOf(placement.maxRiseDp,
                screenDp * .08f * placement.riseScale) else 0f
        val middleLimit = if (round) radius + sqrt((bezel * bezel - size.width * size.width / 4f)
                .coerceAtLeast(0f)) - size.height / 2f else screenDp - 5f - size.height / 2f
        val positions = when (count) {
            1 -> listOf(MiniPosition(0f, y, 0f))
            2 -> listOf(MiniPosition(-x, y, angle(x)), MiniPosition(x, y, -angle(x)))
            else -> listOf(MiniPosition(-x, y, angle(x)),
                    MiniPosition(0f, minOf(y + rise, middleLimit), 0f), MiniPosition(x, y, -angle(x)))
        }
        val top = positions.minOf { it.y - halfHeight(size, it.rotation) }
        val middleTop = if (count == 3) positions[1].y - size.height / 2f else screenDp * .86f
        val sideHalfWidth = halfHeight(size, 90f - angle(x))
        val laneWidth = 2f * (x - sideHalfWidth - 3f)
        val lane = if (count > 1 && laneWidth > 0f && middleTop > top) {
            TimeLane(laneWidth / screenDp, middleTop / screenDp)
        } else null
        return MiniRow(size, positions, top, lane)
    }

    private inline fun fitUpTo(min: Float, max: Float, fits: (Float) -> Boolean): Float {
        if (fits(max)) return max
        var low = min
        var high = max
        repeat(12) {
            val middle = (low + high) / 2f
            if (fits(middle)) low = middle else high = middle
        }
        return low
    }

    private const val TILE_ROW_WIDTH_DP = 176f

    private fun glanceButtonUnit(screenDp: Float): Float =
            minOf(tileScale(screenDp) / screenDp, .76f / TILE_ROW_WIDTH_DP)

    /** Leave room at the sides of Glance's fixed playback row for bezel shortcuts. */
    fun glanceRailMiniSize(
            screenDp: Float, count: Int, placement: MiniButtonPlacement, size: MiniSize, round: Boolean
    ): MiniSize {
        val longest = if (placement == MiniButtonPlacement.SIDE_SPLIT) maxOf(1, count - 1) else count
        val radius = screenDp / 2f
        val scale = fitUpTo(0f, 1f) { candidate ->
            val height = size.height * candidate
            val farthest = glanceRailOffsetDp(screenDp, height, 8f, longest - 1, longest) + height / 2f
            val halfExtent = if (round) sqrt((radius * radius - farthest * farthest).coerceAtLeast(0f)) else radius
            farthest + 6f <= radius && size.width * candidate + 6f + screenDp * .15f <= halfExtent
        }
        return size.copy(width = size.width * scale, height = size.height * scale)
    }

    /** Keep the bezel shortcuts above and below the outside playback buttons. */
    fun glanceRailOffsetDp(screenDp: Float, heightDp: Float, gapDp: Float, index: Int, count: Int): Float {
        val clear = 26f * glanceButtonUnit(screenDp) * screenDp + heightDp / 2f + 2f
        return when {
            count == 1 -> clear
            index == 0 -> -clear
            index == 1 -> clear
            else -> clear + heightDp + gapDp
        }
    }

    /** A long row has to move up to fit the circular bezel. Keep its width bounded so the
     * transport above it remains usable, including with three user-assigned shortcuts. */
    fun miniSize(screenDp: Float, count: Int, width: Float, height: Float, gap: Float): MiniSize {
        val spacing = if (count == 3) minOf(gap, screenDp * .02f) else gap
        val maxWidth = when (count) {
            3 -> screenDp * .178f
            2 -> (screenDp * .5625f - spacing) / 2f
            else -> screenDp * .24f
        }
        val h = minOf(height, screenDp * if (count == 3) .17f else .198f)
        val w = minOf(maxWidth, if (width == height) h else width)
        return MiniSize(w, minOf(h, w), spacing)
    }

    /** Reserve the sides for a vertical row of mini buttons. A three-button rail wraps
     * farther in along the bezel, so shift the lower pair toward the free side. */
    data class Rail(val offset: Float, val stacked: Boolean)

    fun rail(placement: MiniButtonPlacement, count: Int): Rail? {
        if (!placement.isRail || count == 0) return null
        val direction = when (placement) {
            MiniButtonPlacement.SIDE_LEFT -> 1f
            MiniButtonPlacement.SIDE_RIGHT -> -1f
            // With three split buttons, the right wall carries two and reaches the timeline.
            else -> if (count >= 3) -1f else 0f
        }
        return Rail(direction * (if (count >= 3) .065f else .05f),
                stacked = count >= 3 && placement != MiniButtonPlacement.SIDE_SPLIT)
    }

    data class Layout(
            val header: Float,
            val controls: Float,
            val timeline: Float,
            val time: Float,
            val rail: Rail? = null,
            val tileUnit: Float = 0f,
            val centerSize: Float = if (tileUnit > 0f) 60f * tileUnit else CENTER,
            val headerBand: Float = .19f,
            val timeScale: Float = 1f,
            val timeWidth: Float = if (rail == null) .58f else .42f
    ) {
        val tile get() = tileUnit > 0f
        // Only a full rail on a single side reaches the artist line.
        val headerOffset get() = if (rail?.stacked == true) rail.offset else 0f
        val headerWidth get() = if (rail?.stacked == true) .455f else TEXT_WIDTH
        val stepY get() = if (tile || rail == null) controls else .81f
        val stepSize get() = if (tile) 52f * tileUnit else if (rail == null) minOf(SIDE, centerSize) else .2f
        fun stepX(next: Boolean): Float {
            val direction = if (next) 1f else -1f
            if (tile) return direction * 62f * tileUnit
            return if (rail == null) direction * OFFSET else rail.offset + direction * .14f
        }

        // A side rail reaches the progress line. Keep the time under play, narrowing
        // its line instead of pushing it over to one side of the dial.
        val barOffset get() = when {
            rail == null || rail.offset == 0f -> 0f
            rail.offset < 0f -> -.139f
            else -> .139f
        }
        val barWidth get() = if (barOffset == 0f) BAR_WIDTH else .58f
    }

    /** Height occupied by the two metadata lines, capped by the header's layout band. */
    fun headerHeight(titleScale: Float, artistScale: Float): Float =
            20f * titleScale + 15f * artistScale

    const val TIME_TEXT_SP = 13f
    const val TIME_LINE_DP = 16f

    /** The line of a track time set at the smallest size the watch uses. */
    private const val SMALLEST_TIME_LINE_DP = TIME_LINE_DP * WatchTextSize.MIN_SP / TIME_TEXT_SP

    /** The least air between Glance's play button and its time, and between the time and the row. */
    private const val GLANCE_TIME_GAP_DP = 4f
    private const val TIME_CLEARANCE_DP = 2f

    val TIME_COLOR = 0xF2FFFFFF.toInt()

    fun layout(
            face: String, miniButtons: Boolean, progress: Boolean, time: Boolean, rail: Rail? = null,
            screenDp: Float = 192f, clock: Boolean = false, miniTop: Float = .70f,
            headerDp: Float = 35f, timeDp: Float = TIME_LINE_DP,
            timeTextWidthDp: Float = 0f, miniTimeLane: TimeLane? = null,
            glanceRows: List<MiniRow> = emptyList()
    ): Layout = when {
        face == GLANCE -> glanceLayout(miniButtons, progress, rail, screenDp.coerceAtLeast(1f),
                clock, miniTop, headerDp, timeDp, timeTextWidthDp, miniTimeLane, glanceRows)
        time -> timedLayout(face, miniButtons, progress, rail, screenDp.coerceAtLeast(160f),
                clock, miniTop, headerDp, timeDp, timeTextWidthDp)
        rail != null || (miniButtons && (progress || face == "kitkat")) -> {
            val d = screenDp.coerceAtLeast(160f)
            val halfText = .19f / 2f
            val header = maxOf(.21f, if (clock) 24f / d + halfText else 0f)
            val top = maxOf(.65f - CENTER, header + halfText + 11f / d)
            val text = if (progress) header else minOf(header + .055f, top - halfText - 3f / d)
            Layout(header = text, controls = (top + .65f) / 2f,
                    timeline = (header + halfText + top) / 2f,
                    time = 0f, rail = rail, centerSize = .65f - top)
        }
        !miniButtons && face == "kitkat" -> Layout(if (progress) .265f else .335f, .60f, .405f, .813f)
        else -> Layout(.225f, .485f, .655f, .735f)
    }

    private fun glanceLayout(
            miniButtons: Boolean, progress: Boolean, rail: Rail?, d: Float,
            clock: Boolean, miniTop: Float, headerDp: Float, timeDp: Float,
            timeTextWidthDp: Float, miniTimeLane: TimeLane?, glanceRows: List<MiniRow>
    ): Layout {
        val unit = glanceButtonUnit(d)
        val halfCenter = 30f * unit
        val buttonBottom = .5f + halfCenter
        val preferredGap = if (progress) 14f else 8f
        val timeWidth = if (rail == null) .58f else .42f
        fun fit(top: Float, lane: TimeLane?): TimeBand {
            val full = glanceTimeBand(d, buttonBottom, preferredGap, top.coerceIn(.68f, .86f),
                    timeWidth, timeDp, timeTextWidthDp)
            if (lane == null || timeTextWidthDp <= 0f) return full
            val lower = glanceTimeBand(d, buttonBottom, preferredGap, minOf(lane.bottom, .86f),
                    minOf(lane.width, timeWidth), timeDp, timeTextWidthDp)
            return if (lower.scale > full.scale) lower else full
        }
        // The three-button arc can have more room in the middle than a pair. Fit both
        // assignments and keep the same readout when playback switches between them.
        val band = when {
            glanceRows.isNotEmpty() -> glanceRows.map { fit(it.top / d, it.timeLane) }.reduce { a, b ->
                TimeBand(minOf(a.center, b.center), minOf(a.width, b.width), minOf(a.scale, b.scale))
            }
            miniButtons && rail == null -> fit(miniTop, miniTimeLane)
            else -> fit(.86f, null)
        }
        val timeline = .5f - halfCenter - 7f / d
        val headerBottom = .5f - halfCenter - maxOf(preferredGap / d, if (progress) 13f / d else 0f)
        val headerTop = if (clock) 24f / d else 14f / d
        val headerBand = minOf(38f * tileScale(d), headerDp, (headerBottom - headerTop) * d)
                .coerceAtLeast(0f) / d
        return Layout(headerBottom - headerBand / 2f, .5f, timeline, band.center,
                rail = rail, tileUnit = unit, headerBand = headerBand,
                timeScale = band.scale, timeWidth = band.width)
    }

    private data class TimeBand(val center: Float, val width: Float, val scale: Float)

    private fun glanceTimeBand(
            d: Float, buttonBottom: Float, preferredGap: Float, floor: Float, width: Float,
            lineDp: Float, textWidthDp: Float
    ): TimeBand {
        val availableDp = (floor - buttonBottom) * d - TIME_CLEARANCE_DP
        val widthScale = if (textWidthDp > 0f) minOf(1f, width * d / textWidthDp) else 1f
        val gapDp = minOf(preferredGap, (availableDp - lineDp * widthScale).coerceAtLeast(GLANCE_TIME_GAP_DP))
        val line = minOf(lineDp * widthScale, (availableDp - gapDp).coerceAtLeast(0f))
        val scale = if (lineDp > 0f) line / lineDp else widthScale
        return TimeBand(buttonBottom + (gapDp + line / 2f) / d, width, scale)
    }

    /**
     * Mirror the bottom edge of the artist line about the centre of play to get the top
     * edge of the time line. Reserve space for the entire line before the mini buttons.
     * The two gaps then stay equal even when the dial or font sizes change.
     */
    private fun timedLayout(
            face: String, miniButtons: Boolean, progress: Boolean, rail: Rail?, d: Float,
            clock: Boolean, miniTop: Float, headerDp: Float, timeDp: Float, timeTextWidthDp: Float
    ): Layout {
        val compact = miniButtons || rail != null
        val kitkat = face == "kitkat"
        val halfHeader = minOf(.095f, headerDp / (2f * d))
        val timeWidth = if (rail == null) .58f else .42f
        val timeScale = if (timeTextWidthDp > 0f) minOf(1f, timeWidth * d / timeTextWidthDp) else 1f
        val line = timeDp / d * timeScale
        val floor = when {
            rail != null -> .81f - .2f / 2f
            miniButtons -> miniTop.coerceIn(.68f, .95f)
            else -> .96f
        }
        val header = when {
            !compact && kitkat -> .265f
            !compact -> .225f
            clock -> maxOf(.21f, 24f / d + halfHeader)
            else -> .21f
        }
        val artistBottom = header + halfHeader
        val desiredCenter = if (compact) .51f else if (kitkat) .60f else .485f
        val center = minOf(desiredCenter, (artistBottom + floor - line - 4f / d) / 2f)
        val room = center - artistBottom
        // Allow for the progress thumb, then spend spare height on the button. Hiding
        // progress lets the header move down without moving the play/pause button.
        val gap = maxOf(room - CENTER / 2f, (room * .36f).coerceIn(9f / d, 14f / d))
        val radius = (room - gap).coerceAtLeast(.055f)
        val shift = when {
            progress || (!compact && !kitkat) -> 0f
            !compact -> minOf(.07f, (gap - 9f / d).coerceAtLeast(0f))
            else -> minOf(.055f, (gap - 9f / d).coerceAtLeast(2f / d))
        }
        val textBottom = artistBottom + shift
        val timeTop = 2f * center - textBottom
        val bar = if (compact || kitkat) (textBottom + center - radius) / 2f
                else (center + radius + timeTop) / 2f
        return Layout(header + shift, center, bar, timeTop + line / 2f,
                rail = rail, centerSize = 2f * radius, timeScale = timeScale, timeWidth = timeWidth)
    }
}
