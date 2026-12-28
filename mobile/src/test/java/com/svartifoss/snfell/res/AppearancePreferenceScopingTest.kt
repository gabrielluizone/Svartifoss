package com.svartifoss.snfell.res

import com.svartifoss.snfell.common.FaceScopedPreferences
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Every control on the Watch face screen must be per-face, or changing it on one face silently
 * changes it on all of them.
 *
 * The screen *is* the appearance surface, so "declared here" is the working definition of "this is
 * appearance". A key that lands in `watch_face_settings.xml` without also being in
 * [FaceScopedPreferences.SCOPED_KEYS] is written unscoped by the data store, and the user only
 * finds out by switching faces and watching a setting follow them - which is how the mini-button
 * row offset stayed global while its four siblings were scoped.
 *
 * [DELIBERATELY_GLOBAL] is the escape hatch, and every entry in it has to earn its place: these are
 * screens that are not faces, phone-side bindings, or the face selector itself. Adding to that set
 * is the moment to think, which is the point of listing them here rather than in a comment.
 */
class AppearancePreferenceScopingTest {

    private companion object {
        val DELIBERATELY_GLOBAL = setOf(
                // The face selector - scoping it by face would be circular.
                "wear_screen_face",
                // How a person reads a time, the same on every layout that writes one.
                "wear_track_time_count",
                // Drives a phone-side binding (whether notification media actions are mirrored),
                // which has no per-face notion.
                "wear_quick_panel_source",
                // A network toggle, and the one row deliberately declared on two screens.
                "queue_remote_artwork",
                // The file and folder behind the two device-local album-art sources. What they
                // hold is a `content://` URI on this phone, not an appearance value: the *source*
                // is per-face and scoped, while which picture this install has been pointed at is
                // one answer for the whole device. Scoping them would mean re-picking the same
                // photograph for each of twenty-two faces, and would put a storage reference
                // inside every saved theme.
                "custom_album_art_image",
                "custom_album_art_folder",
                // Two volume-panel options added after the community-theme vocabulary was last
                // pinned. A scoped key joins every published profile and an older app cannot read a
                // profile that names it, which needs the gallery's minimum app version raised with
                // it - a release decision, not a side effect of adding a switch. Until that is made
                // they are the user's own setting, the same on every face and not carried by a theme.
                "wear_volume_thickness",
                // The progress ring's weight, for the same reason.
                "wear_progress_weight",
                // The queue's dimming of played tracks, likewise.
                "wear_queue_dim_played",
                // The always-on display's night dimming, burn-in shift and first tap: behaviour of
                // the panel, not a look, and kept out of the theme contract for the same reason.
                "wear_aod_night_dim",
                "wear_aod_shift",
                "wear_aod_touch"
        )

        /** Rows that are buttons, links or explanatory text rather than stored settings. */
        val NON_PREFERENCE_ROWS = setOf(
                "reset_appearance",
                "watch_streaming_shortcuts",
                "quick_panel_open_note",
                "queue_shape_note",
                "screen_buttons_hint",
                "wear_flex_axes_hint",
                // A custom view over the real typography Preference objects; stores nothing.
                "typography_editor_surface",
                // The same, for the Color, Panel, Player and Background pages' contextual
                // editors.
                "color_editor_surface",
                "panel_editor_surface",
                "player_editor_surface",
                "background_editor_surface",
                "aod_editor_surface",
                "mini_button_editor_surface",
                // The Watch tab's Home: the theme strip and the list of areas, views over
                // other rows that store nothing of their own.
                "home_themes_surface",
                "home_pages_surface",
                // Imports a font file. What it stores is the file plus a display name in
                // `user_font_name`; the row itself persists nothing.
                "user_font_import"
        )
    }

    @Test
    fun everyWatchFaceSettingIsPerFace() {
        val keys = declaredKeys()
        assertTrue("watch_face_settings.xml should declare keys", keys.size > 50)

        val leaking = keys
                .filterNot { it.startsWith("cat_") }
                .filterNot { it in NON_PREFERENCE_ROWS }
                .filterNot { it in DELIBERATELY_GLOBAL }
                .filterNot { FaceScopedPreferences.isScoped(it) }

        if (leaking.isNotEmpty()) {
            fail("Appearance settings that are NOT per-face - changing one of these on a face " +
                    "changes it on every face:\n  " + leaking.sorted().joinToString("\n  ") +
                    "\nAdd them to FaceScopedPreferences.SCOPED_KEYS, or to this test's " +
                    "DELIBERATELY_GLOBAL set with a reason.")
        }
    }

    /**
     * Keys that style one visual element must all agree on being per-face.
     *
     * This is the rule the screen-based test above cannot enforce, because an appearance key does
     * not have to live on the Watch face screen: `screen_buttons_bottom_offset` had no row on it,
     * so it was invisible to that check while its four siblings
     * (`screen_buttons_bg_style` / `_curve_style` / `_opacity` / `_shape`) were all scoped. One
     * family, split down the middle - which is exactly how a setting ends up following the user
     * from face to face while the ones next to it do not. (That key is retired now - the row's
     * position is automatic - but it still has to stay scoped and exportable, because published
     * themes carry it; see its note in MiscPreferences.)
     */
    @Test
    fun eachAppearanceFamilyIsScopedConsistently() {
        val families = listOf(
                "screen_buttons_",
                "wear_clock_",
                "wear_title_font_",
                "wear_artist_font_",
                "wear_track_time_font_",
                "wear_lyrics_font_",
                "wear_source_icon_",
                "wear_aod_",
                "wear_font_flex_"
        )
        val problems = mutableListOf<String>()
        families.forEach { prefix ->
            val members = FaceScopedPreferences.SCOPED_KEYS.filter { it.startsWith(prefix) } +
                    knownKeys().filter { it.startsWith(prefix) }
            // Hint/button rows carry a key but store nothing, so they are not part of the family.
            val distinct = members.distinct()
                    .filterNot { it in NON_PREFERENCE_ROWS || it in DELIBERATELY_GLOBAL }
            val unscoped = distinct.filterNot { FaceScopedPreferences.isScoped(it) }
            if (unscoped.isNotEmpty() && distinct.size != unscoped.size) {
                problems += "$prefix*: ${unscoped.sorted()} are global while the rest of the " +
                        "family is per-face"
            }
        }
        if (problems.isNotEmpty()) {
            fail("Appearance families split between per-face and global:\n  " +
                    problems.joinToString("\n  "))
        }
    }

    /**
     * Every preference key the app defines, read from MiscPreferences rather than from the settings
     * XML.
     *
     * MiscPreferences is the only complete source: `screen_buttons_bottom_offset` - the key this
     * family check exists for - has no row in either settings screen at all, so an XML-based sweep
     * could never see it.
     */
    private fun knownKeys(): Set<String> {
        val file = listOf(
                File("../common/src/main/java/com/svartifoss/snfell/common/MiscPreferences.kt"),
                File("common/src/main/java/com/svartifoss/snfell/common/MiscPreferences.kt")
        ).first { it.exists() }
        return Regex("""PreferenceDefinition\("([a-z_0-9]+)"""")
                .findAll(file.readText())
                .map { it.groupValues[1] }
                .toSet()
    }

    /** Keeps the escape hatch honest: a stale entry here would hide a real leak later. */
    @Test
    fun everyDeliberatelyGlobalKeyStillExistsAndIsStillUnscoped() {
        val keys = declaredKeys()
        DELIBERATELY_GLOBAL.forEach { key ->
            assertTrue(
                    "$key is listed as deliberately global but no longer appears on the screen",
                    key in keys)
            assertTrue(
                    "$key is listed as deliberately global but is now scoped - drop it from the set",
                    !FaceScopedPreferences.isScoped(key))
        }
    }

    private fun declaredKeys(): Set<String> {
        val file = listOf(
                File("src/main/res/xml/watch_face_settings.xml"),
                File("mobile/src/main/res/xml/watch_face_settings.xml")
        ).first { it.exists() }
        return Regex("""android:key="([a-z_0-9]+)"""")
                .findAll(file.readText())
                .map { it.groupValues[1] }
                .toSet()
    }
}
