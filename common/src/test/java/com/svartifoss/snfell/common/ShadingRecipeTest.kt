package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shadings after Crossfade are nothing but their [ShadingRecipe], read by the watch's two
 * renderers and by the preview. A recipe that is out of order or out of range would be drawn
 * differently by each, or throw, so every one is checked here.
 */
class ShadingRecipeTest {

    private val written = PlayerShadingStyle.entries.takeWhile { it != PlayerShadingStyle.TOP_LEFT_CORNER }

    @Test
    fun `the styles each renderer draws itself carry no recipe`() {
        written.forEach { assertNull(it.name, it.recipe) }
        assertEquals(PlayerShadingStyle.CROSSFADE, written.last())
    }

    @Test
    fun `every later style is a well formed gradient`() {
        val later = PlayerShadingStyle.entries - written.toSet()
        assertEquals(14, later.size)
        later.forEach { style ->
            val recipe = assertNotNullAndGet(style)
            assertEquals(style.name, recipe.stops.size, recipe.alphas.size)
            assertTrue(style.name, recipe.stops.size >= 2)
            assertEquals(style.name, 0f, recipe.stops.first())
            assertEquals(style.name, 1f, recipe.stops.last())
            recipe.stops.toList().zipWithNext().forEach { (a, b) -> assertTrue(style.name, a < b) }
            assertTrue(style.name, recipe.alphas.all { it in 0f..1f })
            assertTrue(style.name, recipe.alphas.any { it > 0f })
            listOf(recipe.x0, recipe.y0, recipe.x1, recipe.y1).forEach {
                assertTrue(style.name, it in 0f..1f)
            }
            if (recipe.radial) assertTrue(style.name, recipe.x1 > 0f)
        }
    }

    @Test
    fun `every shading has its own stored value and a layer can carry each`() {
        val values = PlayerShadingStyle.entries.map { it.preferenceValue }
        assertEquals(values.size, values.toSet().size)
        assertEquals(PlayerShadingStyle.entries.size - 1, BackgroundLayerStack.shadeStyles.size)
        assertEquals(PlayerShadingStyle.LETTERBOX, PlayerShadingStyle.fromPreference("letterbox"))
    }

    @Test
    fun `every accent floor is a usable pool of colour`() {
        val values = AccentFloorStyle.entries.map { it.preferenceValue }
        assertEquals(values.size, values.toSet().size)
        AccentFloorStyle.entries.filter { it.isVisible }.forEach { floor ->
            assertTrue(floor.name, floor.maxAlpha in 0.01f..1f)
            assertTrue(floor.name, floor.innerStop in 0f..0.99f)
            assertTrue(floor.name, floor.maskStart < AccentFloorStyle.MASK_END)
        }
        assertEquals(AccentFloorStyle.entries.size - 1, BackgroundLayerStack.floorStyles.size)
    }

    private fun assertNotNullAndGet(style: PlayerShadingStyle): ShadingRecipe {
        assertNotNull(style.name, style.recipe)
        return style.recipe!!
    }
}
