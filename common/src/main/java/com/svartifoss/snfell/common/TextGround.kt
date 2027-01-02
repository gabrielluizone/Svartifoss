package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.roundToInt

/** A part of the screen, in fractions of it. */
data class TextArea(val left: Float, val right: Float, val top: Float, val bottom: Float)

/**
 * Where a layout writes, which is where the picture behind it has to be measured before a colour is
 * settled. Shared by the watch and the phone's preview.
 */
object TextAreas {

    /** The layouts that write over a row of buttons across the middle of the screen. */
    private val OVER_CONTROLS =
            TransportRow.faces + TransportRow.EXPRESSIVE + TransportRow.MATERIAL

    /** The clock of the player, at the top of every layout but the scenes. */
    val CLOCK = TextArea(.35f, .65f, .02f, .15f)

    /** A line of Classic or Matejdro, which lies wherever the length of the title puts it. */
    fun line(top: Float, bottom: Float): TextArea =
            TextArea(.15f, .85f, top.coerceIn(0f, .96f), bottom.coerceIn(.04f, 1f))

    /** The icon of a touch zone, at the edge of the glass on the side of its [quadrant]. */
    fun zone(quadrant: Int): TextArea = when (quadrant) {
        ScreenQuadrant.TOP -> TextArea(.43f, .57f, .02f, .14f)
        ScreenQuadrant.BOTTOM -> TextArea(.43f, .57f, .86f, .98f)
        ScreenQuadrant.LEFT -> TextArea(.02f, .14f, .43f, .57f)
        else -> TextArea(.86f, .98f, .43f, .57f)
    }

    /** The layouts that write in the middle of the cover, with nothing of their own between them. */
    private val IN_THE_MIDDLE = setOf("poster", "studio")

    /** The layouts whose row of buttons and time have a [TextGround] too. */
    val WITH_ROW = setOf(TransportRow.EXPRESSIVE, TransportRow.MATERIAL)

    /** The layouts whose title and artist have a [TextGround]. */
    val WITH_GROUND = WITH_ROW + IN_THE_MIDDLE

    private val MIDDLE_TITLE = TextArea(.14f, .86f, .38f, .53f)
    private val MIDDLE_ARTIST = TextArea(.20f, .80f, .53f, .65f)
    private val LOW_TITLE = TextArea(.10f, .90f, .54f, .70f)
    private val LOW_ARTIST = TextArea(.10f, .90f, .68f, .84f)
    private val HIGH_TITLE = TextArea(.20f, .80f, .16f, .28f)
    private val HIGH_ARTIST = TextArea(.20f, .80f, .26f, .36f)

    /** The row of Expressive and Material, the time under it and the mini buttons round that. */
    val CONTROLS = TextArea(.08f, .92f, .38f, .62f)
    val TIME = TextArea(.35f, .65f, .68f, .76f)
    val MINI_BUTTONS = TextArea(.12f, .88f, .72f, .95f)

    /**
     * The title of [face]. Away from [OVER_CONTROLS] most layouts write low, over the cover, and the
     * area is as wide as they differ. The ones [IN_THE_MIDDLE] follow the [position] that the user
     * gave the text.
     */
    fun title(face: String, position: TextBlockPosition = TextBlockPosition.FOLLOW): TextArea =
            pick(face, position, HIGH_TITLE, MIDDLE_TITLE, LOW_TITLE)

    /** The artist of [face], under the title. */
    fun artist(face: String, position: TextBlockPosition = TextBlockPosition.FOLLOW): TextArea =
            pick(face, position, HIGH_ARTIST, MIDDLE_ARTIST, LOW_ARTIST)

    private fun pick(face: String, position: TextBlockPosition, high: TextArea, middle: TextArea,
            low: TextArea): TextArea = when {
        face in OVER_CONTROLS -> high
        face !in IN_THE_MIDDLE || position == TextBlockPosition.BOTTOM -> low
        position == TextBlockPosition.TOP -> high
        else -> middle
    }

    /**
     * The white the clock of [face] starts with, black where the [cover] behind it is pale all over
     * and there would be nothing left of the time. A colour that was picked stays as picked. A scene
     * writes its clock itself, on what it draws there: see `SceneLine.clockIn`.
     */
    fun clockWhite(face: String, cover: () -> BackdropBand?): Int =
            if (SceneFaces.of(face) != null) Legibility.WHITE
            else AdaptiveTextContrast.designedWhite(
                    cover()?.let { if (face == "depth") GroundVeil.under(DEPTH_VEIL, it) else it })

    /** What Depth lays over the top of its cover, where the clock is. */
    private const val DEPTH_VEIL = 0x3B000000
}

/**
 * What lies behind the title, the artist, the time and the buttons of Expressive and Material, and
 * behind the title and the artist of Poster and Studio, which were drawn for a dark ground: in white,
 * and the quiet lines in some seven tenths of their colour. Over a cover
 * that nothing darkens the white can be gone and the quiet lines are the first to be lost, so each
 * keeps its design only as far as it can be read. A part that is null is left as it was drawn.
 */
data class TextGround(
        val title: BackdropBand? = null,
        val artist: BackdropBand? = null,
        val time: BackdropBand? = null,
        val controls: BackdropBand? = null
) {
    /** Whether what is behind the row is too light for white. */
    private val paleRow: Boolean get() = AdaptiveTextContrast.designedWhite(controls) == Legibility.BLACK

    /** What the title is written in where the design says white. */
    val titleInk: Int get() = AdaptiveTextContrast.designedWhite(title)

    /** The opacity of an artist in [ink] that the design wants at [designed]. */
    fun artistAlpha(ink: Int, designed: Float): Float =
            artist?.let { WindowColors.quietAlpha(ink, designed, it) } ?: designed

    /** The time, which the design wants in white at [designed]. */
    fun timeInk(designed: Float): Int {
        val ink = AdaptiveTextContrast.designedWhite(time)
        val alpha = time?.let { WindowColors.quietAlpha(ink, designed, it) } ?: designed
        return (ink and 0x00FFFFFF) or ((alpha.coerceIn(0f, 1f) * 255f).roundToInt() shl 24)
    }

    /** The row as [colors] has it, its light icons and lines turned black where nothing holds them. */
    fun row(colors: TransportColors): TransportColors = if (!paleRow) colors else colors.copy(
            ink = held(colors.ink, colors.fill), sideInk = held(colors.sideInk, colors.sideFill),
            line = held(colors.line, 0), sideLine = held(colors.sideLine, 0))

    private fun held(ink: Int, fill: Int): Int {
        if (ink ushr 24 == 0) return ink
        val under = GroundVeil.under(fill, controls ?: return ink)
        return if (AdaptiveTextContrast.isLost(ink, under)) Legibility.BLACK else ink
    }

    /** The played part of the ring, in the colour of the progress. */
    fun ring(color: Int): Int = controls?.takeIf { paleRow }
            ?.let { Legibility.over(color, it, Legibility.GLYPH) } ?: color

    /** The rest of it, drawn in white at [alpha]. */
    fun ringRest(alpha: Float): Int = (if (paleRow) Legibility.BLACK else Legibility.WHITE) and 0x00FFFFFF or
            ((alpha * 255f).roundToInt() shl 24)
}
