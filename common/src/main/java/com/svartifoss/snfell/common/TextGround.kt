package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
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

    private val LOW_TITLE = TextArea(.10f, .90f, .54f, .70f)
    private val LOW_ARTIST = TextArea(.10f, .90f, .68f, .84f)
    private val HIGH_TITLE = TextArea(.20f, .80f, .16f, .28f)
    private val HIGH_ARTIST = TextArea(.20f, .80f, .26f, .36f)

    /** The time under the row of Expressive and Material. */
    val TIME = TextArea(.35f, .65f, .68f, .76f)

    /**
     * The title of [face]. Away from [OVER_CONTROLS] most layouts write low, over the cover, and the
     * area is as wide as they differ.
     */
    fun title(face: String): TextArea = if (face in OVER_CONTROLS) HIGH_TITLE else LOW_TITLE

    /** The artist of [face], under the title. */
    fun artist(face: String): TextArea = if (face in OVER_CONTROLS) HIGH_ARTIST else LOW_ARTIST
}

/**
 * What lies behind the title, the artist and the time of Expressive and Material, which were drawn
 * for a dark ground: white, and two lines in seven tenths of their colour. Over a cover that nothing
 * darkens the white can be gone and the quiet lines are the first to be lost, so each keeps its
 * design only as far as it can be read. A part that is null is left as it was drawn.
 */
data class TextGround(
        val title: BackdropBand? = null,
        val artist: BackdropBand? = null,
        val time: BackdropBand? = null
) {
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
}
