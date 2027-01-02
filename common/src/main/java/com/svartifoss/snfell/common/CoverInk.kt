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
 *  - over a pale ground an ink turns over, white to black and a colour to a dark tone of itself;
 *  - over a middle tone, or a cover that is pale in one part of the line and dark in another, no ink
 *    reads from end to end. Letters keep their light one there and get a soft shadow ([letters]).
 *
 * Shared by the watch and the phone's preview.
 */
object CoverInk {

    /**
     * The size of what is drawn, which decides how much it has to stand out. White is lost on a
     * ground lighter than [white]: on the tones just below it a large shape in white still reads
     * better than the same in black, whatever the ratio of the two says.
     */
    enum class Size(val ratio: Double, val white: Float, val quiet: Double = ratio) {
        /** A title or an icon. */
        LARGE(Legibility.GLYPH, .40f),

        /** An artist, a time, a caption. */
        SMALL(Legibility.TEXT, .30f),

        /** What is meant to stay behind the rest, like an outline or the next line of the lyrics. It
         *  turns over where it would be lost and never gets any stronger. */
        FAINT(Legibility.GLYPH, .40f, 0.0)
    }

    /** The [ink] of some letters, and whether they need the soft shadow as well. */
    data class Letters(val ink: Int, val shadowed: Boolean = false) {
        /** The ink at the [opacity] the user gave the line, which is a little more where the cover
         *  takes some of it away. */
        fun at(opacity: Float): Int = (ink and 0x00FFFFFF) or
                (((if (shadowed) opacity * 1.5f else opacity).coerceIn(0f, 1f) * 255f).roundToInt() shl 24)
    }

    /**
     * The layouts that write on the cover, or on a panel that lets it through. Chat and Frame have
     * bubbles and a card with inks of their own, and the scenes keep theirs ([sceneVeil]). Chat writes
     * the time under its bubble on the cover and asks for that line itself.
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

    /** Whether what is drawn in white is gone over most of [band]. */
    fun whiteIsLost(band: BackdropBand, size: Size = Size.LARGE): Boolean = band.typical > size.white

    /** An icon or a line of [designed] over [band], which is null where nothing was measured. */
    fun of(designed: Int, band: BackdropBand?, size: Size = Size.LARGE): Int {
        if (band == null || designed ushr 24 == 0) return designed
        val darkByDesign = Legibility.luminance(designed or OPAQUE) < band.typical && reads(designed, band, size.ratio)
        return settled(designed, band, size, light = !darkByDesign && !whiteIsLost(band, size))
    }

    /**
     * Letters of [designed] over [band]. Two colours in one sentence go the same way: [lead] is the
     * one that says which.
     */
    fun letters(designed: Int, band: BackdropBand?, size: Size = Size.LARGE, lead: Int = designed): Letters = when {
        band == null || designed ushr 24 == 0 -> Letters(designed)
        goesDark(lead or OPAQUE, band, size) -> Letters(settled(designed, band, size, light = false))
        band.high <= Size.SMALL.white && band.lightPart <= size.white ->
            Letters(settled(designed, band, size, light = true))
        else -> settled(designed, SHADED, size, light = true).let { ink ->
            val least = if (size == Size.FAINT) 0 else SHADED_ALPHA
            Letters((ink and 0x00FFFFFF) or (maxOf(ink ushr 24, least) shl 24), shadowed = true)
        }
    }

    /**
     * Letters in a colour that the user [picked]. It stays what they chose, and the soft shadow holds
     * it where it does not read. What is no letter stays as it is: a progress line is seen by the
     * part still to come, which turns over, and the title, the artist and the clock have a switch of
     * their own beside their colour.
     */
    fun picked(picked: Int, band: BackdropBand?, size: Size = Size.LARGE): Letters =
            Letters(picked, shadowed = band != null && picked ushr 24 != 0 && !reads(picked, band, size.ratio))

    /** The same on a [panel] of the layout's own, such as the bubbles of Chat, whatever the cover is. */
    fun onPanel(designed: Int, panel: Int, size: Size = Size.LARGE): Int = letters(
            designed, BackdropBand.uniform(Legibility.luminance(panel or OPAQUE).toFloat()), size).ink

    /**
     * Whether a dark ink is the one for a line in [solid]: over a cover that is pale along all of it,
     * or where the line is dark by design, as the title of Note is over a light cover, and reads. In
     * both, black has to be readable in the darkest part as well, or a letter or two would be gone.
     */
    private fun goesDark(solid: Int, band: BackdropBand, size: Size): Boolean {
        if (!blackReads(band)) return false
        val darkest = minOf(band.low, band.darkPart).toDouble()
        // A title of two lines runs down into the shade that a theme lays over the lower half.
        if (size == Size.LARGE && band.typical > VERY_PALE && blackReadsOn(band.darkest)) return true
        return (band.typical > Size.LARGE.white && band.low > PALE) ||
                (Legibility.luminance(solid) < darkest && Legibility.ratioToLuminance(solid, darkest) >= size.ratio)
    }

    /**
     * What a line in a colour of the cover starts from, so that one which read before it was measured
     * where it lies keeps its look: [base] at the tone that the [cover] as a whole asks for. A darker
     * one only counts where the whole of that is pale. On anything else it is for [letters] to find.
     */
    fun startOf(base: Int, cover: BackdropBand?, size: Size): Int {
        val adapted = Legibility.over(base, cover ?: return base, size.ratio)
        val lighter = Legibility.luminance(adapted) > Legibility.luminance(base)
        return if (lighter || (blackReads(cover) && cover.typical > Size.SMALL.white)) adapted else base
    }

    /** Whether black can be read on [band] from end to end. */
    private fun blackReads(band: BackdropBand): Boolean = blackReadsOn(minOf(band.low, band.darkPart))

    private fun blackReadsOn(ground: Float): Boolean =
            Legibility.ratioToLuminance(Legibility.BLACK, ground.toDouble()) >= Legibility.TEXT

    private fun settled(designed: Int, band: BackdropBand, size: Size, light: Boolean): Int {
        val solid = designed or OPAQUE
        val ink = if (isNeutral(solid)) neutral(solid, band, light) else coloured(solid, band, size.ratio, light)
        val visible = WindowColors.quietAlpha(
                ink, (designed ushr 24) / 255f, BackdropBand.uniform(band.typical), size.quiet)
        return (ink and 0x00FFFFFF) or ((visible * 255f).roundToInt() shl 24)
    }

    private fun neutral(solid: Int, band: BackdropBand, light: Boolean): Int {
        val best = if (light) Legibility.WHITE else Legibility.BLACK
        fun ratio(ink: Int) = Legibility.ratioToLuminance(ink, band.typical.toDouble())
        val sided = if (light) Legibility.luminance(solid) >= band.typical else Legibility.luminance(solid) <= band.typical
        return if (sided && ratio(solid) >= minOf(Legibility.GLYPH, ratio(best))) solid else best
    }

    /**
     * A colour of the cover or of the user's, on the [light] or the dark side of [band]. It is held
     * to [ratio] over the part it has least to stand out from, and where no tone gets that far, over
     * most of the band. On a middle tone white itself does not get there, and so a colour there has
     * to reach what a title does.
     */
    private fun coloured(solid: Int, band: BackdropBand, ratio: Double, light: Boolean): Int {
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
     * The black that [face], where it is a scene, is given over the cover somebody put behind it, or
     * 0. A scene is drawn for a dark ground, with hairlines, lights and lettering of its own in it,
     * and comes on black. So a pale cover behind it is darkened until all of that is seen again, and
     * the drawing keeps its colours. A cover that is dark enough gets nothing, and neither does a
     * background that somebody picked a [pale] colour for: there the words turn over, see `ScenePage`.
     */
    fun sceneVeil(face: String, ground: GroundPicture, pale: Boolean = false): Int {
        if (pale || SceneFaces.of(face) == null) return 0
        val veils = (0..SCENE_VEIL_STEPS).map { (it * 255f / 20f).roundToInt() shl 24 }
        return veils.firstOrNull { GroundVeil.under(it, ground.reading).typical <= SCENE_GROUND } ?: veils.last()
    }

    /** How dark the floor that Immersive stands its text on gets, from the middle to the edge. */
    const val IMMERSIVE_FLOOR = .74f

    /** The soft shadow of [letters]: its colour and how far it runs, in dp. */
    const val SHADOW: Int = 0xF2000000.toInt()
    const val SHADOW_BLUR_DP = 2.5f

    /**
     * How often letters of [sizeDp] with that shadow are drawn, one time over the other. Once, the blur
     * of a thin stroke leaves next to nothing under small ones, and they are as hard to read as they
     * were without it. The larger they are, the better they stand on the first.
     */
    fun shadowPasses(sizeDp: Float): Int = if (sizeDp < 20f) 3 else if (sizeDp < 30f) 2 else 1

    /** What letters with that shadow lie on, as far as their colour is concerned, and the least they
     *  are made visible: what shines through them is the cover that they are held against. */
    private val SHADED = BackdropBand.uniform(.13f)
    private const val SHADED_ALPHA = 0xE6

    /** What three quarters of a line have to be lighter than, for black to be its ink. */
    private const val PALE = .35f

    /** And what most of a title has to be lighter than, for the rest of it not to matter. */
    private const val VERY_PALE = .55f

    /** The luminance on which the quieter lettering of a scene still reads, and the steps of a
     *  twentieth in which its cover is taken there. */
    private const val SCENE_GROUND = .10f
    private const val SCENE_VEIL_STEPS = 16

    private const val NEUTRAL_SPREAD = 6
    private const val OPAQUE = 0xFF000000.toInt()
}
