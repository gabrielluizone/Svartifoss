package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A part of the screen, in fractions of it. */
data class TextArea(val left: Float, val right: Float, val top: Float, val bottom: Float)

/**
 * Where a layout writes, which is where the picture behind it has to be measured before a colour is
 * settled. Shared by the watch and the phone's preview.
 */
object TextAreas {

    /** The clock of the player, at the top of every layout but the scenes. */
    val CLOCK = TextArea(.35f, .65f, .02f, .15f)

    /** A line of Classic or Matejdro, which lies wherever the length of the title puts it. */
    fun line(top: Float, bottom: Float): TextArea =
            TextArea(.15f, .85f, top.coerceIn(0f, .96f), bottom.coerceIn(.04f, 1f))

    /**
     * The row that a line from [left] to [right] stands in the middle of, so that the mark of the app
     * and the name beside it are written in one ink. In hundredths, so that a line which is only
     * nudged is not measured again.
     */
    fun row(left: Float, right: Float, top: Float, bottom: Float): TextArea {
        fun hundredths(value: Float) = (value * 100f).roundToInt().coerceIn(0, 100) / 100f
        return TextArea(hundredths(min(left, 1f - right)).coerceIn(.08f, .45f),
                hundredths(max(right, 1f - left)).coerceIn(.55f, .92f), hundredths(top), hundredths(bottom))
    }

    /** The icon of a touch zone, at the edge of the glass on the side of its [quadrant]. */
    fun zone(quadrant: Int): TextArea = when (quadrant) {
        ScreenQuadrant.TOP -> TextArea(.43f, .57f, .02f, .14f)
        ScreenQuadrant.BOTTOM -> TextArea(.43f, .57f, .86f, .98f)
        ScreenQuadrant.LEFT -> TextArea(.02f, .14f, .43f, .57f)
        else -> TextArea(.86f, .98f, .43f, .57f)
    }

    /** The title of a layout that is not one of the [CoverInk.LAYOUTS], as wide as they differ. */
    val TITLE = TextArea(.10f, .90f, .54f, .70f)

    /** The artist under it. */
    val ARTIST = TextArea(.10f, .90f, .68f, .84f)

    /** The row of buttons across the middle of Expressive, Material, Now playing and KitKat. */
    val CONTROLS = TextArea(.08f, .92f, .38f, .62f)

    /** The mini buttons, which are all drawn in one ink wherever the theme puts them. */
    fun miniButtons(placement: MiniButtonPlacement): TextArea = when (placement.axis) {
        MiniButtonPlacement.Axis.LEFT_RAIL -> TextArea(.03f, .22f, .22f, .78f)
        MiniButtonPlacement.Axis.RIGHT_RAIL -> TextArea(.78f, .97f, .22f, .78f)
        MiniButtonPlacement.Axis.SPLIT_RAILS -> TextArea(.05f, .95f, .30f, .70f)
        else -> TextArea(.12f, .88f, .72f, .95f)
    }

    /**
     * The clock of [face] in [designed], the white it starts with or a colour of the cover, as it can
     * be read on the [cover] behind it: see [CoverInk.letters]. A colour that was picked is not asked
     * about and stays as picked. A scene writes its clock itself, on what it draws there: see
     * `SceneLine.clockIn`.
     */
    fun clock(face: String, designed: Int, cover: () -> BackdropBand?): CoverInk.Letters =
            if (SceneFaces.of(face) != null) CoverInk.Letters(designed)
            else CoverInk.letters(designed,
                    cover()?.let { if (face == "depth") GroundVeil.under(DEPTH_VEIL, it) else it },
                    CoverInk.Size.SMALL)

    /** What Depth lays over the top of its cover, where the clock is. */
    private const val DEPTH_VEIL = 0x3B000000
}

/**
 * What lies behind the row of buttons of Expressive, Material, Now playing and KitKat. The row has
 * icons, lines and fills of its own, so it is settled as one: where white is lost, all that is light
 * in it turns black, unless a fill of its own holds it.
 */
data class RowGround(val band: BackdropBand? = null) {
    private val pale: Boolean get() = band != null && CoverInk.whiteIsLost(band)

    /** The row as [colors] has it, as it can be seen here. */
    fun row(colors: TransportColors): TransportColors = if (!pale) colors else colors.copy(
            ink = held(colors.ink, colors.fill), sideInk = held(colors.sideInk, colors.sideFill),
            line = held(colors.line, 0), sideLine = held(colors.sideLine, 0))

    private fun held(ink: Int, fill: Int): Int {
        if (ink ushr 24 == 0) return ink
        val under = GroundVeil.under(fill, band ?: return ink)
        return if (CoverInk.reads(ink, under)) ink else Legibility.BLACK
    }

    /** The played part of the ring, in the colour of the progress. */
    fun ring(color: Int): Int = band?.takeIf { pale }
            ?.let { Legibility.over(color, it, Legibility.GLYPH) } ?: color

    /** The rest of it, drawn in white at [alpha]. */
    fun ringRest(alpha: Float): Int = (if (pale) Legibility.BLACK else Legibility.WHITE) and 0x00FFFFFF or
            ((alpha * 255f).roundToInt() shl 24)
}
