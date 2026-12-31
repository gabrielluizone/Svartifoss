package com.svartifoss.snfell.view

import com.svartifoss.snfell.common.color.Hct
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverAccentTest {
    private val pages = listOf(0xFFFFFFFF.toInt(), 0xFF121212.toInt(), 0xFF000000.toInt())
    private val covers = listOf(
            0xFFD32F2F, 0xFFF57C00, 0xFFFBC02D, 0xFF388E3C, 0xFF0097A7, 0xFF1976D2, 0xFF7B1FA2,
            0xFFE91E63, 0xFF8D6E63, 0xFF607D8B, 0xFFFFCCBC, 0xFF1A237E, 0xFF5B6B4F).map { it.toInt() }

    private fun forEachCase(check: (cover: Int, page: Int, where: String) -> Unit) {
        for (page in pages) for (cover in covers) {
            check(cover, page, "%06X on %06X".format(cover and 0xFFFFFF, page and 0xFFFFFF))
        }
    }

    @Test
    fun `the switch always changes the colour`() = forEachCase { cover, page, where ->
        assertNotEquals(where, CoverAccent.of(cover, false, page), CoverAccent.of(cover, true, page))
    }

    @Test
    fun `a desaturated accent is calmer than its cover and has the same hue`() =
            forEachCase { cover, page, where ->
                val own = Hct.fromInt(cover)
                val calm = Hct.fromInt(CoverAccent.of(cover, true, page))
                assertTrue("$where: ${calm.chroma} from ${own.chroma}",
                        calm.chroma < own.chroma * 0.75 && calm.chroma < 37.0)
                val turn = abs(own.hue - calm.hue).let { minOf(it, 360 - it) }
                assertTrue("$where: hue turned by $turn", turn < 5.0)
            }

    @Test
    fun `both can be read on the page`() = forEachCase { cover, page, where ->
        val calm = SvtfsContrast.contrastRatio(CoverAccent.of(cover, true, page), page)
        val own = SvtfsContrast.contrastRatio(CoverAccent.of(cover, false, page), page)
        assertTrue("$where desaturated: $calm", calm >= 4.5)
        assertTrue("$where as it is: $own", own >= 3.0)
    }

    @Test
    fun `the cover's own colour is left alone where it can be seen`() {
        val red = 0xFFD32F2F.toInt()
        assertEquals(red, CoverAccent.of(red, false, pages[0]))
        assertEquals(red, CoverAccent.of(red, false, pages[1]))
    }

    @Test
    fun `a grey cover stays grey`() = pages.forEach { page ->
        val calm = Hct.fromInt(CoverAccent.of(0xFF9E9E9E.toInt(), true, page))
        assertTrue("chroma ${calm.chroma}", calm.chroma < 3.0)
    }
}
