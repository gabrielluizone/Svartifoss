package com.svartifoss.snfell.common

import android.content.SharedPreferences
import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import com.svartifoss.snfell.common.scene.SceneFaces

/**
 * Watch-tab *appearance* preferences are scoped per now-playing face: the same base key holds an
 * independent value for each face, persisted as `"<baseKey>@<face>"`. Only the appearance keys in
 * [SCOPED_KEYS] are scoped; the face selector ([MiscPreferences.WEAR_SCREEN_FACE]) and every
 * behaviour preference stay global.
 *
 * Kept in `common` so the phone (UI + preview) and the watch resolve identical values. The phone
 * writes scoped keys through a `PreferenceDataStore`; the flat SharedPreferences sync
 * (`PreferencePusher`) then carries every `"<baseKey>@<face>"` entry to the watch unchanged.
 *
 * Resolution order for a built-in scoped string read (see [getString]):
 *  1. `"<baseKey>@<face>"` if explicitly set — the user customised this face.
 *  2. A non-default legacy global album-art style — preserves pre-preset artwork choices.
 *  3. [perFaceDefault] where one exists — drives consistent backgrounds/surfaces per layout.
 *  4. `"<baseKey>"` legacy global value — old installs keep their look for every other key.
 *  5. the definition's own default value.
 * Boolean and integer keys walk the same four steps minus the album-art carve-out (explicit,
 * [perFaceDefault], legacy global, definition default) — see [getBoolean] and [getInt].
 * Custom themes are stricter: they read only the fixed custom snapshot, then face/default values.
 */
object FaceScopedPreferences {

    const val SCOPE_SEPARATOR = "@"

    /** Appearance keys scoped per face. Everything else (behaviour, the face selector, history,
     *  ...) stays global. Mirrors the appearance keys declared in `res/xml/watch_face_settings.xml`
     *  minus `wear_screen_face`. */
    val SCOPED_KEYS: Set<String> = setOf(
            // A shared piece rather than one face's fixture - see AccentFloorStyle.
            "wear_accent_floor",
            // The background layer stack (BackgroundLayerStack). Scoped like every other
            // appearance key: a stack is composed against one face's geometry - a floor tuned to
            // sit under Verse's lyric band is wrong behind Metadata's table - and a saved theme
            // has to carry it or the theme is not the look it was saved from.
            "wear_background_layers",
            // Per face, not per app: "keep the screen on" is a property of the composition you are
            // looking at, not of the watch. A face you read (Verse, Chat) wants it; the one you
            // glance at does not, and paying its battery cost on every face to have it on one is
            // not a trade anyone would choose.
            "wear_keep_screen_on",
            "album_art_style",
            "album_art_filter",
            "album_art_blur_radius",
            "album_art_dim_strength",
            "ambient_album_art_opacity",
            "dim_album_art",
            "wear_player_shading_style",
            "wear_player_shading_intensity",
            "wear_shading_color_mode",
            "wear_shading_custom_color",
            "overlay_blur_radius",
            "always_show_time",
            "screen_buttons_bg_style",
            "screen_buttons_curve_style",
            "screen_buttons_opacity",
            "screen_buttons_shape",
            // The odd one out until now: the mini-button row's vertical offset was the only
            // screen_buttons_* key left global, so a row nudged up to clear one face's transport
            // controls moved on every other face too. It is layout, and layout differs per face -
            // Carousel hides the row entirely, Classic and Expressive put different things under
            // it. An existing global value still resolves as the legacy fallback, so nobody's
            // current position moves until they set one for a face.
            "screen_buttons_bottom_offset",
            // The odd one out until now: the mini-button row's vertical offset was the only
            // screen_buttons_* key left global, so a row nudged up to clear one face's transport
            // controls moved on every other face too. It is layout, and layout differs per face -
            // Carousel hides the row entirely, Classic and Expressive put different things under
            // it. An existing global value still resolves as the legacy fallback, so nobody's
            // current position moves until they set one for a face.
            // The odd one out until now: the mini-button row's vertical offset was the only
            // screen_buttons_* key left global, so a row nudged up to clear one face's transport
            // controls moved on every other face too. It is layout, and layout differs per face -
            // Carousel hides the row entirely, Classic and Expressive put different things under
            // it. An existing global value still resolves as the legacy fallback, so nobody's
            // current position moves until they set one for a face.
            // The odd one out until now: the mini-button row's vertical offset was the only
            // screen_buttons_* key left global, so a row nudged up to clear one face's transport
            // controls moved on every other face too. It is layout, and layout differs per face -
            // Carousel hides the row entirely, Classic and Expressive put different things under
            // it. An existing global value still resolves as the legacy fallback, so nobody's
            // current position moves until they set one for a face.
            "wear_album_art_fade",
            "wear_aod_style",
            "wear_aod_art_treatment",
            "wear_aod_color_mode",
            "wear_aod_custom_color",
            "wear_aod_intensity",
            "wear_aod_show_art",
            "wear_aod_show_clock",
            "wear_aod_show_battery",
            "wear_aod_show_date",
            "wear_aod_show_mini_buttons",
            "wear_aod_show_pills",
            "wear_aod_show_progress",
            "wear_aod_show_track_info",
            "wear_aod_show_transport",
            "wear_clock_color_mode",
            "wear_clock_custom_color",
            "wear_clock_opacity",
            // Scoped like every other clock control and like "wear_font" itself: a clock typeface
            // is chosen against one face's composition, so carrying it onto another is the same
            // mistake the per-face scoping exists to prevent.
            "wear_clock_font",
            // The lyrics typeface, for the lyrics screen and the Verse face alike. Scoped like
            // every other appearance key so a saved theme carries it - see WEAR_LYRICS_FONT.
            "wear_lyrics_font",
            // Both metadata lines can choose a family distinct from the default track family.
            // They belong to a face's composition for the same reason as the rest of typography.
            "wear_title_font",
            "wear_artist_font",
            // The elapsed/total readout is authored differently by each face, so both its font
            // override and its formatting deltas belong to the face whose composition it sits in.
            "wear_track_time_font",
            // The metadata face's blocks - see TrackMetadataFields.Group. Scoped, so a theme built
            // around that face can show everything while another theme keeps only the essentials.
            "wear_metadata_show_core",
            "wear_metadata_show_release",
            "wear_metadata_show_credits",
            "wear_metadata_show_identifiers",
            "wear_metadata_show_technical",
            "wear_metadata_show_playback",
            // Split's own backdrop control. Scoped like every other appearance key, so a saved
            // theme built on Split carries the panel treatment it was designed with.
            "wear_countdown_title_position",
            "wear_countdown_artist_position",
            "wear_countdown_drain",
            "wear_acoustic_strings",
            "wear_scene_ground",
            "wear_scene_details",
            "wear_split_panel",
            "wear_clock_font_weight",
            "wear_clock_font_italic",
            "wear_clock_font_scale",
            "wear_clock_font_tracking",
            "wear_clock_font_flex_width",
            "wear_clock_font_flex_optical_size",
            "wear_clock_font_flex_grade",
            "wear_clock_font_flex_roundness",
            "wear_lyrics_font_flex_width",
            "wear_lyrics_font_flex_optical_size",
            "wear_lyrics_font_flex_grade",
            "wear_lyrics_font_flex_roundness",
            "wear_track_time_font_weight",
            "wear_track_time_font_italic",
            "wear_track_time_font_scale",
            "wear_track_time_font_opacity",
            "wear_track_time_font_tracking",
            "wear_track_time_font_flex_width",
            "wear_track_time_font_flex_optical_size",
            "wear_track_time_font_flex_grade",
            "wear_track_time_font_flex_roundness",
            "wear_clock_adaptive_contrast",
            "wear_artist_color_mode",
            "wear_artist_custom_color",
            "wear_artist_desaturated",
            "wear_color_treatment",
            "wear_normal_color",
            // Pairs with wear_normal_color and has to be scoped with it: the Normal treatment is a
            // per-face choice, so "one colour or a derived palette" is too. Left global it was also
            // the one key on the Watch face screen that changed every face at once, which is
            // exactly what AppearancePreferenceScopingTest exists to catch.
            "wear_normal_color_multi",
            "wear_color_modifier",
            "wear_color_hue_shift",
            "wear_album_accent_source",
            "wear_title_font_weight",
            "wear_title_font_italic",
            "wear_title_font_scale",
            "wear_title_font_opacity",
            "wear_title_font_tracking",
            "wear_title_text_case",
            "wear_title_font_flex_width",
            "wear_title_font_flex_optical_size",
            "wear_title_font_flex_grade",
            "wear_title_font_flex_roundness",
            "wear_artist_font_weight",
            "wear_artist_font_italic",
            "wear_artist_font_scale",
            "wear_artist_font_opacity",
            "wear_artist_font_tracking",
            "wear_artist_text_case",
            "wear_artist_font_flex_width",
            "wear_artist_font_flex_optical_size",
            "wear_artist_font_flex_grade",
            "wear_artist_font_flex_roundness",
            "wear_artist_adaptive_contrast",
            "wear_title_color_mode",
            "wear_title_custom_color",
            "wear_title_adaptive_contrast",
            "wear_progress_gradient",
            "wear_source_icon_scale",
            "wear_source_icon_opacity",
            "wear_font_flex_width",
            "wear_font_flex_optical_size",
            "wear_font_flex_grade",
            "wear_font_flex_roundness",
            "wear_classic_icons_visible",
            "wear_dynamic_accent",
            "wear_edge_progress_visible",
            "wear_edge_seek_enabled",
            // Per face like the ring it is drawn on: a face that hides the edge arc has
            // nowhere to put the tick, so a global value would be meaningless on some
            // faces and load-bearing on others.
            "wear_seek_marker",
            // The drawing of the play and pause marks (TransportGlyphs). Per face because the faces
            // draw them at different sizes and in different company, and a theme that pairs
            // Expressive's rounded marks with Material's outlined ones has to carry both.
            "wear_play_icon",
            "wear_pause_icon",
            "wear_expressive_seek_mode",
            "wear_font",
            // Queue, menus and Quick actions are opened from a face, so whether they inherit its
            // typeface belongs to that face/theme too. A legacy global value remains the fallback.
            "wear_font_all_screens",
            "wear_carousel_card_shape",
            "wear_note_cover_shape",
            "wear_note_show_cover",
            "wear_title_centered",
            "wear_artist_text_mode",
            "wear_album_art_source",
            "wear_text_block_align",
            "wear_text_block_position",
            "wear_chat_cover_shape",
            "wear_chat_show_cover",
            "wear_metadata_cover_shape",
            "wear_metadata_show_cover",
            "wear_cover_shape",
            "wear_internal_progress_visible",
            "wear_accent_floor_color_mode",
            "wear_accent_floor_custom_color",
            "wear_overlay_backdrop_style",
            "wear_progress_color_mode",
            "wear_progress_custom_color",
            "wear_progress_desaturated",
            "wear_progress_style",
            "wear_progress_layout",
            "wear_queue_style",
            // The queue's outline and cover cut, chosen apart from its style but scoped with it:
            // a theme that pairs Tonal with square corners has to carry both halves of that.
            "wear_queue_row_shape",
            "wear_queue_cover_shape",
            "wear_quick_panel_shortcut_cover",
            "wear_list_row_size",
            "wear_mini_buttons_mode",
            "wear_gestures_mode",
            // wear_quick_panel_source is deliberately NOT scoped: it drives a phone-side binding
            // (whether the notification's media actions are mirrored), which has no per-face notion.
            "wear_quick_panel_style",
            "wear_quick_panel_layout",
            "wear_up_next_pill_style",
            "wear_show_up_next_pill",
            "wear_quick_panel_color_mode",
            // The lyrics and queue screens each resolve one accent of their own. Scoped like
            // every other surface colour, so a saved theme carries them: a theme built for
            // reading along wants a different line colour than one built around the cover.
            "wear_lyrics_color_mode",
            "wear_lyrics_custom_color",
            "wear_queue_color_mode",
            "wear_queue_custom_color",
            // Per-element Tone. Scoped like every other appearance key, and like the global
            // tone it defaults to, so a saved theme carries the tone each element was built with.
            "wear_title_color_modifier",
            "wear_artist_color_modifier",
            "wear_clock_color_modifier",
            // Per-surface backgrounds. Scoped like the shared one they default to, so a saved
            // theme carries whichever surfaces were given a background of their own.
            "wear_volume_backdrop_style",
            "wear_progress_backdrop_style",
            "wear_quick_panel_backdrop_style",
            "wear_queue_backdrop_style",
            "wear_lyrics_backdrop_style",
            "wear_quick_panel_custom_color",
            "wear_screen_theme",
            "wear_center_touch_size",
            "wear_transport_style",
            "wear_skip_icon",
            "wear_quadrant_tap_flash",
            "wear_seek_style",
            "wear_seek_layout",
            "wear_show_source_icon",
            "wear_show_track_artist",
            "wear_show_track_title",
            "wear_title_text_mode",
            // The title/artist shadow. Scoped like the rest of the typography: a shadow
            // tuned to lift a title off a full-bleed cover is wrong on a face that paints
            // its own dark panel, and a saved theme has to carry it.
            "wear_title_shadow_style",
            "wear_title_shadow_color_mode",
            "wear_title_shadow_custom_color",
            "wear_title_shadow_strength",
            "wear_artist_shadow_style",
            "wear_artist_shadow_color_mode",
            "wear_artist_shadow_custom_color",
            "wear_artist_shadow_strength",
            "wear_title_outline_style",
            "wear_title_outline_color_mode",
            "wear_title_outline_custom_color",
            "wear_artist_outline_style",
            "wear_artist_outline_color_mode",
            "wear_artist_outline_custom_color",
            "wear_title_text_bg_style",
            "wear_title_text_bg_color_mode",
            "wear_title_text_bg_custom_color",
            "wear_title_text_bg_opacity",
            "wear_artist_text_bg_style",
            "wear_artist_text_bg_color_mode",
            "wear_artist_text_bg_custom_color",
            "wear_artist_text_bg_opacity",
            "wear_track_time_mode",
            "wear_volume_style",
            "wear_volume_layout",
            "wear_volume_color_mode",
            "wear_volume_custom_color"
    )

    /** Typed definitions that form one complete materialized appearance snapshot. Derived from
     *  the same export registry used by backup so a new scoped preference cannot silently be
     *  omitted by profile creation/import code. */
    val SCOPED_DEFINITIONS: List<PreferenceDefinition<*>> by lazy {
        MiscPreferences.EXPORTABLE.filter { it.key in SCOPED_KEYS }
    }

    val SCOPED_DEFINITIONS_BY_KEY: Map<String, PreferenceDefinition<*>> by lazy {
        SCOPED_DEFINITIONS.associateBy { it.key }
    }

    fun isScoped(baseKey: String): Boolean = baseKey in SCOPED_KEYS

    fun scopedKey(baseKey: String, face: String): String = baseKey + SCOPE_SEPARATOR + face

    /**
     * The keys in [stored] that hold one of [baseKeys], for every face as well as for no face.
     *
     * A new install already stores thousands of settings, and both apps look through all of them
     * while they start. So nothing is put together for each key that is looked at.
     */
    fun storedKeysOf(baseKeys: Collection<String>, stored: Iterable<String>): List<String> {
        val scoped = baseKeys.map { it + SCOPE_SEPARATOR }
        return stored.filter { key -> key in baseKeys || scoped.any { key.startsWith(it) } }
    }

    fun scopeFor(context: AppearanceContext): String = when (context) {
        is AppearanceContext.BuiltIn -> context.baseFace
        is AppearanceContext.Custom -> ThemeAppearance.CUSTOM_SCOPE
    }

    /** Whether the active context contains an explicit value for this appearance key. Custom
     *  contexts deliberately never consult a global or base-face value. */
    fun containsExplicitValue(
            prefs: SharedPreferences,
            baseKey: String,
            context: AppearanceContext
    ): Boolean = when (context) {
        is AppearanceContext.BuiltIn ->
            prefs.contains(scopedKey(baseKey, context.baseFace)) || prefs.contains(baseKey)
        is AppearanceContext.Custom ->
            prefs.contains(scopedKey(baseKey, ThemeAppearance.CUSTOM_SCOPE))
    }

    /** A face with an authored treatment already has a baseline for the legacy accent switch. */
    fun usesColorTreatment(prefs: SharedPreferences, context: AppearanceContext): Boolean {
        val key = MiscPreferences.WEAR_COLOR_TREATMENT.key
        return perFaceDefault(context.baseFace, key) != null || containsExplicitValue(prefs, key, context)
    }

    /** Faces whose now-playing look is built from the album-art accent. Their overlay/panel
     *  surfaces default to the matching album-accent styles so the quick panel / volume / seek /
     *  queue read as part of the same composition instead of a neutral grey. */
    private val ALBUM_ACCENT_FACES = setOf(
            "expressive", "vinyl", "poster", "studio", "halo", "aurora", "eclipse", "spectrum", "material")

    /** Per-face default overrides (base key -> value). Only the surface styles differ, and only on
     *  album-accent faces; every other key falls through to its global default. */
    private val ALBUM_ACCENT_SURFACE_DEFAULTS = mapOf(
            "wear_quick_panel_style" to "tonal",
            "wear_queue_style" to "tonal",
            "wear_volume_style" to "tonal",
            "wear_seek_style" to "expressive"
            // wear_overlay_backdrop_style stays "follow": with tonal content it already resolves
            // to SOLID_ALBUM (see OverlayBackdropResolver), so the blur backdrop follows the album.
    )

    /**
     * Faces that compose the whole screen themselves, edge to edge, and so cannot share the band
     * the standard chrome expects to own.
     *
     * Split's lower half is a solid panel holding the track text; Ribbon's title occupies the
     * bottom band below its tall cover; Frame carries a full card through that band. On all three,
     * the mini-button row lands on top of the composition rather than beside it. Neither wants the
     * edge progress arc either - Ribbon already has a deliberate rim of colour, while an arc around
     * Split's two-tone card or Frame's inset card reads as a stray ring.
     */
    private val SELF_COMPOSED_FACES = setOf("split", "verse", "ribbon", "frame")

    /** Defaults only - both keys stay face-scoped and switchable like any other appearance key, so
     *  a user who wants the mini buttons back on these faces simply turns them on. */
    private val SELF_COMPOSED_DEFAULTS = mapOf(
            MiscPreferences.WEAR_MINI_BUTTONS_MODE.key to ActivityVisibility.NEVER,
            MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to "false"
    )

    /**
     * Verse's own additions on top of [SELF_COMPOSED_DEFAULTS].
     *
     * The accent floor is a *default* here, not a fixture: the treatment is a shared piece any face
     * can wear (see [AccentFloorStyle]), and this face simply ships wearing it because its
     * composition was designed around one. Turning it off on Verse is as ordinary as turning it on
     * anywhere else.
     */
    private val VERSE_DEFAULTS = SELF_COMPOSED_DEFAULTS + mapOf(
            MiscPreferences.WEAR_ACCENT_FLOOR.key to AccentFloorStyle.STANDARD.preferenceValue
    )

    /**
     * Split's own additions on top of [SELF_COMPOSED_DEFAULTS]. The source-app badge is not a
     * decoration on this face - it is the notification card's app icon, the element that makes the
     * composition read as a card at all - so it defaults on rather than following the global
     * preference, which a user may well have turned off for the faces where it *is* decoration.
     */
    private val SPLIT_DEFAULTS = SELF_COMPOSED_DEFAULTS +
            (MiscPreferences.WEAR_SHOW_SOURCE_ICON.key to "true")

    /**
     * Note's one override. It leaves the bottom band free, so unlike [SELF_COMPOSED_FACES] its
     * mini-button row stays on - that row is how anything is reached on a face with no controls of
     * its own. The edge arc still goes, because a ring around a deliberately empty screen is the
     * one decoration this composition cannot absorb.
     */
    private val NOTE_DEFAULTS = mapOf(
            MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to "false"
    )

    /**
     * Ribbon's rails are designed against a persistent clock.
     *
     * It shipped pinning the artist line to a fixed lilac (`wear_artist_color_mode` = custom,
     * `#D7A5F2`), taken from the reference sketch - where that colour was the *album's*, on a
     * sketch of one album. A face that hardcodes it stays lilac for every record after it, which
     * is precisely the thing every other face's colour resolution exists to avoid. The artist line
     * follows the music here like everywhere else; the custom mode is still one tap away for
     * anyone who wants a fixed colour.
     */
    private val RIBBON_DEFAULTS = SELF_COMPOSED_DEFAULTS + ALBUM_ACCENT_SURFACE_DEFAULTS + mapOf(
            MiscPreferences.ALWAYS_SHOW_TIME.key to "true"
    )

    /** Frame composes the whole screen as one card, so it shares [SELF_COMPOSED_DEFAULTS]; the
     *  card is tinted from the album, so it also wants the album-accent overlay surfaces rather
     *  than a neutral grey quick panel appearing over it. */
    private val FRAME_DEFAULTS = SELF_COMPOSED_DEFAULTS + ALBUM_ACCENT_SURFACE_DEFAULTS

    /**
     * Chat used to sit in [SELF_COMPOSED_FACES] for the same reason the others do - its thread runs
     * to the bottom of the screen, and the shared mini-button row landed on top of the round
     * actions already there.
     *
     * It no longer needs that. The face *hosts* the row now (see
     * [MiniButtonPlacement.isHostedByFace]): its own circles are the configured mini buttons, one
     * per slot, so there is nothing left to collide with, and defaulting them off would only hide
     * the buttons a user configured from the one face built to show them. The edge arc still goes,
     * because that is a full-screen decoration and the composition does run edge to edge.
     */
    private val CHAT_DEFAULTS = mapOf(
            MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to "false"
    )

    /**
     * The 2017 original's own settings - see [FaceGeometry.Matejdro] for why this is a View face.
     *
     * Everything here is something matejdro's WearMusicCenter actually did, restored as a *default*
     * so the face arrives looking like the app it honours while staying as editable as any other.
     * The face itself carries none of it: it owns the two proportional text bands and nothing else,
     * which is the line every face in this app is held to.
     *
     * The artist colour is the one entry worth justifying, because [RIBBON_DEFAULTS] records the
     * opposite lesson - a face must not pin the artist line to a colour taken from one album's
     * sketch, because it then stays that colour for every record after it. White is not that. It is
     * achromatic, so it competes with no cover, and it is what the original literally drew
     * (`@color/white` on both lines); following the album here would be reproducing this app's
     * look, not the one being honoured. The album-derived modes remain one tap away.
     */
    private val MATEJDRO_DEFAULTS = mapOf(
            // "normal", not the historical "custom" alias SurfaceColorTreatment.fromPreference
            // still accepts for old backups - the two resolve to the exact same treatment and
            // fixed colour, but "custom" is a legacy spelling the settings UI only ever migrates
            // *away* from, and the community-gallery vocabulary (correctly) only recognises the
            // current one.
            MiscPreferences.WEAR_ARTIST_COLOR_MODE.key to "normal",
            MiscPreferences.WEAR_ARTIST_CUSTOM_COLOR.key to "#FFFFFF",
            // The original declared uniform auto-size for both bands. Inheriting the global
            // artist default (static) would keep this upper band at its maximum size and clip a
            // long credit instead of letting OutlineTextView fit it to the band's width and
            // height. This is a face default, so other faces retain their historical static line.
            MiscPreferences.WEAR_ARTIST_TEXT_MODE.key to TitleTextMode.SMART,
            // No bundled font, and no `fontFamily` anywhere in the original's resources: it drew
            // both lines in the Wear OS system face. "roboto" is this catalogue's key for exactly
            // that (Typeface.DEFAULT / FontFamily.Default), so the homage needs nothing shipped.
            MiscPreferences.WEAR_FONT.key to "roboto",
            // The original showed no progress of any kind - neither a bezel arc nor an inline one.
            MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to "false",
            MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE.key to "false",
            // Nor a mini-button row: the four quadrants were the whole control surface, and a row
            // across the bottom band would sit on top of the title this face gives two thirds to.
            MiscPreferences.WEAR_MINI_BUTTONS_MODE.key to ActivityVisibility.NEVER,
            // The source-app mark beside the artist is this app's addition; the original had none.
            MiscPreferences.WEAR_SHOW_SOURCE_ICON.key to "false",
            // Nor an elapsed/total readout. It matters more here than on a face that merely omits
            // it: this one's two lines are *weighted* bands, so a third, fixed-height row would
            // take its space off both of them before the weights are shared out.
            MiscPreferences.WEAR_TRACK_TIME_MODE.key to ActivityVisibility.NEVER,
            // An even filter across the whole cover, which is what `android:alpha` on a full-screen
            // ImageView is. See FaceGeometry.Matejdro.DIM_STRENGTH_PERCENT for the conversion.
            MiscPreferences.WEAR_PLAYER_SHADING_STYLE.key to
                    PlayerShadingStyle.FULL_FILTER.preferenceValue,
            MiscPreferences.ALBUM_ART_DIM_STRENGTH.key to
                    FaceGeometry.Matejdro.DIM_STRENGTH_PERCENT.toString()
    )

    /**
     * The Artist face's own composition, expressed as defaults rather than as fixtures.
     *
     * The face exists to put the performer's name first, against their own picture, so it arrives
     * with the text block pinned to the leading edge and grounded at the foot of the screen - the
     * arrangement it was drawn for. Both are ordinary [TextBlockAlign]/[TextBlockPosition] values,
     * not a special case at the draw site, which is what lets someone centre it or lift it to the
     * top without the face fighting them. The same is true of the picture: the face ships on the
     * [AlbumArtSource.ARTIST] *source* and on the plain full-bleed treatment
     * [PlayerBackgroundStyle.defaultForFace] gives any unlisted face, so both halves of "a
     * photograph of the performer, untreated" are ordinary values a user can change independently.
     */
    private val ARTIST_DEFAULTS = ALBUM_ACCENT_SURFACE_DEFAULTS + mapOf(
            MiscPreferences.WEAR_ALBUM_ART_SOURCE.key to AlbumArtSource.ARTIST.preferenceValue,
            MiscPreferences.WEAR_TEXT_BLOCK_ALIGN.key to TextBlockAlign.START.preferenceValue,
            MiscPreferences.WEAR_TEXT_BLOCK_POSITION.key to TextBlockPosition.BOTTOM.preferenceValue,
            MiscPreferences.WEAR_SHOW_SOURCE_ICON.key to "true",
            MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to "false"
    )

    /** Glance carries the cover palette from the transport into the rounded panel surfaces. */
    private val GLANCE_DEFAULTS = ALBUM_ACCENT_SURFACE_DEFAULTS + mapOf(
            MiscPreferences.WEAR_COLOR_TREATMENT.key to SurfaceColorTreatment.MATERIAL_YOU_VALUE,
            MiscPreferences.WEAR_COLOR_MODIFIER.key to "none",
            MiscPreferences.WEAR_DYNAMIC_ACCENT.key to "true",
            MiscPreferences.WEAR_FONT.key to WatchTypography.FLEX_FONT_KEY,
            MiscPreferences.WEAR_FONT_ALL_SCREENS.key to "true",
            MiscPreferences.WEAR_TITLE_FONT_WEIGHT.key to "600",
            MiscPreferences.WEAR_ARTIST_FONT_WEIGHT.key to "450",
            MiscPreferences.WEAR_TRACK_TIME_FONT.key to WatchTypography.FLEX_FONT_KEY,
            MiscPreferences.WEAR_TRACK_TIME_FONT_WEIGHT.key to "550",
            MiscPreferences.WEAR_TRACK_TIME_FONT_SCALE.key to "105",
            MiscPreferences.WEAR_TRACK_TIME_MODE.key to ActivityVisibility.ALWAYS,
            MiscPreferences.WEAR_ACCENT_FLOOR.key to AccentFloorStyle.SOFT.preferenceValue,
            MiscPreferences.WEAR_TRANSPORT_STYLE.key to TransportColors.OWN,
            MiscPreferences.WEAR_PLAY_ICON.key to TransportGlyph.A.preferenceValue,
            MiscPreferences.WEAR_PAUSE_ICON.key to TransportGlyph.A.preferenceValue,
            MiscPreferences.WEAR_SKIP_ICON.key to "a",
            MiscPreferences.WEAR_MINI_BUTTONS_MODE.key to ActivityVisibility.ALWAYS,
            MiscPreferences.WEAR_SCREEN_BUTTONS_BG.key to "uniform_glass",
            MiscPreferences.WEAR_SCREEN_BUTTONS_CURVE_STYLE.key to MiniButtonPlacement.ARC.value,
            MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to "false",
            MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE.key to "false",
            MiscPreferences.WEAR_SHOW_SOURCE_ICON.key to "false",
            MiscPreferences.WEAR_ARTIST_COLOR_MODE.key to "normal",
            MiscPreferences.WEAR_ARTIST_CUSTOM_COLOR.key to "#C4C7CB",
            MiscPreferences.WEAR_OVERLAY_BACKDROP_STYLE.key to "horizon",
            MiscPreferences.WEAR_QUEUE_ROW_SHAPE.key to "pill",
            MiscPreferences.WEAR_QUEUE_COVER_SHAPE.key to "rounded",
            MiscPreferences.WEAR_QUICK_PANEL_STYLE.key to "glass_tonal",
            MiscPreferences.WEAR_QUICK_PANEL_LAYOUT.key to "stacked",
            MiscPreferences.WEAR_UP_NEXT_PILL_STYLE.key to "dynamic",
            MiscPreferences.WEAR_VOLUME_LAYOUT.key to "meter",
            MiscPreferences.WEAR_PROGRESS_LAYOUT.key to "inset",
            MiscPreferences.WEAR_PROGRESS_STYLE.key to "solid",
            MiscPreferences.WEAR_PROGRESS_GRADIENT.key to "false",
            MiscPreferences.WEAR_PROGRESS_COLOR_MODE.key to "follow",
            MiscPreferences.WEAR_SEEK_STYLE.key to "compact_pill",
            MiscPreferences.WEAR_SEEK_LAYOUT.key to "timeline",
            MiscPreferences.WEAR_AOD_SHOW_ART.key to "false",
            MiscPreferences.WEAR_AOD_COLOR_MODE.key to "album"
    )

    /** KitKat pairs full-bleed artwork and light Roboto with one Holo blue across its panels. */
    private const val HOLO_BLUE = "#33B5E5"
    private val KITKAT_DEFAULTS = SELF_COMPOSED_DEFAULTS + mapOf(
            MiscPreferences.WEAR_COLOR_TREATMENT.key to "normal",
            MiscPreferences.WEAR_NORMAL_COLOR.key to HOLO_BLUE,
            MiscPreferences.WEAR_NORMAL_COLOR_MULTI.key to "false",
            MiscPreferences.WEAR_COLOR_MODIFIER.key to "none",
            MiscPreferences.WEAR_TRANSPORT_STYLE.key to TransportColors.OUTLINE,
            MiscPreferences.WEAR_PLAY_ICON.key to TransportGlyph.D.preferenceValue,
            MiscPreferences.WEAR_PAUSE_ICON.key to TransportGlyph.D.preferenceValue,
            MiscPreferences.WEAR_SKIP_ICON.key to "d",
            MiscPreferences.WEAR_FONT.key to "roboto",
            MiscPreferences.WEAR_FONT_ALL_SCREENS.key to "true",
            MiscPreferences.WEAR_TITLE_FONT_WEIGHT.key to "300",
            MiscPreferences.WEAR_ARTIST_FONT_WEIGHT.key to "400",
            MiscPreferences.WEAR_ARTIST_COLOR_MODE.key to "normal",
            MiscPreferences.WEAR_ARTIST_CUSTOM_COLOR.key to "#DDE4E8",
            MiscPreferences.WEAR_TRACK_TIME_FONT.key to "roboto",
            MiscPreferences.WEAR_TRACK_TIME_FONT_WEIGHT.key to "500",
            MiscPreferences.WEAR_TRACK_TIME_MODE.key to ActivityVisibility.ALWAYS,
            MiscPreferences.WEAR_PROGRESS_COLOR_MODE.key to "follow",
            MiscPreferences.WEAR_PROGRESS_CUSTOM_COLOR.key to HOLO_BLUE,
            MiscPreferences.WEAR_PLAYER_SHADING_STYLE.key to PlayerShadingStyle.FULL_FILTER.preferenceValue,
            MiscPreferences.ALBUM_ART_DIM_STRENGTH.key to "115",
            MiscPreferences.ALWAYS_SHOW_TIME.key to "true",
            MiscPreferences.WEAR_SHOW_SOURCE_ICON.key to "false",
            MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE.key to "true",
            MiscPreferences.WEAR_OVERLAY_BACKDROP_STYLE.key to "graphite",
            MiscPreferences.WEAR_QUEUE_STYLE.key to "slab",
            MiscPreferences.WEAR_QUEUE_ROW_SHAPE.key to "rounded",
            MiscPreferences.WEAR_QUEUE_COVER_SHAPE.key to "square",
            MiscPreferences.WEAR_QUICK_PANEL_STYLE.key to "slab",
            MiscPreferences.WEAR_QUICK_PANEL_LAYOUT.key to "stacked",
            MiscPreferences.WEAR_VOLUME_STYLE.key to "segments",
            MiscPreferences.WEAR_VOLUME_LAYOUT.key to "meter",
            MiscPreferences.WEAR_PROGRESS_STYLE.key to "hairline",
            MiscPreferences.WEAR_PROGRESS_LAYOUT.key to "edge",
            MiscPreferences.WEAR_PROGRESS_GRADIENT.key to "false",
            MiscPreferences.WEAR_SEEK_STYLE.key to "outline_square",
            MiscPreferences.WEAR_SEEK_LAYOUT.key to "timeline_bottom",
            MiscPreferences.WEAR_SCREEN_BUTTONS_BG.key to "outline",
            MiscPreferences.WEAR_SCREEN_BUTTONS_SHAPE.key to "rounded_rect_small",
            MiscPreferences.WEAR_AOD_SHOW_ART.key to "false",
            MiscPreferences.WEAR_AOD_COLOR_MODE.key to "custom",
            MiscPreferences.WEAR_AOD_CUSTOM_COLOR.key to HOLO_BLUE
    )

    fun perFaceDefault(face: String, baseKey: String): String? = when {
        baseKey == MiscPreferences.ALBUM_ART_STYLE.key ->
            PlayerBackgroundStyle.defaultForFace(face).preferenceValue
        face in SceneFaces.KEYS -> SceneFaces.of(face)?.defaultFor(baseKey)
        face == TransportRow.GLANCE -> GLANCE_DEFAULTS[baseKey]
        face == "kitkat" -> KITKAT_DEFAULTS[baseKey]
        face == "artist" -> ARTIST_DEFAULTS[baseKey]
        face == "chat" -> CHAT_DEFAULTS[baseKey]
        face == "split" -> SPLIT_DEFAULTS[baseKey]
        face == "note" -> NOTE_DEFAULTS[baseKey]
        face == "verse" -> VERSE_DEFAULTS[baseKey]
        face == "ribbon" -> RIBBON_DEFAULTS[baseKey]
        face == "frame" -> FRAME_DEFAULTS[baseKey]
        face == "matejdro" -> MATEJDRO_DEFAULTS[baseKey]
        face in SELF_COMPOSED_FACES -> SELF_COMPOSED_DEFAULTS[baseKey]
        face in ALBUM_ACCENT_FACES -> ALBUM_ACCENT_SURFACE_DEFAULTS[baseKey]
        else -> null
    }

    /** `default_config.json` seeds the old global key with `cover` on every install, so key
     * presence alone cannot distinguish a user choice. Only a non-default legacy value is a real
     * override worth preserving ahead of the new per-layout background defaults. It was never
     * chosen for a layout that is younger than the per-layout settings. */
    fun hasLegacyAlbumArtOverride(prefs: SharedPreferences, face: String): Boolean {
        val key = MiscPreferences.ALBUM_ART_STYLE.key
        if (face in SceneFaces.KEYS || !prefs.contains(key)) return false
        val value = try {
            prefs.getString(key, MiscPreferences.ALBUM_ART_STYLE.defaultValue)
        } catch (_: ClassCastException) {
            null
        }
        return PlayerBackgroundStyle.isLegacyOverrideValue(value)
    }

    fun getString(prefs: SharedPreferences, def: PreferenceDefinition<String>, face: String): String {
        val scoped = scopedKey(def.key, face)
        // An explicit per-face choice always wins. Otherwise, the album-accent surface default
        // (e.g. quick panel/volume/seek "tonal" on Expressive) wins over a pre-existing *global*
        // legacy value: that value was never chosen "for this face" - it predates per-face scoping
        // entirely (every face shared one setting back then) and would otherwise silently keep
        // overriding the new smart default forever, which is exactly why the color-consistency
        // promise didn't hold up in practice. A key with no per-face default (most of them) is
        // unaffected and still falls back to the legacy value, preserving existing installs' look.
        return when {
            prefs.contains(scoped) -> prefs.getString(scoped, def.defaultValue) ?: def.defaultValue
            // Album-art style existed before backgrounds became per-layout presets. Preserve a
            // non-default legacy choice until the user saves a value for this face; `cover` is
            // seeded for every install and therefore cannot be treated as explicit intent.
            def.key == MiscPreferences.ALBUM_ART_STYLE.key && hasLegacyAlbumArtOverride(prefs, face) ->
                prefs.getString(def.key, def.defaultValue) ?: def.defaultValue
            else -> perFaceDefault(face, def.key) ?: if (prefs.contains(def.key)) {
                prefs.getString(def.key, def.defaultValue) ?: def.defaultValue
            } else {
                def.defaultValue
            }
        }
    }

    /** Resolves a string against a validated appearance context. The built-in branch delegates to
     *  the historical implementation unchanged. A custom snapshot is isolated from both legacy
     *  globals and `key@baseFace`, falling back only to the base preset default and definition. */
    fun getString(
            prefs: SharedPreferences,
            def: PreferenceDefinition<String>,
            context: AppearanceContext
    ): String = when (context) {
        is AppearanceContext.BuiltIn -> getString(prefs, def, context.baseFace)
        is AppearanceContext.Custom -> {
            val scoped = scopedKey(def.key, ThemeAppearance.CUSTOM_SCOPE)
            prefs.getStrictStringSafe(scoped)
                    ?: perFaceDefault(context.baseFace, def.key)
                    ?: def.defaultValue
        }
    }

    /**
     * The boolean twin of [getString], and it must walk the **same** four steps: explicit per-face
     * value, then [perFaceDefault], then the legacy global, then the definition default.
     *
     * The `perFaceDefault` step was missing here for built-in faces while the Custom branch below
     * had it, and the phone's `FaceScopedPreferenceDataStore` consulted it on both. The result was
     * a face default that the settings screen honoured and the watch ignored: the switch read off
     * while the watch drew the element anyway, and it only came right once the user toggled it -
     * because *that* wrote an explicit `key@face` entry, which is the one branch that did work.
     * It went unnoticed for as long as no boolean had a per-face default.
     */
    fun getBoolean(prefs: SharedPreferences, def: PreferenceDefinition<Boolean>, face: String): Boolean {
        val scoped = scopedKey(def.key, face)
        return when {
            prefs.contains(scoped) -> prefs.getBoolean(scoped, def.defaultValue)
            else -> perFaceDefault(face, def.key)?.toBooleanStrictOrNull()
                    ?: if (prefs.contains(def.key)) {
                        prefs.getBoolean(def.key, def.defaultValue)
                    } else {
                        def.defaultValue
                    }
        }
    }

    fun getBoolean(
            prefs: SharedPreferences,
            def: PreferenceDefinition<Boolean>,
            context: AppearanceContext
    ): Boolean = when (context) {
        is AppearanceContext.BuiltIn -> getBoolean(prefs, def, context.baseFace)
        is AppearanceContext.Custom -> {
            val scoped = scopedKey(def.key, ThemeAppearance.CUSTOM_SCOPE)
            prefs.getBooleanSafe(scoped)
                    ?: perFaceDefault(context.baseFace, def.key)?.toBooleanStrictOrNull()
                    ?: def.defaultValue
        }
    }

    /**
     * Ints are persisted as strings (see wearutils `Preferences.putInt`), and this must walk the
     * same four steps as [getString]/[getBoolean]: explicit per-face value, then [perFaceDefault],
     * then the legacy global, then the definition default.
     *
     * The [perFaceDefault] step was missing here for as long as no `Int` key had a per-face
     * default - the exact way [getBoolean] lost the same step, twice, before any boolean had one
     * either. `album_art_dim_strength` is the one that eventually did (Matejdro's tribute dim,
     * see [MATEJDRO_DEFAULTS]), which meant the built-in Matejdro face never actually drew at its
     * intended dim level - only a saved custom theme built from it did, since the Custom-context
     * overload below already had this step.
     */
    fun getInt(prefs: SharedPreferences, def: PreferenceDefinition<Int>, face: String): Int {
        val scoped = scopedKey(def.key, face)
        return when {
            prefs.contains(scoped) -> prefs.getStringSafe(scoped)?.toIntOrNull() ?: def.defaultValue
            else -> perFaceDefault(face, def.key)?.toIntOrNull()
                    ?: (if (prefs.contains(def.key)) prefs.getStringSafe(def.key)?.toIntOrNull() else null)
                    ?: def.defaultValue
        }
    }

    fun getInt(
            prefs: SharedPreferences,
            def: PreferenceDefinition<Int>,
            context: AppearanceContext
    ): Int = when (context) {
        is AppearanceContext.BuiltIn -> getInt(prefs, def, context.baseFace)
        is AppearanceContext.Custom -> {
            val scoped = scopedKey(def.key, ThemeAppearance.CUSTOM_SCOPE)
            storedInt(prefs, scoped)
                    ?: perFaceDefault(context.baseFace, def.key)?.toIntOrNull()
                    ?: def.defaultValue
        }
    }

    /** Generic bridge for code materializing a snapshot from [SCOPED_DEFINITIONS]. */
    fun resolveValue(
            prefs: SharedPreferences,
            definition: PreferenceDefinition<*>,
            context: AppearanceContext
    ): Any = when (definition.defaultValue) {
        is String -> {
            @Suppress("UNCHECKED_CAST")
            getString(prefs, definition as PreferenceDefinition<String>, context)
        }
        is Boolean -> {
            @Suppress("UNCHECKED_CAST")
            getBoolean(prefs, definition as PreferenceDefinition<Boolean>, context)
        }
        is Int -> {
            @Suppress("UNCHECKED_CAST")
            getInt(prefs, definition as PreferenceDefinition<Int>, context)
        }
        else -> error("Unsupported scoped preference type for ${definition.key}")
    }

    private fun SharedPreferences.getStringSafe(key: String): String? = try {
        getString(key, null)
    } catch (_: ClassCastException) {
        // Tolerate a value stored as a raw int by some older path.
        try { getInt(key, 0).toString() } catch (_: ClassCastException) { null }
    }

    private fun SharedPreferences.getStrictStringSafe(key: String): String? = try {
        getString(key, null)
    } catch (_: ClassCastException) {
        null
    }

    private fun SharedPreferences.getBooleanSafe(key: String): Boolean? = try {
        if (contains(key)) getBoolean(key, false) else null
    } catch (_: ClassCastException) {
        null
    }

    /**
     * The number stored under [key], or null when there is none.
     *
     * Numbers are stored as text (see wearutils `Preferences.putInt`), and only an older or debug
     * path wrote plain ones. So the text is tried first: the other way round throws an exception for
     * every number there is, which the phone's preview paid each time it read its settings.
     */
    fun storedInt(prefs: SharedPreferences, key: String): Int? {
        val text = try {
            prefs.getString(key, null)
        } catch (_: ClassCastException) {
            null
        }
        if (text != null) return text.toIntOrNull()

        return try {
            if (prefs.contains(key)) prefs.getInt(key, 0) else null
        } catch (_: ClassCastException) {
            null
        }
    }
}
