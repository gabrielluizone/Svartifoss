package com.svartifoss.snfell.common.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which colour of a cover the Material You treatment builds its scheme from.
 *
 * The cases are the ones that went wrong on the wrist: a grey cover must seed grey (it used to
 * paint red or blue), and a large muted area must win over a small loud detail (a cream cover
 * with red rays used to paint the whole UI red).
 */
class MaterialSeedTest {

    private val red = 0xFFFF0000.toInt()
    private val green = 0xFF00FF00.toInt()
    private val blue = 0xFF0000FF.toInt()

    @Test
    fun celebiKeepsSingleColoursAndTheirCounts() {
        assertEquals(mapOf(red to 1), QuantizerCelebi.quantize(intArrayOf(red), 128))
        assertEquals(mapOf(blue to 5), QuantizerCelebi.quantize(IntArray(5) { blue }, 128))
        assertEquals(
                mapOf(red to 2, green to 3),
                QuantizerCelebi.quantize(intArrayOf(red, red, green, green, green), 128))
        assertEquals(
                setOf(red, green, blue),
                QuantizerCelebi.quantize(intArrayOf(red, green, blue), 128).keys)
    }

    @Test
    fun celebiIsDeterministicAndBounded() {
        val pixels = IntArray(4096) { i ->
            val r = (i * 7) and 0xff
            val g = (i * 13) and 0xff
            val b = (r * 3 + g * 5) and 0xff
            (0xff shl 24) or (r shl 16) or (g shl 8) or b
        }
        val first = QuantizerCelebi.quantize(pixels, 32)
        val second = QuantizerCelebi.quantize(pixels, 32)
        assertEquals(first.toList(), second.toList())
        assertTrue(first.size in 1..32)
        assertEquals(pixels.size, first.values.sum())
    }

    @Test
    fun aGreyImageSeedsGreyNotAnInventedHue() {
        // A black-and-white drawing: greys and near-greys only.
        val pixels = IntArray(112 * 112) { i ->
            val v = (i * 37 % 200) + 20
            (0xff shl 24) or (v shl 16) or (v shl 8) or v
        }
        val seed = MaterialSeed.fromPixels(pixels)
        assertNotEquals(MaterialSeed.GOOGLE_BLUE, seed)
        assertTrue("seed chroma ${Hct.fromInt(seed).chroma}", Hct.fromInt(seed).chroma < 5.0)
    }

    @Test
    fun aLargeMutedAreaBeatsASmallLoudDetail() {
        val cream = 0xFFE8D9C4.toInt()
        val loud = 0xFFE8231B.toInt()
        // 80% cream, 20% red: area dominates the score.
        val seed = MaterialSeed.fromPopulations(mapOf(cream to 800, loud to 200))
        assertEquals(String.format("#%08X", cream), String.format("#%08X", seed))
    }

    @Test
    fun aDominantColourfulAreaWins() {
        val red = 0xFFB3261E.toInt()
        val grey = 0xFF808080.toInt()
        val seed = MaterialSeed.fromPopulations(mapOf(red to 700, grey to 300))
        assertEquals(red, seed)
    }

    @Test
    fun theWallpaperFilterIsTheOnlyThingThatDropsGreys() {
        val grey = 0xFF8A8A8A.toInt()
        val faintBlue = 0xFF4A6FA5.toInt()
        val populations = mapOf(grey to 950, faintBlue to 50)
        // Media controls (no filter): the grey that covers 95% of the image.
        assertEquals(grey, MaterialSeed.seedsFromPopulations(populations).first())
        // Wallpaper (filter): greys are not allowed to seed a theme.
        assertEquals(faintBlue, MaterialSeed.seedsFromPopulations(populations, filter = true).first())
    }

    @Test
    fun nothingToScoreFallsBackToGoogleBlue() {
        assertEquals(MaterialSeed.GOOGLE_BLUE, MaterialSeed.fromPopulations(emptyMap()))
        assertEquals(MaterialSeed.GOOGLE_BLUE, MaterialSeed.fromPixels(IntArray(0)))
    }

    @Test
    fun scoringFollowsTheReferenceFormula() {
        // 70 points per unit of image, plus 0.3 per chroma unit above 48 or 0.1 per unit below.
        val vivid = Hct.from(30.0, 80.0, 50.0)
        assertEquals(0.7 * 100 * 0.2 + 0.3 * (vivid.chroma - 48), MaterialSeed.score(vivid, 0.2), 1e-9)
        val muted = Hct.from(30.0, 10.0, 50.0)
        assertEquals(0.7 * 100 * 0.2 + 0.1 * (muted.chroma - 48), MaterialSeed.score(muted, 0.2), 1e-9)
    }

    @Test
    fun extractionSizeMatchesWallpaperColors() {
        assertEquals(112 to 112, MaterialSeed.optimalSize(1080, 1080))
        assertEquals(149 to 84, MaterialSeed.optimalSize(1280, 720))
        assertEquals(64 to 64, MaterialSeed.optimalSize(64, 64))
        assertEquals(1 to 1, MaterialSeed.optimalSize(1, 1))
        assertEquals(5, MaterialSeed.clusterCount(10))
        assertEquals(128, MaterialSeed.clusterCount(112 * 112))
    }
}
