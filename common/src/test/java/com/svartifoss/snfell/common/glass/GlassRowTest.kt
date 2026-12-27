package com.svartifoss.snfell.common.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassRowTest {
    private fun cut(open: Float, previous: Float = 0f, middle: Float = 0f, next: Float = 0f) =
            GlassRow.cut(100f, 90f, 176f, 60f, open, previous, middle, next)

    @Test
    fun threeButtonsLieApartWhileTheMusicPlaysAndTheMiddleOneIsWide() {
        val (previous, middle, next) = cut(1f).pieces
        assertEquals(12f, previous.left, .01f)
        assertEquals(188f, next.right, .01f)
        assertTrue(middle.left - previous.right > 4f && next.left - middle.right > 4f)
        assertTrue(middle.width > 1.8f * previous.width)
        assertEquals(100f, middle.centerX, .01f)
        // Previous and next are round at both ends, and the middle one is not.
        assertEquals(previous.half, previous.topLeft, .01f)
        assertTrue(middle.topLeft < middle.half * .7f)
    }

    @Test
    fun pausedTheyAreOnePieceThatIsALittleNarrower() {
        val shapes = cut(0f).shapes!!
        assertEquals(1, shapes.size)
        assertEquals(176f * GlassRow.CLOSED, shapes.single().width, .01f)
        assertEquals(30f, shapes.single().topLeft, .01f)
        // The icons keep their places in it.
        cut(0f).pieces.zip(cut(1f).pieces).forEach { (paused, playing) ->
            assertEquals(playing.centerX, paused.centerX, 6f)
        }
    }

    @Test
    fun aPressedButtonGrowsIntoTheRoomOfTheOneBesideIt() {
        val rest = cut(1f)
        val pressed = cut(1f, next = 1f)
        assertTrue(pressed.pieces[2].width > rest.pieces[2].width + 5f)
        assertTrue(pressed.pieces[1].width < rest.pieces[1].width - 5f)
        assertEquals(rest.pieces[2].right, pressed.pieces[2].right, .01f)
        val middle = cut(1f, middle = 1f)
        assertTrue(middle.pieces[1].width > rest.pieces[1].width)
        assertTrue(middle.pieces[0].width < rest.pieces[0].width)
    }

    /** The springs run a little past their ends, and nothing may turn inside out there. */
    @Test
    fun theButtonsNeverOverlapWhereverTheSpringsAre() {
        for (open in listOf(-.1f, 0f, .3f, 1f, 1.1f)) for (press in listOf(-.2f, 0f, 1f, 1.2f)) {
            for (cut in listOf(cut(open, previous = press), cut(open, middle = press), cut(open, next = press))) {
                cut.pieces.zipWithNext { a, b -> assertTrue("$open $press", a.right <= b.left + .01f) }
                cut.pieces.forEach { assertTrue(it.width > 20f && it.height > 20f) }
            }
        }
    }

    @Test
    fun theOutlineIsOneLoopWhileTheyHangTogetherAndThreeOnceTheyHaveParted() {
        val baker = GlassBaker()
        val contour = GlassContour()
        val tints = GlassRowTints(GlassTone.BOTH, 0xFF8855CC.toInt())
        fun loops(open: Float): Int {
            baker.bake(GlassOrder(GlassStyle.CLEAR, cut(open), tints.at(open)), GlassBehind.plain(0))
            contour.trace(baker.field, baker.width, baker.height, 0f, baker.left, baker.top)
            return contour.loops.size
        }
        for (open in listOf(.05f, .3f, .6f)) assertEquals("$open", 1, loops(open))
        assertEquals(3, loops(.99f))
    }

    @Test
    fun withBothTonesOnlyTheMiddleOneTurnsDark() {
        val tints = GlassRowTints(GlassTone.BOTH, 0xFF3366FF.toInt())
        val light = GlassTint.light(0xFF3366FF.toInt())
        assertEquals(listOf(light, light, light), tints.at(0f))
        assertEquals(listOf(light, GlassTint.dark(0xFF3366FF.toInt()), light), tints.at(1f))
        val between = tints.at(.5f)[1]
        assertTrue(between.shownColor != light.color && between.shownInk != light.ink)
        // With one tone nothing changes with the music, so nothing has to be worked out again.
        val dark = GlassRowTints(GlassTone.DARK, 0xFF3366FF.toInt())
        assertEquals(dark.at(0f), dark.at(.5f))
    }

    @Test
    fun theSpringStartsAtRestRunsPastItsEndAndSettles() {
        assertEquals(0f, GlassSpring.at(0f), 0f)
        assertEquals(1f, GlassSpring.at(GlassSpring.SETTLED), 0f)
        val way = (0..65).map { GlassSpring.at(it / 100f) }
        assertTrue(way.max() in 1.01f..1.08f)
        assertTrue(way.min() >= 0f)
        // The last step may not be seen.
        assertEquals(1f, GlassSpring.at(GlassSpring.SETTLED - .001f), .01f)
    }
}
