package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.roundToInt

/**
 * What is drawn in the words and icons that a layout puts on the cover itself, with no panel of its
 * own under them.
 *
 * The layouts were drawn for a dark cover: white, and the quiet lines in some seven tenths of their
 * colour. On a pale one the white is gone, and on a middle tone the quiet lines are. This is the one
 * answer for every layout, every line of it and every theme, and it is asked where the line lies:
 *
 *  - an ink that reads on most of what is behind it stays as it was designed;
 *  - a quiet line gives up as much of its transparency as it takes to be read;
 *  - an ink that is lost turns over, white to black and a colour to a dark tone of itself.
 *
 * Shared by the watch and the phone's preview.
 */
object CoverInk {

    /** The size of what is drawn, which decides how much it has to stand out. */
    enum class Size(val ratio: Double, val quiet: Double = ratio) {
        /** A title or an icon. */
        LARGE(Legibility.GLYPH),

        /** An artist, a time, a caption. */
        SMALL(Legibility.TEXT),

        /** What is meant to stay behind the rest, like an outline or the next line of the lyrics. It
         *  turns over where it would be lost and never gets any stronger. */
        FAINT(Legibility.GLYPH, 0.0)
    }

    /**
     * The layouts that write on the cover, or on a panel that lets it through. Chat and Frame have
     * bubbles and a card with inks of their own, the scenes keep theirs ([sceneVeil]), and the archived
     * layouts are left as they are. Chat writes the time under its bubble on the cover and asks for
     * that line itself.
     */
    val LAYOUTS: Set<String> = TransportRow.faces + setOf(
            "classic", "matejdro", TransportRow.EXPRESSIVE, TransportRow.MATERIAL, "poster", "studio",
            "immersive", "carousel", "split", "note", "verse", "metadata", "artist", "ribbon")

    /** The layouts whose mini buttons lie on the cover. Frame's are below its card. */
    val WITH_BUTTONS: Set<String> = LAYOUTS + "frame"

    /** The layouts with a [RowGround]. */
    val WITH_ROW: Set<String> = TransportRow.faces + TransportRow.EXPRESSIVE + TransportRow.MATERIAL

    /** Whether [ink], with nothing of it let through, reads on most of [band]. */
    fun reads(ink: Int, band: BackdropBand, ratio: Double = Legibility.GLYPH): Boolean =
            Legibility.ratioToLuminance(ink or OPAQUE, band.typical.toDouble()) >= ratio

    /** [designed] as it can be read over [band], which is null where nothing was measured. */
    fun of(designed: Int, band: BackdropBand?, size: Size = Size.LARGE): Int {
        val alpha = designed ushr 24
        if (band == null || alpha == 0) return designed
        val solid = designed or OPAQUE
        val ink = if (isNeutral(solid)) neutral(solid, band) else coloured(solid, band, size.ratio)
        val visible = WindowColors.quietAlpha(
                ink, alpha / 255f, BackdropBand.uniform(band.typical), size.quiet)
        return (ink and 0x00FFFFFF) or ((visible * 255f).roundToInt() shl 24)
    }

    private fun neutral(solid: Int, band: BackdropBand): Int = when {
        reads(solid, band) -> solid
        reads(Legibility.WHITE, band) -> Legibility.WHITE
        else -> Legibility.BLACK
    }

    /**
     * A colour of the cover or of the user's, on the side of [band] that a white title is on. It is
     * held to [ratio] over the part it has least to stand out from, and where no tone gets that far,
     * over most of the band. On a middle tone white itself only reads as a title does, and so does a
     * colour there: the one that reaches more is almost black, beside a title that stays white.
     */
    private fun coloured(solid: Int, band: BackdropBand, ratio: Double): Int {
        val light = reads(Legibility.WHITE, band)
        val luminance = Legibility.luminance(solid)
        if (light && luminance < band.typical && reads(solid, band, ratio)) return solid
        val best = if (light) Legibility.WHITE else Legibility.BLACK
        val hard = if (light) band.lightest else band.darkest
        fun reaches(ground: Float) = Legibility.ratioToLuminance(best, ground.toDouble()) >= ratio
        return when {
            reaches(hard) -> Legibility.onSide(solid, hard, light, ratio)
            reaches(band.typical) -> Legibility.onSide(solid, band.typical, light, ratio)
            else -> Legibility.onSide(solid, band.typical, light, Legibility.GLYPH)
        }
    }

    private fun isNeutral(color: Int): Boolean {
        val channels = listOf(color shr 16 and 0xFF, color shr 8 and 0xFF, color and 0xFF)
        return channels.max() - channels.min() <= NEUTRAL_SPREAD
    }

    /** What [face] itself lays over the [cover] before it writes on it. */
    fun groundOf(face: String, cover: GroundPicture): GroundPicture = when (face) {
        "immersive" -> cover.under { _, y ->
            (((y - .5f) / .5f).coerceIn(0f, 1f) * IMMERSIVE_FLOOR * 255f).roundToInt() shl 24
        }
        else -> cover
    }

    /**
     * The lower part of Split as a wash over the cover: the [panel]'s colour, with as much of the
     * picture through it as the style shows. It is drawn from the seam down, under the background
     * layers, wherever the ground of that layout is measured.
     */
    fun splitWash(panel: Int, showsCover: Boolean): Int = (panel and 0x00FFFFFF) or
            (((if (showsCover) 1f - FaceGeometry.Split.PANEL_ART_ALPHA else 1f) * 255f).roundToInt() shl 24)

    /**
     * The black that [face], where it is a scene, is given over the cover somebody put behind it, or 0. A scene is drawn
     * for a dark ground, with hairlines, lights and lettering of its own in it, and comes on black.
     * So a pale cover behind it is darkened until all of that is seen again, and the drawing keeps
     * its colours. A cover that is dark enough gets nothing.
     */
    fun sceneVeil(face: String, ground: GroundPicture): Int {
        // One that covers the whole glass hides the cover anyway.
        if (SceneFaces.of(face)?.coversGlass != false) return 0
        val veils = (0..SCENE_VEIL_STEPS).map { (it * 255f / 20f).roundToInt() shl 24 }
        return veils.firstOrNull { GroundVeil.under(it, ground.reading).typical <= SCENE_GROUND } ?: veils.last()
    }

    /** How dark the floor that Immersive stands its text on gets, from the middle to the edge. */
    const val IMMERSIVE_FLOOR = .74f

    /** The luminance on which the quieter lettering of a scene still reads, and the steps of a
     *  twentieth in which its cover is taken there. */
    private const val SCENE_GROUND = .10f
    private const val SCENE_VEIL_STEPS = 16

    private const val NEUTRAL_SPREAD = 6
    private const val OPAQUE = 0xFF000000.toInt()
}
