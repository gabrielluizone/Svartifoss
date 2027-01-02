package com.svartifoss.snfell.common.scene

import androidx.annotation.StringRes
import com.svartifoss.snfell.common.ActivityVisibility
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.R
import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.TextShadowStyle
import com.svartifoss.snfell.common.WatchTypography

/** One layout that is drawn once for both apps, and what it looks like before anybody changes it. */
class SceneFace internal constructor(
        val key: String,
        @param:StringRes val label: Int,
        /** The family of its text, a key of the font picker, and that of the clock and the time. */
        val font: String,
        val clockFont: String = font,
        val timeFont: String = font,
        val titleWeight: Int = 400,
        val artistWeight: Int = 400,
        val clockWeight: Int = 400,
        val timeWeight: Int = 400,
        /** The width of the title's letters in percent, for a family that has more than one. */
        private val titleWidth: Float = 100f,
        /** The family of the large clock of the always-on version. */
        private val aodClockFont: String = clockFont,
        /** Whether it says how far the song is in numbers. */
        val drawsTime: Boolean = true,
        /** Whether it shows how far the song is by itself, with a line, a hand or the whole drawing. */
        val drawsHeard: Boolean = true,
        /** Whether it writes the time of day, which hands can also show. */
        val writesClock: Boolean = true,
        /** Whether it shows the cover by itself, whatever the background setting says. */
        val drawsCover: Boolean = true,
        /** What is behind it until somebody chooses something else. */
        val background: PlayerBackgroundStyle = PlayerBackgroundStyle.HIDDEN,
        /** Whether it has playback buttons, [Scene.buttons]. */
        val hasButtons: Boolean = false,
        /** Whether it cuts the cover into a window of its own, which takes the chosen cover shape. */
        val hasCoverWindow: Boolean = false,
        /**
         * Whether it has a ground of its own and extras around the song, which the person can switch
         * off: [SceneMoment.ground] and [SceneMoment.details]. Off, the ground leaves the chosen
         * background to be seen: a layout is never all there is on the glass.
         */
        val dressed: Boolean = false,
        /** Whether it has a ground to switch off. Lava and Hourglass, for two, lie on the background. */
        val grounded: Boolean = false,
        /**
         * The text it draws by itself, as a part of its picture. Every setting of a text reaches it all
         * the same, through [SceneType], but for the two that the next two sets are about.
         */
        val pictured: Set<SceneLine.Part> = emptySet(),
        /** The text whose letters each have a place of their own, so that none can move: a flap of a
         *  board, a window of a counter. */
        val placed: Set<SceneLine.Part> = emptySet(),
        /** The text of [pictured] that can have more than one line, and as many as are chosen. */
        val lined: Set<SceneLine.Part> = emptySet(),
        /**
         * The key of its panels and its queue in [com.svartifoss.snfell.common.panel.PanelSkins]. It
         * is the layout's own, unless an older style already has that name.
         */
        val panels: String = key,
        own: Map<String, String> = emptyMap(),
        make: () -> Scene
) {
    // Made when it is first drawn. Everything else here is read by code that never draws.
    val scene: Scene by lazy(make)

    private val look: Map<String, String> by lazy {
        SHARED + mapOf(
                MiscPreferences.WEAR_FONT.key to font,
                MiscPreferences.WEAR_CLOCK_FONT.key to clockFont,
                MiscPreferences.WEAR_TRACK_TIME_FONT.key to timeFont,
                MiscPreferences.WEAR_TITLE_FONT_WEIGHT.key to titleWeight.toString(),
                MiscPreferences.WEAR_ARTIST_FONT_WEIGHT.key to artistWeight.toString(),
                MiscPreferences.WEAR_CLOCK_FONT_WEIGHT.key to clockWeight.toString(),
                MiscPreferences.WEAR_TRACK_TIME_FONT_WEIGHT.key to timeWeight.toString(),
                // Its own panels and queue, drawn under its key by [PanelSkins]; Basalt's queue
                // is the older style of the same name.
                MiscPreferences.WEAR_VOLUME_STYLE.key to panels,
                MiscPreferences.WEAR_QUICK_PANEL_STYLE.key to panels,
                MiscPreferences.WEAR_QUEUE_STYLE.key to panels,
                // Which also draws the time, the meter and the buttons of the progress screen.
                MiscPreferences.WEAR_SEEK_STYLE.key to panels) + own
    }

    internal val settings: Set<String> get() = look.keys

    /**
     * What a setting is on this layout until somebody changes it, or null for one it does not take.
     *
     * Every setting has an answer here, even where it is the ordinary one. A value left over from
     * the time when all layouts shared their settings was never chosen for a layout that did not
     * exist, and would otherwise reach this one after an update.
     */
    fun defaultFor(setting: String): String? = when (setting) {
        // The text has its place in the drawing.
        MiscPreferences.WEAR_TEXT_BLOCK_ALIGN.key, MiscPreferences.WEAR_TEXT_BLOCK_POSITION.key -> null
        else -> look[setting] ?: ORDINARY[setting]
    }

    /**
     * What its pictures are made from. The chosen colours and the switches are left out where they
     * change nothing in them, or the pictures would be made again for no reason. [type] is given to
     * every scene, since the names around a drawing follow the fonts too.
     */
    fun song(
            title: String, artist: String, cover: SceneCover?, colors: SceneColors, scale: Float,
            titleInk: Int?, artistInk: Int?, showTitle: Boolean, showArtist: Boolean,
            type: SceneTypes = SceneTypes(), fontRevision: Int = 0, coverShape: CoverShape? = null,
            titleHeld: Boolean = true, artistHeld: Boolean = true, page: Int? = null,
            heardInk: Int? = null
    ): SceneSong {
        val drawsTitle = SceneLine.Part.TITLE in pictured
        val drawsArtist = SceneLine.Part.ARTIST in pictured
        return SceneSong(title, artist, cover, colors, scale,
                titleInk.takeIf { drawsTitle }, artistInk.takeIf { drawsArtist },
                showTitle || !drawsTitle, showArtist || !drawsArtist,
                type.copy(title = ofPicture(type.title, drawsTitle), artist = ofPicture(type.artist, drawsArtist)),
                fontRevision, coverShape.takeIf { hasCoverWindow }, titleHeld || !drawsTitle, artistHeld || !drawsArtist, page,
                heardInk.takeIf { scene.writesOnHeard })
    }

    /**
     * The colour behind the drawing where somebody picked a pale background, [background], and the
     * scene has no ground of its own over it ([ground], for one that is [grounded]).
     */
    fun pageOf(background: GroundPicture?, ground: Boolean): Int? = background?.centre.takeUnless { grounded && ground }

    /** What lies around the letters of a text is a part of the pictures only where the text [isDrawn]. */
    private fun ofPicture(type: SceneType, isDrawn: Boolean): SceneType =
            if (isDrawn) type else type.copy(effects = null, mode = null)

    /** [family] as this layout sets [part] in it. Its own family has the width it was designed with. */
    fun fontOf(part: SceneLine.Part, family: String, weight: Int, italic: Boolean, size: Float?) =
            SceneFont(family, weight, italic = italic, opticalSize = size,
                    width = if (part == SceneLine.Part.TITLE && family == font) titleWidth else 100f)

    /** The family of the always-on clock, where [family] is the one chosen for the clock. */
    fun aodClockFamily(family: String): String = if (family == clockFont) aodClockFont else family

    private companion object {
        /** What all of them start with: nothing of the host's on the drawing. */
        val SHARED: Map<String, String> by lazy {
            mapOf(
                    MiscPreferences.ALWAYS_SHOW_TIME.key to "true",
                    MiscPreferences.WEAR_CLOCK_OPACITY.key to "72",
                    MiscPreferences.WEAR_TRACK_TIME_MODE.key to ActivityVisibility.ALWAYS,
                    MiscPreferences.WEAR_MINI_BUTTONS_MODE.key to ActivityVisibility.NEVER,
                    MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to "false",
                    MiscPreferences.WEAR_FONT_ALL_SCREENS.key to "true",
                    MiscPreferences.WEAR_ARTIST_TEXT_MODE.key to "shrink")
        }

        val ORDINARY: Map<String, String> by lazy {
            FaceScopedPreferences.SCOPED_DEFINITIONS.associate { it.key to it.defaultValue.toString() }
        }
    }
}

/**
 * The layouts that are drawn once, in this package, and shown by both apps.
 *
 * This is the only list of them. The registries that name layouts take their keys from here, so a
 * new one is its drawing, its test, its name and one entry.
 */
object SceneFaces {
    private val TITLE = setOf(SceneLine.Part.TITLE)
    private val SONG = setOf(SceneLine.Part.TITLE, SceneLine.Part.ARTIST)
    private val UPPERCASE = TextCase.UPPERCASE.preferenceValue

    /** The always-on screen as drawn has the time alone under the glass. With the title it is smaller. */
    private val HOUR_ALONE = mapOf(MiscPreferences.WEAR_AOD_SHOW_TRACK_INFO.key to "false")

    /** In the order they were approved in, which is the one the pickers have. */
    val ALL: List<SceneFace> = listOf(
            SceneFace("basalt", R.string.scene_basalt, font = "space_grotesk",
                    titleWeight = 600, drawsTime = false) { BasaltScene },
            SceneFace("satellite", R.string.scene_satellite, font = "outfit",
                    titleWeight = 600, hasCoverWindow = true) { SatelliteScene },
            SceneFace("movement", R.string.scene_movement, font = "marcellus", drawsTime = false,
                    writesClock = false, hasCoverWindow = true, dressed = true, grounded = true) { MovementScene },
            SceneFace("swell", R.string.scene_swell, font = "urbanist",
                    titleWeight = 800, artistWeight = 600, clockWeight = 600, timeWeight = 600,
                    pictured = SONG, lined = TITLE) { SwellScene },
            SceneFace("cassette", R.string.scene_cassette, font = "caveat",
                    clockFont = AppSceneFonts.GOOGLE_SANS, aodClockFont = "caveat", timeFont = "fira_code",
                    titleWeight = 700, artistWeight = 500, timeWeight = 500,
                    placed = setOf(SceneLine.Part.TIME)) { CassetteScene },
            SceneFace("acoustic", R.string.scene_acoustic, font = "fraunces",
                    titleWeight = 600, clockWeight = 500, hasCoverWindow = true,
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_SHADOW_STYLE.key to TextShadowStyle.GLOW.preferenceValue,
                            MiscPreferences.WEAR_ARTIST_SHADOW_STYLE.key to TextShadowStyle.GLOW.preferenceValue)) {
                AcousticScene
            },
            SceneFace("lunar", R.string.scene_lunar, font = "marcellus", drawsTime = false,
                    hasCoverWindow = true) { LunarScene },
            SceneFace("departures", R.string.scene_departures, font = "saira",
                    titleWeight = 600, artistWeight = 600, clockWeight = 600, timeWeight = 600,
                    drawsCover = false, pictured = SceneLine.Part.entries.toSet(), placed = SceneLine.Part.entries.toSet(),
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_CLOCK_COLOR_MODE.key to "custom",
                            MiscPreferences.WEAR_CLOCK_CUSTOM_COLOR.key to "#F3EFE2")) { DeparturesScene },
            SceneFace("cutout", R.string.scene_cutout, font = WatchTypography.FLEX_FONT_KEY,
                    titleWeight = 900, artistWeight = 600, clockWeight = 500, drawsTime = false,
                    pictured = TITLE, lined = TITLE,
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue)) { CutoutScene },
            SceneFace("tuner", R.string.scene_tuner, font = "saira",
                    titleWeight = 600, titleWidth = 87.5f, clockWeight = 500) { TunerScene },
            SceneFace("countdown", R.string.scene_countdown, font = WatchTypography.FLEX_FONT_KEY,
                    titleWeight = 700, artistWeight = 500, clockWeight = 500, timeWeight = 900,
                    // The large digits are the drawing, and take the settings of the track time. They
                    // have a switch of their own for running out with the song.
                    drawsHeard = false,
                    pictured = setOf(SceneLine.Part.TITLE, SceneLine.Part.ARTIST, SceneLine.Part.TIME),
                    own = mapOf(MiscPreferences.WEAR_CLOCK_OPACITY.key to "75")) { CountdownScene },
            SceneFace("ticket", R.string.scene_ticket, font = "bebas_neue", pictured = SONG, lined = TITLE, hasCoverWindow = true,
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_CLOCK_OPACITY.key to "100",
                            MiscPreferences.WEAR_CLOCK_FONT_TRACKING.key to "4",
                            MiscPreferences.WEAR_TRACK_TIME_FONT_TRACKING.key to "3")) { TicketScene },
            SceneFace("transit", R.string.scene_transit, font = "inter",
                    titleWeight = 750, artistWeight = 500, clockWeight = 500, timeWeight = 600, hasCoverWindow = true,
                    own = mapOf(MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "-2")) { TransitScene },
            SceneFace("side_a", R.string.scene_side_a, font = "jost",
                    titleWeight = 600, clockWeight = 500, drawsTime = false, pictured = SONG,
                    hasCoverWindow = true,
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_CLOCK_OPACITY.key to "100")) { SideAScene },
            SceneFace("wheel", R.string.scene_wheel, font = AppSceneFonts.GOOGLE_SANS,
                    titleWeight = 700, drawsTime = false, hasCoverWindow = true,
                    own = mapOf(MiscPreferences.WEAR_CLOCK_OPACITY.key to "100")) { WheelScene },
            SceneFace("stars", R.string.scene_stars, font = "marcellus", drawsTime = false, drawsCover = false,
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "2",
                            MiscPreferences.WEAR_ARTIST_FONT_TRACKING.key to "2")) { StarsScene },
            SceneFace("encore", R.string.scene_encore, font = WatchTypography.FLEX_FONT_KEY,
                    titleWeight = 900, artistWeight = 600, clockWeight = 600, drawsTime = false, drawsCover = false,
                    pictured = TITLE,
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_CLOCK_OPACITY.key to "75")) { EncoreScene },
            SceneFace("bento", R.string.scene_bento, font = AppSceneFonts.GOOGLE_SANS,
                    titleWeight = 700, hasCoverWindow = true,
                    own = mapOf(MiscPreferences.WEAR_CLOCK_OPACITY.key to "100")) { BentoScene },
            SceneFace("eight_bit", R.string.scene_eight_bit, font = "press_start_2p", dressed = true, grounded = true,
                    pictured = setOf(SceneLine.Part.ARTIST),
                    own = mapOf(
                            MiscPreferences.WEAR_CLOCK_OPACITY.key to "100",
                            MiscPreferences.WEAR_TITLE_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            // Its letters are as wide as they are high, and would cut most of a menu.
                            MiscPreferences.WEAR_FONT_ALL_SCREENS.key to "false")) { EightBitScene },
            SceneFace("kaleido", R.string.scene_kaleido, font = "outfit", titleWeight = 600,
                    grounded = true) { KaleidoScene },
            SceneFace("cookie", R.string.scene_cookie, font = AppSceneFonts.GOOGLE_SANS, titleWeight = 700,
                    drawsCover = false, background = PlayerBackgroundStyle.COVER, hasButtons = true, hasCoverWindow = true,
                    // It has a shade of its own, where its text is.
                    own = mapOf(MiscPreferences.DIM_ALBUM_ART.key to "false")) { CookieScene },
            // The ten the owner chose on 2026-12-30, from a preview of each.
            SceneFace(dressed = true, grounded = true, key = "geysir", label = R.string.scene_geysir, font = "sora", titleWeight = 600) {
                GeysirScene
            },
            SceneFace(dressed = true, key = "hourglass", label = R.string.scene_hourglass, font = "cormorant_garamond",
                    titleWeight = 600, artistWeight = 500, clockWeight = 600, drawsTime = false, own = HOUR_ALONE) { HourglassScene },
            SceneFace(dressed = true, grounded = true, key = "sonar", label = R.string.scene_sonar, font = "oxanium", clockFont = "share_tech_mono",
                    timeFont = "share_tech_mono", titleWeight = 600, hasCoverWindow = true,
                    own = mapOf(MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue)) {
                SonarScene
            },
            SceneFace(dressed = true, grounded = true, key = "instant", label = R.string.scene_instant, font = "shadows_into_light", clockFont = "dm_sans",
                    clockWeight = 500, drawsHeard = false,
                    // The photo as drawn has no bar on the always-on screen. It gets one when asked for.
                    own = mapOf(MiscPreferences.WEAR_AOD_SHOW_PROGRESS.key to "false")) { InstantScene },
            SceneFace(dressed = true, grounded = true, key = "rose_window", label = R.string.scene_rose_window, font = "cinzel", titleWeight = 700,
                    artistWeight = 500, clockWeight = 500, drawsTime = false, hasCoverWindow = true,
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue,
                            MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to TextCase.UPPERCASE.preferenceValue)) {
                RoseWindowScene
            },
            SceneFace(dressed = true, key = "lava", label = R.string.scene_lava, font = "shrikhand", clockFont = "dm_sans", clockWeight = 500,
                    drawsTime = false, drawsCover = false, own = HOUR_ALONE) { LavaScene },
            SceneFace(dressed = true, grounded = true, key = "neon_sign", label = R.string.scene_neon_sign, font = "pacifico", clockFont = "monoton",
                    timeFont = "dm_sans", drawsCover = false,
                    own = mapOf(
                            MiscPreferences.WEAR_TITLE_SHADOW_STYLE.key to TextShadowStyle.GLOW.preferenceValue,
                            MiscPreferences.WEAR_ARTIST_SHADOW_STYLE.key to TextShadowStyle.GLOW.preferenceValue)) {
                NeonSignScene
            },
            SceneFace(dressed = true, grounded = true, key = "console", label = R.string.scene_console, font = "vt323", drawsCover = false) {
                ConsoleScene
            },
            SceneFace(dressed = true, grounded = true, key = "contour", label = R.string.scene_contour, font = "overpass", clockFont = "space_mono",
                    timeFont = "space_mono", titleWeight = 800, drawsCover = false) { ContourScene },
            SceneFace(dressed = true, grounded = true, key = "enso", label = R.string.scene_enso, font = "instrument_serif",
                    drawsCover = false) { EnsoScene },
            // The twenty the owner chose on 2026-12-31, one for each kind of music. Each has its ground
            // and its extras to switch off, and takes the chosen cover shape and filter; what they
            // draw takes the cover's colours and moves with the song.
            genre("herbarium", R.string.scene_herbarium, "dm_serif_display", clockFont = "dm_sans", timeFont = "dm_sans") {
                HerbariumScene
            },
            genre("saddle", R.string.scene_saddle, "zilla_slab",
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to UPPERCASE,
                            MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "1")) { SaddleScene },
            genre("stack", R.string.scene_stack, "anton", clockFont = "oswald", timeFont = "oswald",
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to UPPERCASE,
                            MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "1")) { StackScene },
            genre("zine", R.string.scene_zine, "courier_prime", pictured = TITLE) { ZineScene },
            genre("choir", R.string.scene_choir, "playfair", titleWeight = 700) { ChoirScene },
            genre("lumen", R.string.scene_lumen, "montserrat",
                    own = mapOf(MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "3",
                            MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to UPPERCASE,
                            MiscPreferences.WEAR_ARTIST_FONT_TRACKING.key to "2")) { LumenScene },
            genre("datamosh", R.string.scene_datamosh, "silkscreen", clockFont = "dm_mono", timeFont = "dm_mono",
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to UPPERCASE)) { DatamoshScene },
            genre("cypher", R.string.scene_cypher, "staatliches",
                    own = mapOf(MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "1")) { CypherScene },
            genre("eight_oh_eight", R.string.scene_eight_oh_eight, "unbounded", titleWeight = 800,
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to UPPERCASE)) { EightOhEightScene },
            genre("overture", R.string.scene_overture, "bodoni_moda", titleWeight = 500,
                    own = mapOf(MiscPreferences.WEAR_ARTIST_TEXT_CASE.key to UPPERCASE,
                            MiscPreferences.WEAR_ARTIST_FONT_TRACKING.key to "2")) { OvertureScene },
            genre("keys", R.string.scene_keys, "spectral") { KeysScene },
            genre("hoarfrost", R.string.scene_hoarfrost, "cormorant_garamond", titleWeight = 500, artistWeight = 500,
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to UPPERCASE,
                            MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "3",
                            // Cold and grey until somebody chooses otherwise; the snow follows the cover.
                            MiscPreferences.ALBUM_ART_FILTER.key to "moonlight")) { HoarfrostScene },
            genre("penzance", R.string.scene_penzance, "libre_baskerville",
                    own = mapOf(MiscPreferences.ALBUM_ART_FILTER.key to "vintage")) { PenzanceScene },
            genre("anvil", R.string.scene_anvil, "russo_one",
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to UPPERCASE,
                            MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "1")) { AnvilScene },
            genre("porteira", R.string.scene_porteira, "alfa_slab_one", clockFont = "arvo", timeFont = "arvo") { PorteiraScene },
            genre("paredao", R.string.scene_paredao, "bungee", timeFont = "dm_sans", timeWeight = 500) { ParedaoScene },
            genre("calcadao", R.string.scene_calcadao, "josefin_sans", titleWeight = 600, artistWeight = 300,
                    clockWeight = 600) { CalcadaoScene },
            genre("laser", R.string.scene_laser, "michroma",
                    own = mapOf(MiscPreferences.WEAR_TITLE_TEXT_CASE.key to UPPERCASE,
                            MiscPreferences.WEAR_TITLE_FONT_TRACKING.key to "2",
                            MiscPreferences.WEAR_ARTIST_FONT_TRACKING.key to "1")) { LaserScene },
            genre("photocard", R.string.scene_photocard, "fredoka", titleWeight = 600, clockWeight = 500) { PhotocardScene },
            genre("lamplight", R.string.scene_lamplight, "indie_flower", clockFont = "nunito", timeFont = "nunito",
                    clockWeight = 600) { LamplightScene },
            // The six that were archived and drawn again on 2027-01-02, under the keys they always had,
            // so that whoever uses one keeps what they chose for it.
            remade("vinyl", R.string.scene_vinyl, "righteous", hasCoverWindow = true) { VinylScene },
            remade("halo", R.string.scene_halo, "poppins", titleWeight = 600, hasCoverWindow = true) { HaloScene },
            remade("aurora", R.string.scene_aurora, "plus_jakarta_sans", titleWeight = 700, artistWeight = 500,
                    clockWeight = 500, panels = "northern_lights") { AuroraScene },
            remade("eclipse", R.string.scene_eclipse, "jost", titleWeight = 500) { EclipseScene },
            remade("spectrum", R.string.scene_spectrum, "dm_sans", clockFont = "dm_mono", timeFont = "dm_mono",
                    titleWeight = 700, panels = "analyzer") { SpectrumScene },
            remade("depth", R.string.scene_depth, "nunito", titleWeight = 800, artistWeight = 600, clockWeight = 700,
                    timeWeight = 600, hasCoverWindow = true) { DepthScene })

    /**
     * One of the twenty layouts of 2026-12-31. All of them are pieces like the rest: their ground
     * and extras switch off, and their cover takes the chosen shape and the chosen filter.
     */
    private fun genre(
            key: String, @StringRes label: Int, font: String, clockFont: String = font, timeFont: String = font,
            titleWeight: Int = 400, artistWeight: Int = 400, clockWeight: Int = 400, timeWeight: Int = 400,
            pictured: Set<SceneLine.Part> = emptySet(),
            own: Map<String, String> = emptyMap(), make: () -> Scene
    ) = SceneFace(key, label, font = font, clockFont = clockFont, timeFont = timeFont, titleWeight = titleWeight,
            artistWeight = artistWeight, clockWeight = clockWeight, timeWeight = timeWeight, hasCoverWindow = true,
            dressed = true, grounded = true, pictured = pictured, own = own, make = make)

    /** One of the six layouts that came back from the archive: a ground and extras that switch off. */
    private fun remade(
            key: String, @StringRes label: Int, font: String, clockFont: String = font, timeFont: String = font,
            titleWeight: Int = 400, artistWeight: Int = 400, clockWeight: Int = 400, timeWeight: Int = 400,
            hasCoverWindow: Boolean = false, panels: String = key, make: () -> Scene
    ) = SceneFace(key, label, font = font, clockFont = clockFont, timeFont = timeFont, titleWeight = titleWeight,
            artistWeight = artistWeight, clockWeight = clockWeight, timeWeight = timeWeight,
            hasCoverWindow = hasCoverWindow, dressed = true, grounded = true, panels = panels, make = make)

    private val byKey = ALL.associateBy { it.key }

    val KEYS: Set<String> = byKey.keys

    /** The ones whose extras can be switched off, see [SceneFace.dressed]. */
    val DRESSED: Set<String> = ALL.filter { it.dressed }.map { it.key }.toSet()

    /** The ones whose own ground can be switched off, see [SceneFace.grounded]. Until it is, the chosen
     *  background is behind it, so the phone switches it off for a background that is picked. */
    val GROUNDED: Set<String> = ALL.filter { it.grounded }.map { it.key }.toSet()

    /**
     * The ones that draw the next song's cover, [SceneMoment.next]. Both apps hand it only to these,
     * since it is a picture to be kept in memory; Instant and Sonar were left out once, and their
     * next photo and contact never showed on the watch.
     */
    val SHOWS_NEXT: Set<String> = setOf("satellite", "instant", "sonar")

    /** The ones whose own progress can be switched off, see [SceneFace.drawsHeard]. */
    val PROGRESSING: Set<String> = ALL.filter { it.drawsHeard }.map { it.key }.toSet()

    /** The ones with playback buttons of their own. */
    val WITH_BUTTONS: Set<String> = ALL.filter { it.hasButtons }.map { it.key }.toSet()

    fun of(key: String?): SceneFace? = byKey[key]
}
