package com.svartifoss.snfell.view

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SvtfsContrastTest {

    @Test
    fun `medium light accent chooses black instead of low contrast white`() {
        val accent = 0xffd98e76.toInt()

        assertEquals(SvtfsContrast.BLACK, SvtfsContrast.foregroundFor(accent))
        assertTrue(
                SvtfsContrast.contrastRatio(SvtfsContrast.BLACK, accent) >
                        SvtfsContrast.contrastRatio(SvtfsContrast.WHITE, accent))
        assertTrue(SvtfsContrast.contrastRatio(SvtfsContrast.BLACK, accent) >= 4.5)
    }

    @Test
    fun `night sage filled button chooses a readable dark foreground`() {
        val nightSage = 0xff87a89f.toInt()
        val foreground = SvtfsContrast.foregroundFor(nightSage)

        assertEquals(SvtfsContrast.BLACK, foreground)
        assertTrue(SvtfsContrast.contrastRatio(foreground, nightSage) >= 4.5)
        assertTrue(SvtfsContrast.contrastRatio(SvtfsContrast.WHITE, nightSage) < 4.5)
    }

    @Test
    fun `accent text is adjusted to four point five on light surface`() {
        val surface = 0xfff2f2f2.toInt()
        val washedAccent = 0xffe4b7a8.toInt()

        val resolved = SvtfsContrast.contrastSafe(washedAccent, surface, 4.5)

        assertTrue(SvtfsContrast.contrastRatio(resolved, surface) >= 4.5)
        assertEquals(SvtfsContrast.BLACK, SvtfsContrast.foregroundFor(surface))
    }

    @Test
    fun `accent text is adjusted to four point five on dark surface`() {
        val surface = 0xff141414.toInt()
        val dimAccent = 0xff344744.toInt()

        val resolved = SvtfsContrast.contrastSafe(dimAccent, surface, 4.5)

        assertTrue(SvtfsContrast.contrastRatio(resolved, surface) >= 4.5)
        assertEquals(SvtfsContrast.WHITE, SvtfsContrast.foregroundFor(surface))
    }

    @Test
    fun `already legible accent is preserved exactly`() {
        val surface = 0xffffffff.toInt()
        val accent = 0xff55776f.toInt()

        assertEquals(accent, SvtfsContrast.contrastSafe(accent, surface, 4.5))
    }
}
