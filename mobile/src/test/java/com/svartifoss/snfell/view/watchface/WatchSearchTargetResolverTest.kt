package com.svartifoss.snfell.view.watchface

import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.WatchTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchSearchTargetResolverTest {

    @Test
    fun `ordinary visible row keeps its indexed destination`() {
        val target = resolve(WatchFacePrefsFragment.SECTION_COLORS, "wear_color_modifier")

        assertEquals(WatchFacePrefsFragment.SECTION_COLORS, target.section)
        assertEquals("wear_color_modifier", target.key)
        assertFalse(target.redirected)
    }

    @Test
    fun `disabled title and artist rows lead to their Typography switches`() {
        val titleKeys = listOf(
                "wear_title_font",
                "wear_title_text_mode",
                "wear_title_font_weight",
                "wear_title_font_flex_width",
                "wear_title_color_mode",
                "wear_title_custom_color",
                "wear_title_adaptive_contrast")
        titleKeys.forEach { key ->
            assertRedirect(
                    resolve(key = key, booleans = mapOf("wear_show_track_title" to false)),
                    WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                    "wear_show_track_title")
        }

        val artistKeys = listOf(
                "wear_artist_font",
                "wear_artist_font_scale",
                "wear_artist_font_tracking",
                "wear_artist_font_flex_grade",
                "wear_artist_color_mode",
                "wear_artist_custom_color",
                "wear_artist_adaptive_contrast")
        artistKeys.forEach { key ->
            assertRedirect(
                    resolve(key = key, booleans = mapOf("wear_show_track_artist" to false)),
                    WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                    "wear_show_track_artist")
        }
    }

    @Test
    fun `disabled source icon settings lead to the Player switch`() {
        listOf("wear_source_icon_scale", "wear_source_icon_opacity").forEach { key ->
            assertRedirect(
                    resolve(key = key, booleans = mapOf("wear_show_source_icon" to false)),
                    WatchFacePrefsFragment.SECTION_STYLE,
                    "wear_show_source_icon")
            assertFalse(resolve(
                    key = key,
                    booleans = mapOf("wear_show_source_icon" to true)).redirected)
        }
    }

    /**
     * The shading rows are reached through the Background page's layer list now, so neither of
     * the two gates they used to carry can be answered by pointing at a row: "Dim album art" and
     * the shading colour mode are both read through that list themselves. Pointing a user at a
     * control that is no longer on screen is worse than landing them on the list, which is where
     * the setting actually is - and where an explicit stack ignores `dim_album_art` outright.
     */
    @Test
    fun `shading rows are never redirected away from the background page`() {
        listOf(
                "wear_player_shading_style",
                "album_art_dim_strength",
                "wear_shading_color_mode",
                "wear_shading_custom_color").forEach { key ->
            assertFalse(
                    "$key should reach the layer list rather than a prerequisite row",
                    resolve(key = key, booleans = mapOf("dim_album_art" to false)).redirected)
        }
    }

    @Test
    fun `title adaptive contrast leads to color mode until a derived color is active`() {
        assertRedirect(resolve(
                key = "wear_title_adaptive_contrast",
                strings = mapOf("wear_title_color_mode" to "face"),
                booleans = mapOf("wear_show_track_title" to true)),
                WatchFacePrefsFragment.SECTION_COLORS,
                "wear_title_color_mode")

        assertFalse(resolve(
                key = "wear_title_adaptive_contrast",
                strings = mapOf("wear_title_color_mode" to "expressive"),
                booleans = mapOf("wear_show_track_title" to true)).redirected)
    }

    /**
     * The tap confirmation is no longer Classic's.
     *
     * It used to brighten the persistent quadrant hint, which only Classic drew, so a search for it
     * from any other face was sent to the face picker. It now draws the action's glyph inside the
     * tap ripple, which the host paints above every face - and its whole point is working when the
     * hints are switched off. Redirecting it would send a user looking for exactly that to a row
     * that has nothing to do with it.
     */
    @Test
    fun `the tap confirmation is reachable from every face`() {
        for (face in listOf("classic", "expressive", "material", "chat", "note", "artist")) {
            val key = "wear_quadrant_tap_flash"
            val target = resolve(key = key, strings = mapOf("wear_screen_face" to face))
            assertEquals(key, target.key)
            assertFalse("$face must not be redirected away from $key", target.redirected)
        }
    }

    @Test
    fun `face specific rows lead to the face picker when unavailable`() {
        val unavailable = listOf(
                "wear_metadata_album" to "classic",
                "wear_expressive_seek_mode" to "classic",
                "wear_carousel_card_shape" to "classic",
                "wear_countdown_title_position" to "classic",
                "wear_countdown_artist_position" to "classic",
                "wear_countdown_drain" to "classic",
                "wear_acoustic_strings" to "classic",
                "wear_split_panel" to "classic",
                "wear_classic_icons_visible" to "material",
                "wear_classic_icons_visible" to "note",
                "wear_classic_icons_visible" to "frame",
                "wear_internal_progress_visible" to "classic",
                // Two rows, two allow-lists: a face that offers one of them must not send a
                // search for the *other* to the same place, so both directions are pinned.
                "wear_text_block_align" to "chat",
                "wear_text_block_align" to "verse",
                "wear_text_block_position" to "carousel",
                "wear_text_block_position" to "split",
                "screen_buttons_curve_style" to "chat",
                "screen_buttons_shape" to "chat")

        unavailable.forEach { (key, face) ->
            assertRedirect(
                    resolve(key = key, strings = mapOf("wear_screen_face" to face)),
                    WatchFacePrefsFragment.SECTION_STYLE,
                    "wear_screen_face")
        }
    }

    @Test
    fun `face specific rows stay direct on compatible faces`() {
        val available = listOf(
                "wear_metadata_album" to "metadata",
                "wear_expressive_seek_mode" to "expressive",
                "wear_carousel_card_shape" to "carousel",
                "wear_countdown_title_position" to "countdown",
                "wear_countdown_artist_position" to "countdown",
                "wear_countdown_drain" to "countdown",
                "wear_acoustic_strings" to "acoustic",
                "wear_split_panel" to "split",
                "wear_quadrant_tap_flash" to "classic",
                "wear_classic_icons_visible" to "classic",
                "wear_classic_icons_visible" to "poster",
                "wear_internal_progress_visible" to "poster",
                "wear_internal_progress_visible" to "verse",
                "wear_text_block_align" to "carousel",
                "wear_text_block_align" to "split",
                "wear_text_block_position" to "chat",
                "wear_text_block_position" to "note",
                "screen_buttons_curve_style" to "classic",
                "screen_buttons_shape" to "classic")

        available.forEach { (key, face) ->
            assertFalse(resolve(key = key, strings = mapOf("wear_screen_face" to face)).redirected)
        }
    }

    @Test
    fun `global Flex axes require the global font to use Flex`() {
        listOf(
                "wear_flex_axes_hint",
                "wear_font_flex_width",
                "wear_font_flex_optical_size",
                "wear_font_flex_grade",
                "wear_font_flex_roundness").forEach { key ->
            assertRedirect(
                    resolve(
                            key = key,
                            strings = mapOf(
                                    "wear_font" to "google_sans",
                                    "wear_clock_font" to WatchTypography.FLEX_FONT_KEY,
                                    "wear_lyrics_font" to WatchTypography.FLEX_FONT_KEY,
                                    "wear_track_time_font" to WatchTypography.FLEX_FONT_KEY)),
                    WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                    "wear_font")
            assertFalse(resolve(
                    key = key,
                    strings = mapOf("wear_font" to WatchTypography.FLEX_FONT_KEY)).redirected)
        }
    }

    @Test
    fun `individual Flex axes require Flex on their own font override`() {
        val axisFamilies = listOf(
                "wear_title_font_flex_" to "wear_title_font",
                "wear_artist_font_flex_" to "wear_artist_font",
                "wear_clock_font_flex_" to "wear_clock_font",
                "wear_lyrics_font_flex_" to "wear_lyrics_font",
                "wear_track_time_font_flex_" to "wear_track_time_font")
        val axes = listOf("width", "optical_size", "grade", "roundness")

        axisFamilies.forEach { (prefix, fontKey) ->
            axes.forEach { axis ->
                val key = "$prefix$axis"
                assertRedirect(
                        resolve(
                                key = key,
                                strings = mapOf(
                                        "wear_font" to WatchTypography.FLEX_FONT_KEY,
                                        fontKey to "google_sans")),
                        WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                        fontKey)
                assertFalse(resolve(
                        key = key,
                        strings = mapOf(fontKey to WatchTypography.FLEX_FONT_KEY)).redirected)
            }
        }
    }

    @Test
    fun `blur radius leads to background style unless selected treatment uses blur`() {
        assertRedirect(
                resolve(
                        section = WatchFacePrefsFragment.SECTION_BACKGROUND,
                        key = "album_art_blur_radius",
                        strings = mapOf("album_art_style" to "cover")),
                WatchFacePrefsFragment.SECTION_BACKGROUND,
                "album_art_style")
        assertFalse(resolve(
                section = WatchFacePrefsFragment.SECTION_BACKGROUND,
                key = "album_art_blur_radius",
                strings = mapOf("album_art_style" to "frosted")).redirected)
    }

    @Test
    fun `volume thickness leads to the layout while the fixed-size basalt columns are chosen`() {
        assertRedirect(
                resolve(
                        section = WatchFacePrefsFragment.SECTION_PANELS,
                        key = "wear_volume_thickness",
                        strings = mapOf("wear_volume_layout" to "basalt")),
                WatchFacePrefsFragment.SECTION_PANELS,
                "wear_volume_layout")
        assertFalse(resolve(
                section = WatchFacePrefsFragment.SECTION_PANELS,
                key = "wear_volume_thickness",
                strings = mapOf("wear_volume_layout" to "pillar")).redirected)
    }

    @Test
    fun `the queue's outline choices lead to its style where that style cannot show them`() {
        assertRedirect(
                resolve(
                        section = WatchFacePrefsFragment.SECTION_PANELS,
                        key = "wear_queue_row_shape",
                        strings = mapOf("wear_queue_style" to "minimal")),
                WatchFacePrefsFragment.SECTION_PANELS,
                "wear_queue_style")
        assertRedirect(
                resolve(
                        section = WatchFacePrefsFragment.SECTION_PANELS,
                        key = "wear_queue_cover_shape",
                        strings = mapOf("wear_queue_style" to "cover")),
                WatchFacePrefsFragment.SECTION_PANELS,
                "wear_queue_style")
        // Cover Blur keeps its thumbnail, and every other style draws an outline.
        assertFalse(resolve(
                section = WatchFacePrefsFragment.SECTION_PANELS,
                key = "wear_queue_cover_shape",
                strings = mapOf("wear_queue_style" to "cover_blur")).redirected)
        assertFalse(resolve(
                section = WatchFacePrefsFragment.SECTION_PANELS,
                key = "wear_queue_row_shape",
                strings = mapOf("wear_queue_style" to "route")).redirected)
    }

    @Test
    fun `progress appearance leads to edge progress control when both edge features are off`() {
        val unavailable = mapOf(
                "wear_edge_progress_visible" to false,
                "wear_edge_seek_enabled" to false)

        listOf("wear_progress_style", "wear_progress_gradient").forEach { key ->
            assertRedirect(
                    resolve(key = key, booleans = unavailable),
                    WatchFacePrefsFragment.SECTION_STYLE,
                    "wear_edge_progress_visible")
        }

        assertFalse(resolve(
                key = "wear_progress_style",
                booleans = unavailable + ("wear_edge_seek_enabled" to true)).redirected)
    }

    @Test
    fun `gradient leads to progress style when ring is not solid`() {
        assertRedirect(
                resolve(
                        key = "wear_progress_gradient",
                        strings = mapOf("wear_progress_style" to "segmented")),
                // Style, not Panels: the ring's controls live on the page where it is drawn.
                WatchFacePrefsFragment.SECTION_STYLE,
                "wear_progress_style")
        assertFalse(resolve(
                key = "wear_progress_gradient",
                strings = mapOf("wear_progress_style" to "solid")).redirected)
    }

    @Test
    fun `overlay blur leads to backdrop style unless the resolved backdrop uses it`() {
        // "solid_black" never samples the blurred cover, whatever surface it resolves through.
        assertRedirect(
                resolve(
                        key = "wear_overlay_blur_radius",
                        strings = mapOf("wear_overlay_backdrop_style" to "black")),
                WatchFacePrefsFragment.SECTION_PANELS,
                "wear_overlay_backdrop_style")
        // "glass" always does.
        assertFalse(resolve(
                key = "wear_overlay_blur_radius",
                strings = mapOf("wear_overlay_backdrop_style" to "glass")).redirected)
        // "follow" resolves through Volume's own content style - a glass-family style there
        // means the backdrop it follows into does use the blur.
        assertFalse(resolve(
                key = "wear_overlay_blur_radius",
                strings = mapOf(
                        "wear_overlay_backdrop_style" to "follow",
                        "wear_volume_style" to "glass")).redirected)
        assertRedirect(
                resolve(
                        key = "wear_overlay_blur_radius",
                        strings = mapOf(
                                "wear_overlay_backdrop_style" to "follow",
                                "wear_volume_style" to "tonal")),
                WatchFacePrefsFragment.SECTION_PANELS,
                "wear_overlay_backdrop_style")
    }

    @Test
    fun `normal color leads to color treatment unless Normal is active`() {
        assertRedirect(
                resolve(
                        section = WatchFacePrefsFragment.SECTION_COLORS,
                        key = "wear_normal_color",
                        strings = mapOf("wear_color_treatment" to "expressive")),
                WatchFacePrefsFragment.SECTION_COLORS,
                "wear_color_treatment")
        assertFalse(resolve(
                section = WatchFacePrefsFragment.SECTION_COLORS,
                key = "wear_normal_color",
                strings = mapOf("wear_color_treatment" to "normal")).redirected)
    }

    @Test
    fun `AOD details lead to AOD style when renderer cannot show them`() {
        listOf("wear_aod_show_progress", "wear_aod_show_pills")
                .forEach { key ->
                    assertRedirect(
                            resolve(key = key, strings = mapOf("wear_screen_face" to "classic")),
                            WatchFacePrefsFragment.SECTION_AOD,
                            "wear_aod_style")
                }
        listOf("wear_aod_show_art", "wear_aod_art_treatment", "ambient_album_art_opacity")
                .forEach { key ->
                    assertRedirect(
                            resolve(key = key, strings = mapOf("wear_aod_style" to "chrono")),
                            WatchFacePrefsFragment.SECTION_AOD,
                            "wear_aod_style")
                }

        assertFalse(resolve(
                key = "wear_aod_show_transport",
                strings = mapOf("wear_aod_style" to "expressive")).redirected)
        assertFalse(resolve(
                key = "wear_aod_show_art",
                strings = mapOf("wear_aod_style" to "classic")).redirected)
    }

    @Test
    fun `ribbon and frame send their absent AOD controls to the AOD style`() {
        // RibbonAmbient and FrameAmbient have no ring and no pill, so those two switches are not on
        // their page and a search for one goes to the style that would bring them back.
        listOf("ribbon", "frame").forEach { face ->
            listOf(
                    "wear_aod_show_progress",
                    "wear_aod_show_pills").forEach { key ->
                assertRedirect(
                        resolve(key = key, strings = mapOf("wear_screen_face" to face)),
                        WatchFacePrefsFragment.SECTION_AOD,
                        "wear_aod_style")
            }
        }
        // The playback buttons are at the foot of every screen.
        assertFalse(resolve(key = "wear_aod_show_transport",
                strings = mapOf("wear_screen_face" to "ribbon")).redirected)
        assertFalse(resolve(key = "wear_aod_show_transport",
                strings = mapOf("wear_screen_face" to "poster")).redirected)
    }

    @Test
    fun `disabled AOD details lead to their local switches`() {
        assertRedirect(
                resolve(
                        key = "wear_aod_show_progress",
                        strings = mapOf("wear_aod_style" to "expressive"),
                        booleans = mapOf("wear_aod_show_transport" to false)),
                WatchFacePrefsFragment.SECTION_AOD,
                "wear_aod_show_transport")

        listOf("wear_aod_art_treatment", "ambient_album_art_opacity").forEach { key ->
            assertRedirect(
                    resolve(
                            key = key,
                            strings = mapOf("wear_aod_style" to "classic"),
                            booleans = mapOf("wear_aod_show_art" to false)),
                    WatchFacePrefsFragment.SECTION_AOD,
                    "wear_aod_show_art")
        }
    }

    @Test
    fun `mini buttons on the AOD lead to the row they come from`() {
        assertRedirect(
                resolve(key = "wear_aod_show_mini_buttons",
                        strings = mapOf("wear_mini_buttons_mode" to "never")),
                WatchFacePrefsFragment.SECTION_MINI_BUTTONS,
                "wear_mini_buttons_mode")
        assertFalse(resolve(key = "wear_aod_show_mini_buttons",
                strings = mapOf("wear_mini_buttons_mode" to "playing")).redirected)
    }

    @Test
    fun `the date and the battery on the AOD lead to the clock they stand by`() {
        listOf("wear_aod_show_date", "wear_aod_show_battery").forEach { key ->
            assertRedirect(resolve(key = key, booleans = mapOf("wear_aod_show_clock" to false)),
                    WatchFacePrefsFragment.SECTION_AOD, "wear_aod_show_clock")
            assertFalse(resolve(key = key, booleans = mapOf("wear_aod_show_clock" to true)).redirected)
        }
    }

    @Test
    fun `the playback buttons on the AOD lead to the mini buttons that have their place`() {
        val shown = mapOf("wear_aod_show_mini_buttons" to true)
        assertRedirect(
                resolve(key = "wear_aod_show_transport",
                        strings = mapOf("wear_aod_style" to "classic", "wear_mini_buttons_mode" to "always"),
                        booleans = shown),
                WatchFacePrefsFragment.SECTION_AOD, "wear_aod_show_mini_buttons")
        assertFalse(resolve(key = "wear_aod_show_transport",
                strings = mapOf("wear_aod_style" to "expressive", "wear_mini_buttons_mode" to "always"),
                booleans = shown).redirected)
        assertFalse(resolve(key = "wear_aod_show_transport",
                strings = mapOf("wear_aod_style" to "classic")).redirected)
    }

    @Test
    fun `legacy minimal AOD uses Classic capability routing`() {
        assertRedirect(
                resolve(
                        key = "wear_aod_show_pills",
                        strings = mapOf("wear_aod_style" to "minimal")),
                WatchFacePrefsFragment.SECTION_AOD,
                "wear_aod_style")
        assertFalse(resolve(
                key = "wear_aod_show_art",
                strings = mapOf("wear_aod_style" to "minimal")).redirected)
    }

    @Test
    fun `conditional custom colors lead to their mode selectors`() {
        val prerequisites = listOf(
                Triple("wear_aod_custom_color", "wear_aod_color_mode",
                    WatchFacePrefsFragment.SECTION_AOD),
                Triple("wear_clock_custom_color", "wear_clock_color_mode",
                    WatchFacePrefsFragment.SECTION_COLORS),
                Triple("wear_title_custom_color", "wear_title_color_mode",
                    WatchFacePrefsFragment.SECTION_COLORS),
                Triple("wear_artist_custom_color", "wear_artist_color_mode",
                    WatchFacePrefsFragment.SECTION_COLORS),
                Triple("wear_progress_custom_color", "wear_progress_color_mode",
                    WatchFacePrefsFragment.SECTION_COLORS),
                Triple("wear_volume_custom_color", "wear_volume_color_mode",
                    WatchFacePrefsFragment.SECTION_COLORS),
                Triple("wear_quick_panel_custom_color", "wear_quick_panel_color_mode",
                    WatchFacePrefsFragment.SECTION_COLORS))

        prerequisites.forEach { (key, modeKey, section) ->
            assertRedirect(resolve(key = key), section, modeKey)
            assertFalse(resolve(key = key, strings = mapOf(modeKey to "custom")).redirected)
        }
    }

    @Test
    fun `disabled title wins before its custom color mode prerequisite`() {
        assertRedirect(
                resolve(
                        key = "wear_title_custom_color",
                        strings = mapOf("wear_title_color_mode" to "follow"),
                        booleans = mapOf("wear_show_track_title" to false)),
                WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                "wear_show_track_title")
    }

    @Test
    fun `the app mark and the track time lead to the face picker where the face has neither`() {
        // FaceElements: Chat, Note, Verse and Metadata draw no app mark; Carousel, Split
        // and Ribbon draw no track time. Their rows are not offered there, so search must not land
        // on them - and the face picker is the one control that changes the answer.
        listOf("wear_show_source_icon", "wear_source_icon_scale", "wear_source_icon_opacity")
                .forEach { key ->
                    listOf("chat", "note", "verse", "metadata").forEach { face ->
                        assertRedirect(
                                resolve(key = key, strings = mapOf("wear_screen_face" to face)),
                                WatchFacePrefsFragment.SECTION_STYLE,
                                "wear_screen_face")
                    }
                    assertFalse(resolve(
                            key = key,
                            strings = mapOf("wear_screen_face" to "poster")).redirected)
                }
        listOf("wear_track_time_mode", "wear_track_time_font", "wear_track_time_font_scale")
                .forEach { key ->
                    listOf("carousel", "split", "ribbon").forEach { face ->
                        assertRedirect(
                                resolve(key = key, strings = mapOf("wear_screen_face" to face)),
                                WatchFacePrefsFragment.SECTION_STYLE,
                                "wear_screen_face")
                    }
                    assertFalse(resolve(
                            key = key,
                            strings = mapOf("wear_screen_face" to "studio")).redirected)
                }
        // How the time counts is offered on every face with a readout, drawn or not, and on none
        // without one - nor on Metadata, whose position is a labelled table row.
        listOf("classic", "studio", "chat", "countdown").forEach { face ->
            assertFalse(face, resolve(
                    key = "wear_track_time_count",
                    strings = mapOf("wear_screen_face" to face)).redirected)
        }
        listOf("carousel", "metadata").forEach { face ->
            assertRedirect(
                    resolve(key = "wear_track_time_count", strings = mapOf("wear_screen_face" to face)),
                    WatchFacePrefsFragment.SECTION_STYLE,
                    "wear_screen_face")
        }
    }

    @Test
    fun `on note the artist size and effects lead to the title's own`() {
        listOf("wear_artist_font_scale", "wear_artist_shadow_style", "wear_artist_outline_style",
                "wear_artist_text_bg_opacity").forEach { key ->
            assertRedirect(
                    resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, key,
                            strings = mapOf("wear_screen_face" to "note")),
                    WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                    key.replaceFirst("wear_artist_", "wear_title_"))
            assertFalse(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, key,
                    strings = mapOf("wear_screen_face" to "classic")).redirected)
        }
        // The span keeps its own weight.
        assertFalse(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, "wear_artist_font_weight",
                strings = mapOf("wear_screen_face" to "note")).redirected)
    }

    @Test
    fun `a mini button style picker hidden by a switched-off row redirects to that switch`() {
        listOf("screen_buttons_bg_style", "screen_buttons_opacity").forEach { key ->
            assertRedirect(
                    resolve(WatchFacePrefsFragment.SECTION_MINI_BUTTONS, key,
                            strings = mapOf("wear_screen_face" to "classic",
                                    "wear_mini_buttons_mode" to "never")),
                    WatchFacePrefsFragment.SECTION_MINI_BUTTONS, "wear_mini_buttons_mode")
            assertFalse(resolve(WatchFacePrefsFragment.SECTION_MINI_BUTTONS, key,
                    strings = mapOf("wear_mini_buttons_mode" to "paused")).redirected)
        }
    }

    @Test
    fun `the artwork filter redirects to the background style when no cover is on screen`() {
        assertRedirect(
                resolve(WatchFacePrefsFragment.SECTION_BACKGROUND, "album_art_filter",
                        strings = mapOf("wear_screen_face" to "verse", "album_art_style" to "hidden")),
                WatchFacePrefsFragment.SECTION_BACKGROUND, "album_art_style")
        // Note draws its disc whatever the background says, so the filter still has a picture.
        assertFalse(resolve(WatchFacePrefsFragment.SECTION_BACKGROUND, "album_art_filter",
                strings = mapOf("wear_screen_face" to "note", "album_art_style" to "hidden"))
                .redirected)
        assertFalse(resolve(WatchFacePrefsFragment.SECTION_BACKGROUND, "album_art_filter",
                strings = mapOf("wear_screen_face" to "verse", "album_art_style" to "cover"))
                .redirected)
    }

    @Test
    fun `a clock tone outside the album colour redirects to the clock colour`() {
        listOf("wear_clock_color_modifier", "wear_clock_adaptive_contrast").forEach { key ->
            assertRedirect(resolve(key = key, strings = mapOf("wear_clock_color_mode" to "white")),
                    WatchFacePrefsFragment.SECTION_COLORS, "wear_clock_color_mode")
            assertFalse(resolve(key = key, strings = mapOf("wear_clock_color_mode" to "album"))
                    .redirected)
        }
        assertRedirect(resolve(key = "wear_title_color_modifier",
                strings = mapOf("wear_title_color_mode" to MiscPreferences.TITLE_COLOR_FACE_DEFAULT)),
                WatchFacePrefsFragment.SECTION_COLORS, "wear_title_color_mode")
    }

    @Test
    fun `what a text that is part of a picture has no room for leads to the layout`() {
        assertRedirect(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, "wear_title_text_mode",
                strings = mapOf("wear_screen_face" to "side_a")),
                WatchFacePrefsFragment.SECTION_STYLE, "wear_screen_face")
        assertRedirect(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, "wear_title_font_tracking",
                strings = mapOf("wear_screen_face" to "departures")),
                WatchFacePrefsFragment.SECTION_STYLE, "wear_screen_face")
        assertFalse(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, "wear_title_shadow_style",
                strings = mapOf("wear_screen_face" to "side_a")).redirected)
        assertFalse(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, "wear_title_font_weight",
                strings = mapOf("wear_screen_face" to "side_a")).redirected)
        assertFalse(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, "wear_title_font_weight",
                strings = mapOf("wear_screen_face" to "transit")).redirected)
        assertFalse(resolve(WatchFacePrefsFragment.SECTION_TYPOGRAPHY, "wear_show_track_title",
                strings = mapOf("wear_screen_face" to "side_a")).redirected)
    }

    private fun resolve(
            section: String = WatchFacePrefsFragment.SECTION_COLORS,
            key: String,
            strings: Map<String, String> = emptyMap(),
            booleans: Map<String, Boolean> = emptyMap()
    ): WatchSearchTargetResolver.Target = WatchSearchTargetResolver.resolve(
            section = section,
            key = key,
            readString = { preferenceKey, default -> strings[preferenceKey] ?: default },
            readBoolean = { preferenceKey, default -> booleans[preferenceKey] ?: default })

    private fun assertRedirect(
            actual: WatchSearchTargetResolver.Target,
            expectedSection: String,
            expectedKey: String
    ) {
        assertTrue(actual.redirected)
        assertEquals(expectedSection, actual.section)
        assertEquals(expectedKey, actual.key)
    }
}
