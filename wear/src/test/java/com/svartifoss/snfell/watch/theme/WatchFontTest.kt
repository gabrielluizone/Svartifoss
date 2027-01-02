package com.svartifoss.snfell.watch.theme

import android.content.SharedPreferences
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceState
import com.svartifoss.snfell.watch.view.face.flexTimeFont
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins the MiscPreferences.WEAR_FONT key -> FontFamily mapping every layout (classic, expressive,
 *  curated) resolves title/artist text through, so a picker value never silently falls through to
 *  the wrong family. */
class WatchFontTest {
    /** On "Follow the design" the time asks for no font, so each layout keeps the one it was drawn with. */
    @Test
    fun theTimeAsksForNoFontUntilOneIsChosen() {
        val state = NowPlayingFaceState(fontKey = "inter", titleFontKey = "montserrat",
                artistFontKey = "poppins")
        for (choice in listOf(null, "", "follow")) {
            assertNull(state.copy(trackTimeFontKey = choice).trackTimeFont)
        }
        assertEquals(GoogleSansFamily, state.copy(trackTimeFontKey = "google_sans").trackTimeFont)
        assertEquals(MontserratFamily, state.copy(trackTimeFontKey = "montserrat").trackTimeFont)
    }

    /** The layouts both apps draw with one code were drawn with the time in the theme's font. */
    @Test
    fun aSceneInFlexGivesTheTimeTheAxesOfTheThemeAndItsOwnWeight() {
        val state = NowPlayingFaceState(fontKey = WatchTypography.FLEX_FONT_KEY,
                titleFontKey = "inter", trackTimeFontKey = "follow",
                trackTimeTypography = WatchTypography.IDENTITY_TEXT.copy(weight = 650),
                flexAxes = WatchTypography.IDENTITY_FLEX_AXES.copy(width = 120f),
                trackTimeFlexAxes = WatchTypography.IDENTITY_FLEX_AXES.copy(roundness = 90f))
        val inherited = flexTimeFont(state)
        assertEquals(flexFontFamily(state.trackTimeTypography, state.flexAxes), inherited)

        val own = state.copy(trackTimeFontKey = WatchTypography.FLEX_FONT_KEY)
        assertEquals(flexFontFamily(own.trackTimeTypography, own.trackTimeFlexAxes), flexTimeFont(own))
        assertNotEquals(inherited, flexTimeFont(own))
    }

    /** Verse, Artist and others write the time in the artist's or the title's font, which comes
     *  finished: a slant asked of the time alone has to be part of it. */
    @Test
    fun aTimeWrittenInAnotherTextsFontTakesItsOwnSlant() {
        val upright = NowPlayingFaceState(fontKey = WatchTypography.FLEX_FONT_KEY)
        assertEquals(upright.artistFont, upright.artistFontOfTime)
        assertEquals(upright.titleFont, upright.titleFontOfTime)

        val slanted = upright.copy(trackTimeTypography = WatchTypography.IDENTITY_TEXT.copy(italic = true))
        assertEquals(flexFontFamily(slanted.artistTypography.copy(italic = true), slanted.flexAxes),
                slanted.artistFontOfTime)
        assertEquals(flexFontFamily(slanted.titleTypography.copy(italic = true), slanted.flexAxes),
                slanted.titleFontOfTime)
        assertEquals(upright.artistFont, slanted.artistFont)
    }

    @Test
    fun sceneAndComposeReadoutsObserveTheSamePendingFont() {
        // Before delivery the preference already names the font. Only the file changes.
        fun observed(resolve: () -> Unit) = mutableSetOf<Any>().apply {
            Snapshot.observe(readObserver = { add(it) }, block = resolve)
        }
        val catalog = observed { FetchedFonts.fontFamily("lora") }
        val imported = observed { UserFont.fontFamily() }
        assertTrue(catalog.isNotEmpty())
        assertTrue(imported.isNotEmpty())
        assertEquals(catalog, observed { FetchedFonts.typeface("lora") })
        assertEquals(imported, observed { UserFont.typeface() })
    }

    @Test
    fun ambientTrackFontsInheritTheThemeAndRespectEachOverride() {
        val themed = NowPlayingFaceState(ambient = true, fontKey = "inter",
                titleFontKey = "follow", artistFontKey = "follow")
        assertEquals(InterFamily, themed.titleFont)
        assertEquals(InterFamily, themed.artistFont)

        val overridden = themed.copy(titleFontKey = "montserrat", artistFontKey = "google_sans")
        assertEquals(MontserratFamily, overridden.titleFont)
        assertEquals(GoogleSansFamily, overridden.artistFont)
    }

    @Test
    fun queueTrackFontMatchesPlayerWithoutAddingSyntheticBold() {
        val styles = watchTrackTextStyles(preferences(mapOf(
                "wear_screen_face" to "expressive",
                "wear_font_all_screens@expressive" to true,
                "wear_font@expressive" to "google_sans_flex",
                "wear_font_flex_roundness@expressive" to 100,
                "wear_title_font_weight@expressive" to 515,
                "wear_artist_font_weight@expressive" to 450)))
        val player = NowPlayingFaceState(
                fontKey = "google_sans_flex",
                flexAxes = WatchTypography.IDENTITY_FLEX_AXES.copy(roundness = 100f),
                titleTypography = WatchTypography.IDENTITY_TEXT.copy(weight = 515),
                artistTypography = WatchTypography.IDENTITY_TEXT.copy(weight = 450))
        assertEquals(player.titleFont, styles.title.fontFamily)
        assertEquals(player.titleFontWeight, styles.title.fontWeight)
        assertEquals(player.artistFont, styles.artist.fontFamily)
        assertEquals(player.artistFontWeight, styles.artist.fontWeight)
        assertNotEquals(FontWeight.Bold, styles.title.fontWeight)
    }

    @Test
    fun queueTrackFontsRespectIndependentElementOverrides() {
        val styles = watchTrackTextStyles(preferences(mapOf(
                "wear_screen_face" to "expressive",
                "wear_font_all_screens@expressive" to true,
                "wear_font@expressive" to "inter",
                "wear_title_font@expressive" to "google_sans_flex",
                "wear_title_font_flex_roundness@expressive" to 100,
                "wear_title_font_weight@expressive" to 515,
                "wear_title_font_italic@expressive" to true,
                "wear_artist_font@expressive" to "lora")))
        val player = NowPlayingFaceState(
                fontKey = "inter",
                titleFontKey = "google_sans_flex",
                titleFlexAxes = WatchTypography.IDENTITY_FLEX_AXES.copy(roundness = 100f),
                titleTypography = WatchTypography.IDENTITY_TEXT.copy(weight = 515, italic = true),
                artistFontKey = "lora")
        assertEquals(player.titleFont, styles.title.fontFamily)
        assertEquals(FontStyle.Italic, styles.title.fontStyle)
        assertEquals(player.artistFont, styles.artist.fontFamily)
    }

    @Test
    fun queueTrackFontsKeepDefaultsWhenFontEverywhereIsOff() {
        assertEquals(WatchTrackTextStyles(), watchTrackTextStyles(preferences(mapOf(
                "wear_screen_face" to "expressive",
                "wear_font_all_screens@expressive" to false,
                "wear_title_font@expressive" to "google_sans_flex",
                "wear_title_font_weight@expressive" to 515))))
    }

    @Test
    fun uiFontPreservesTheActiveThemesFlexAxes() {
        val base = mapOf<String, Any>(
                "wear_screen_face" to "expressive",
                "wear_font_all_screens@expressive" to true,
                "wear_font@expressive" to "google_sans_flex")
        val defaultAxes = watchUiFontFamily(preferences(base))
        val rounded = watchUiFontFamily(preferences(
                base + ("wear_font_flex_roundness@expressive" to 100)))
        val wider = watchUiFontFamily(preferences(
                base + ("wear_font_flex_width@expressive" to 125)))

        assertNotEquals(defaultAxes, rounded)
        assertNotEquals(defaultAxes, wider)
        // An inactive theme's axes must not leak into the queue of the current theme.
        assertEquals(defaultAxes, watchUiFontFamily(preferences(
                base + ("wear_font_flex_roundness@classic" to 100))))
    }

    @Test
    fun uiFontKeepsGoogleSansWhenUseFontEverywhereIsOff() {
        assertEquals(GoogleSansFamily, watchUiFontFamily(preferences(mapOf(
                "wear_screen_face" to "expressive",
                "wear_font_all_screens@expressive" to false,
                "wear_font@expressive" to "google_sans_flex",
                "wear_font_flex_roundness@expressive" to 100))))
    }

    @Test
    fun uiFontKeepsStaticFamiliesWhenFlexAxesAreConfigured() {
        assertEquals(InterFamily, watchUiFontFamily(preferences(mapOf(
                "wear_screen_face" to "expressive",
                "wear_font_all_screens@expressive" to true,
                "wear_font@expressive" to "inter",
                "wear_font_flex_roundness@expressive" to 100))))
    }

    private fun preferences(values: Map<String, Any>): SharedPreferences =
            Proxy.newProxyInstance(SharedPreferences::class.java.classLoader,
                    arrayOf(SharedPreferences::class.java)) { _, method, args ->
                when (method.name) {
                    "getAll" -> values
                    "contains" -> values.containsKey(args!![0])
                    "getString", "getBoolean", "getInt" -> values[args!![0]] ?: args[1]
                    else -> error("Unexpected preference call: ${method.name}")
                }
            } as SharedPreferences

    @Test
    fun everyPickerValueMapsToADistinctFamily() {
        assertEquals(GoogleSansFamily, watchFontFamily("google_sans"))
        // "typewriter" lost its bundled font (Mom's Typewriter, no redistribution license this
        // project ever held) and is now a retired alias to the same family "love_letter" uses.
        assertEquals(SpecialEliteFamily, watchFontFamily("typewriter"))
        assertEquals(SpecialEliteFamily, watchFontFamily("love_letter"))
        assertEquals(InterFamily, watchFontFamily("inter"))
        assertEquals(ArchivoBlackFamily, watchFontFamily("archivo_black"))
        // Every family this app says it carries is really wired, not falling back.
        (CatalogFontContract.ON_WATCH - "google_sans").forEach { key ->
            assertNotEquals(key, GoogleSansFamily, watchFontFamily(key))
        }

        // "roboto"/"serif"/"monospace"/"cursive" resolve to the platform's built-in families -
        // just assert they differ from the app's own bundled families and from each other's
        // closest neighbour, since the exact FontFamily instances are opaque platform singletons.
        assertNotEquals(GoogleSansFamily, watchFontFamily("roboto"))
        assertNotEquals(GoogleSansFamily, watchFontFamily("serif"))
        assertNotEquals(GoogleSansFamily, watchFontFamily("monospace"))
        assertNotEquals(GoogleSansFamily, watchFontFamily("cursive"))
        assertNotEquals(watchFontFamily("serif"), watchFontFamily("monospace"))

    }

    @Test
    fun unknownOrMissingValueFallsBackToGoogleSans() {
        assertEquals(GoogleSansFamily, watchFontFamily(null))
        assertEquals(GoogleSansFamily, watchFontFamily("nonsense"))
        // One of the picker's, before the phone sent it.
        assertEquals(GoogleSansFamily, watchFontFamily("lora"))
    }
}
