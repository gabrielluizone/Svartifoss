package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.watch.view.face.resolveMetadataVisibility
import com.svartifoss.snfell.watch.view.face.shouldEnableCentralSeek
import com.svartifoss.snfell.watch.view.face.shouldShowClassicSourceIcon
import com.svartifoss.snfell.watch.view.face.shouldKeepEdgeSeekView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerConfigurationTest {
    @Test
    fun titleAndArtistCanBeHiddenIndependently() {
        val titleHidden = resolveMetadataVisibility(
                title = "Track",
                artist = "Artist",
                showTitle = false,
                showArtist = true,
                titleIsStatus = false,
                artistIsStatus = false
        )
        assertFalse(titleHidden.title)
        assertTrue(titleHidden.artist)

        val artistHidden = resolveMetadataVisibility(
                title = "Track",
                artist = "Artist",
                showTitle = true,
                showArtist = false,
                titleIsStatus = false,
                artistIsStatus = false
        )
        assertTrue(artistHidden.title)
        assertFalse(artistHidden.artist)
    }

    @Test
    fun errorAndPlaybackStatusRemainVisible() {
        val visibility = resolveMetadataVisibility(
                title = "Connection failed",
                artist = "Playback stopped",
                showTitle = false,
                showArtist = false,
                titleIsStatus = true,
                artistIsStatus = true
        )

        assertTrue(visibility.title)
        assertTrue(visibility.artist)
    }

    @Test
    fun classicSourceIconFollowsItsResolvedArtistLine() {
        assertFalse(shouldShowClassicSourceIcon(
                hasSourceIcon = true, artistVisible = false, ambient = false))
        assertTrue(shouldShowClassicSourceIcon(
                hasSourceIcon = true, artistVisible = true, ambient = false))
        assertFalse(shouldShowClassicSourceIcon(
                hasSourceIcon = true, artistVisible = true, ambient = true))
        assertFalse(shouldShowClassicSourceIcon(
                hasSourceIcon = false, artistVisible = true, ambient = false))
    }

    @Test
    fun centerAndEdgeScrubbersAreIndependent() {
        assertTrue(shouldEnableCentralSeek("central"))
        assertFalse(shouldEnableCentralSeek("none"))
        assertFalse(shouldEnableCentralSeek("edge"))
    }

    @Test
    fun hiddenEdgeArcKeepsItsIndependentSeekTarget() {
        assertTrue(shouldKeepEdgeSeekView(
                edgeProgressVisible = false, edgeSeekEnabled = true))
        assertTrue(shouldKeepEdgeSeekView(
                edgeProgressVisible = true, edgeSeekEnabled = false))
        assertTrue(shouldKeepEdgeSeekView(
                edgeProgressVisible = true, edgeSeekEnabled = true))
        assertFalse(shouldKeepEdgeSeekView(
                edgeProgressVisible = false, edgeSeekEnabled = false))
    }

    @Test
    fun miniButtonsAppearWheneverConfigured() {
        assertTrue(hasActiveMiniButtons(configured = true, idle = false, enabledForFace = true))
        assertFalse(hasActiveMiniButtons(configured = false, idle = false, enabledForFace = true))

        assertTrue(shouldShowMiniButtons(configured = true, idle = false, ambient = false,
                overlayActive = false, enabledForFace = true))
        assertFalse(shouldShowMiniButtons(configured = true, idle = false, ambient = true,
                overlayActive = false, enabledForFace = true))
        assertFalse(shouldShowMiniButtons(configured = true, idle = false, ambient = false,
                overlayActive = true, enabledForFace = true))
    }

    @Test
    fun miniButtonsAreOnTheAlwaysOnScreenOnlyWhenAskedFor() {
        fun shown(onAmbient: Boolean, ambient: Boolean = true, enabled: Boolean = true) =
                shouldShowMiniButtons(configured = true, idle = false, ambient = ambient,
                        overlayActive = false, enabledForFace = enabled, onAmbient = onAmbient)
        assertTrue(shown(onAmbient = true))
        assertFalse(shown(onAmbient = false))
        assertFalse(shown(onAmbient = true, enabled = false))
        assertTrue("the player does not ask", shown(onAmbient = false, ambient = false))
    }

    /**
     * The idle screen used to suppress the mini buttons, which left "Nothing playing" with no
     * visible control at all - even though its slots come from the stopped config, i.e. exactly
     * the actions meant to start playback.
     */
    @Test
    fun miniButtonsStayVisibleOnTheIdleScreen() {
        assertTrue(hasActiveMiniButtons(configured = true, idle = true, enabledForFace = true))
        assertTrue(shouldShowMiniButtons(configured = true, idle = true, ambient = false,
                overlayActive = false, enabledForFace = true))

        // The always-on screen has them only where the theme says so.
        assertFalse(shouldShowMiniButtons(configured = true, idle = true, ambient = true,
                overlayActive = false, enabledForFace = true))
    }

    @Test
    fun miniButtonsStayHiddenWhenDisabledForTheFaceRegardlessOfOtherState() {
        // The mini-buttons mode resolving to "off now" for the active face overrides every other
        // condition - a configured, playing, non-ambient, no-overlay state would otherwise show it.
        assertFalse(hasActiveMiniButtons(configured = true, idle = false, enabledForFace = false))
        assertFalse(shouldShowMiniButtons(configured = true, idle = false, ambient = false,
                overlayActive = false, enabledForFace = false))
    }

    @Test
    fun hiddenProgressRingIsRevealedOnlyDuringAnActiveDrag() {
        assertFalse(shouldDrawEdgeProgress(
                seekable = true, visualEnabled = false, dragging = false))
        assertTrue(shouldDrawEdgeProgress(
                seekable = true, visualEnabled = false, dragging = true))
        assertTrue(shouldDrawEdgeProgress(
                seekable = true, visualEnabled = true, dragging = false))
        // An in-flight gesture is deliberately completed even if a stale playback tick briefly
        // revokes seekability; onTouchEvent follows the same contract.
        assertTrue(shouldDrawEdgeProgress(
                seekable = false, visualEnabled = true, dragging = true))
        assertFalse(shouldDrawEdgeProgress(
                seekable = false, visualEnabled = true, dragging = false))
    }

    @Test
    fun clockProgressStylesRoundTripFromPreferences() {
        assertEquals(RingStyle.WATCH_DOTS_60, RingStyle.fromPref("watch_dots_60"))
        assertEquals(RingStyle.WATCH_TICKS_60, RingStyle.fromPref("watch_ticks_60"))
        assertEquals(RingStyle.HOUR_SEGMENTS_12, RingStyle.fromPref("hour_segments_12"))
        assertEquals(RingStyle.SOLID, RingStyle.fromPref("unknown"))
    }

    @Test
    fun volumeLayoutsRoundTripFromPreferences() {
        assertEquals(VolumeLayout.EDGE, VolumeLayout.fromPref("edge"))
        assertEquals(VolumeLayout.HALO, VolumeLayout.fromPref("halo"))
        assertEquals(VolumeLayout.METER, VolumeLayout.fromPref("meter"))
        assertEquals(VolumeLayout.DOUBLE_EDGE, VolumeLayout.fromPref("double_edge"))
        assertEquals(VolumeLayout.VERTICAL_LEFT, VolumeLayout.fromPref("vertical_left"))
        assertEquals(VolumeLayout.VERTICAL_RIGHT, VolumeLayout.fromPref("vertical_right"))
        assertEquals(VolumeLayout.METER_TOP, VolumeLayout.fromPref("meter_top"))
        assertEquals(VolumeLayout.METER_BOTTOM, VolumeLayout.fromPref("meter_bottom"))
        assertEquals(VolumeLayout.DIAL, VolumeLayout.fromPref("dial"))
        assertEquals(VolumeLayout.EDGE, VolumeLayout.fromPref("unknown"))
    }
}
