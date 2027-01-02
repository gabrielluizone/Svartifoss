package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.common.scene.SceneLine

/**
 * Which optional pieces of track information each face's awake composition actually draws.
 *
 * Every face draws a title and an artist, but two smaller pieces are not universal: the playing app's
 * mark ([MiscPreferences.WEAR_SHOW_SOURCE_ICON] and its size and opacity on the Text page) and the
 * elapsed/total readout ([MiscPreferences.WEAR_TRACK_TIME_MODE] and the Text page's track-time
 * controls). The phone offered both on every face, so on a face that has no place for them the switch,
 * the mode and the typography moved nothing at all - which a theme author cannot tell from a setting
 * that is broken, and is the sort of thing only somebody building a theme ever finds.
 *
 * The same shape as [TextBlockPlacementSupport], for the same reason: the Player page, the Text page
 * and settings search all have to agree, and a registry in `common` is what keeps them from drifting
 * apart. `FaceElementsContractTest` (wear) pins it against the faces' own source, so a face that starts
 * drawing one of these - or stops - cannot leave the phone offering the wrong rows.
 */
object FaceElements {

    /**
     * Faces with nowhere for the source app's mark. Each is a composition, not an omission:
     *  - **chat** - the avatar beside the voice bubble is the cover, and the thread has no caption row.
     *  - **note** - one `Artist: Title` sentence and a cover disc; a glyph inside a sentence reads as
     *    a typo.
     *  - **verse** - the running head over the lyric reel is a single typographic line.
     *  - **metadata** - the identity header sits above a table whose rows already say where the track
     *    comes from.
     *  - the layouts of [SceneFaces], whose drawing has no place for it.
     */
    private val WITHOUT_SOURCE_ICON: Set<String> =
            setOf("chat", "note", "verse", "metadata") + SceneFaces.KEYS

    /**
     * Faces that draw no elapsed/total readout:
     *  - **carousel** - the covers are the content; the text under the rail is title, artist and
     *    the source badge, and nothing else competes with them.
     *  - **split** - the panel under the seam holds artist over title, sized for two lines.
     *  - **ribbon** - a portrait cover between four queue capsules; the rails show where the track
     *    sits in the queue, and the text under them is the title and the artist line.
     */
    private val WITHOUT_TRACK_TIME: Set<String> = setOf("carousel", "split", "ribbon") +
            SceneFaces.ALL.filterNot { it.drawsTime }.map { it.key }

    /**
     * Faces whose awake composition draws the Up Next pill (`wear_show_up_next_pill`) in the bottom
     * band the mini-button row would otherwise take.
     *
     * The pill is drawn by each face rather than by the host, because where the bottom band is free
     * is a property of the composition: Split's panel, Frame's card, Ribbon's rails and Carousel's
     * text all live there. Before this was written down the switch sat on the Panels page for
     * every face, the curated faces and Expressive drew it, and on the other eleven it did nothing -
     * while the phone's miniature drew it on four of those eleven anyway, so the one screen built
     * to show the setting claimed it worked where it did not. The Artist face draws it since its
     * block learned to stop above the bottom band.
     */
    val UP_NEXT_PILL_FACES: Set<String> = setOf(
            "expressive", "poster", "studio", "material", "immersive", "artist")

    fun drawsUpNextPill(face: String?): Boolean = face in UP_NEXT_PILL_FACES

    /**
     * Whether [face] draws [part] as a piece of its picture: letters filled with the cover, lying on
     * an arc or printed on paper. Every setting of a text reaches it there too, but for the two that
     * [lettersMove] and [linesCanBeChosen] are about.
     */
    fun isPictured(face: String?, part: SceneLine.Part): Boolean =
            SceneFaces.of(face)?.pictured?.contains(part) == true

    /** Whether space can be added between the letters of [part]: not on a board with a flap for each. */
    fun lettersMove(face: String?, part: SceneLine.Part): Boolean =
            SceneFaces.of(face)?.placed?.contains(part) != true

    /**
     * The layouts that settle by themselves what a text that does not fit does. A bubble of Chat is as
     * wide as its words, and the header of Metadata leaves two lines to the title so that its table
     * has room, whatever was stored for it when nothing asked.
     */
    private val OWN_LINES: Map<String, Set<SceneLine.Part>> = mapOf(
            "chat" to setOf(SceneLine.Part.TITLE, SceneLine.Part.ARTIST),
            "metadata" to setOf(SceneLine.Part.TITLE))

    /**
     * Whether it can be chosen what a [part] that does not fit does on [face]. A text that is drawn
     * along an arc or a band has one line there, which becomes smaller and is then cut.
     */
    fun linesCanBeChosen(face: String?, part: SceneLine.Part): Boolean =
            if (isPictured(face, part)) SceneFaces.of(face)?.lined?.contains(part) == true
            else OWN_LINES[face]?.contains(part) != true

    /** Faces whose awake composition draws the playing app's mark. */
    val SOURCE_ICON_FACES: Set<String> = ThemeAppearance.ALLOWED_BASE_FACES - WITHOUT_SOURCE_ICON

    /** Faces whose awake composition draws the elapsed/total track time. */
    val TRACK_TIME_FACES: Set<String> = ThemeAppearance.ALLOWED_BASE_FACES - WITHOUT_TRACK_TIME

    /**
     * Faces whose awake composition draws the cover itself even when the background style hides
     * the artwork (`PlayerBackgroundStyle.hidesArtwork`): Carousel's rail, Chat's avatar, Note's
     * disc, Ribbon's cards and Frame's card, and the scenes that show it.
     * `FaceElementsContractTest` (wear) pins it. Every other face shows the cover only through the
     * backdrop, or draws its own cover only while the backdrop shows one, so a hidden background
     * leaves it no picture at all.
     */
    val COVER_UNDER_HIDDEN_BACKGROUND_FACES: Set<String> =
            setOf("carousel", "chat", "note", "ribbon", "frame") +
                    SceneFaces.ALL.filter { it.drawsCover }.map { it.key }

    /**
     * Whether the artwork filter (`album_art_filter`) has a picture to act on: always while the
     * background shows the cover, and on a background that hides it only for a face that draws
     * the cover anyway. Offered elsewhere, the filter's thirty choices drew thirty identical
     * pictures - on the watch as well as in its picker. [ground] is the layout's own ground
     * (`wear_scene_ground`), which hides the background as well where there is one, and [layers] is
     * what lies over the cover.
     */
    fun artworkFilterApplies(
            face: String?, backgroundStyle: String?, ground: Boolean = false, layers: List<BackgroundLayer> = emptyList()
    ): Boolean =
            !PlayerBackgroundStyle.fromPreference(backgroundStyle).hidesArtwork && !groundCovers(face, ground) &&
                    !BackgroundLayerStack.coversArtwork(layers) ||
                    face in COVER_UNDER_HIDDEN_BACKGROUND_FACES

    /** Whether [face] lies on a ground of its own, [ground] being its setting, with the background behind it. */
    fun groundCovers(face: String?, ground: Boolean): Boolean = ground && face in SceneFaces.GROUNDED

    /** Layouts that show the time of day with hands, so that nothing about its text applies to them. */
    private val WITHOUT_CLOCK_TEXT: Set<String> =
            SceneFaces.ALL.filterNot { it.writesClock }.map { it.key }.toSet()

    fun writesClock(face: String?): Boolean = face !in WITHOUT_CLOCK_TEXT

    fun drawsSourceIcon(face: String?): Boolean = face in SOURCE_ICON_FACES

    fun drawsTrackTime(face: String?): Boolean = face in TRACK_TIME_FACES

    /**
     * Whether [face] writes its track time as a readout that the time count
     * ([MiscPreferences.WEAR_TRACK_TIME_COUNT]) can change: every face that draws one but
     * **metadata**, whose live position is a row of its table, labelled as the position and written
     * to the millisecond, so a time left there would contradict its own label.
     */
    fun countsTrackTime(face: String?): Boolean = drawsTrackTime(face) && face != "metadata"
}
