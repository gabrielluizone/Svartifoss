package com.svartifoss.snfell.watch.view.face

import com.svartifoss.snfell.common.PlayerShadingStyle
import com.svartifoss.snfell.common.ResolvedBackgroundLayer
import org.junit.Assert.*
import org.junit.Test

class AlbumFaceColorsTest {
    private fun colors(color: Int) = AlbumFaceColors(
            accent = color, surface = color, secondary = color, tertiary = color,
            progress = color, progressSecondary = color, progressTertiary = color,
            artist = color, title = null, clock = color, shade = color,
            layers = listOf(ResolvedBackgroundLayer.Shade(PlayerShadingStyle.EDGE_VIGNETTE, 0.6f, color)),
            pill = color, pillText = color)

    @Test fun transportTextRingAndTintedLayersFadeTogether() {
        val from = colors(0xff000000.toInt())
        val to = colors(0xffffffff.toInt())
        assertEquals(from, from.towards(to, 0f))
        assertEquals(colors(0xff808080.toInt()), from.towards(to, 0.5f))
        assertEquals(to, from.towards(to, 1f))
    }

    @Test fun fixedTextColorsStayFixedAcrossTrackChanges() {
        val fixed = 0xffcccccc.toInt()
        val from = colors(0xffaa0000.toInt()).copy(title = fixed)
        val to = colors(0xff00bb00.toInt()).copy(title = fixed)
        assertEquals(fixed, from.towards(to, 0.7f).title)
    }
}
