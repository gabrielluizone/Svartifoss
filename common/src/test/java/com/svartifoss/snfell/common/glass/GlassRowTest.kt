package com.svartifoss.snfell.common.glass

import com.svartifoss.snfell.common.TransportRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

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
    fun theyAreOnePieceOfGlassWhileTheyHangTogetherAndThreeOnceTheyHaveParted() {
        val baker = GlassBaker()
        val cutter = GlassCutter()
        val tints = GlassRowTints(GlassTone.BOTH, 0xFF8855CC.toInt())
        fun pieces(open: Float): Int {
            baker.bake(GlassOrder(GlassStyle.CLEAR, cut(open), tints.at(open)), GlassBehind.plain(0))
            cutter.cut(baker)
            val width = 2 * baker.width
            val glass = BooleanArray(2 * baker.height * width) {
                val inner = cutter.inner[it / width / 2 * baker.width + it % width / 2]
                cutter.edge[it] ushr 24 > 127 || inner != 0
            }
            var found = 0
            val waiting = ArrayDeque<Int>()
            for (start in glass.indices) {
                if (!glass[start]) continue
                found++
                waiting += start
                while (waiting.isNotEmpty()) {
                    val at = waiting.removeLast()
                    if (!glass[at]) continue
                    glass[at] = false
                    // Nothing of the glass lies at the border of the picture.
                    for (next in listOf(at - 1, at + 1, at - width, at + width)) if (glass[next]) waiting += next
                }
            }
            return found
        }
        for (open in listOf(.05f, .3f, .6f)) assertEquals("$open", 1, pieces(open))
        assertEquals(3, pieces(.99f))
    }

    /** Every row that Glance and KitKat can have, on every size of screen there is. */
    private fun rows(): List<Triple<String, Float, TransportRow.Layout>> = buildList {
        for (face in TransportRow.faces) for (screen in listOf(192f, 206f, 225f, 233f, 240f)) {
            for (time in listOf(true, false)) for (progress in listOf(true, false)) {
                for (minis in listOf(true, false)) for (offset in listOf(null, -.065f, 0f, .05f)) {
                    val rail = offset?.let { TransportRow.Rail(it, stacked = it == -.065f) }
                    add(Triple("$face $screen time=$time progress=$progress minis=$minis rail=$offset", screen,
                            TransportRow.layout(face, minis, progress, time, rail, screen)))
                }
            }
        }
    }

    @Test
    fun aLayoutsButtonsFillTheRoomOfTheOpaqueOnesAndStayOnTheRoundScreen() {
        for ((name, screen, layout) in rows()) for (open in listOf(0f, .5f, 1f)) {
            val buttons = GlassRow.buttons(layout, screen, open)
            assertEquals(name, layout.controls * screen, buttons.middle.centerY, .01f)
            assertEquals(name, layout.centerSize * screen, buttons.middle.height, .01f)
            assertTrue(name, buttons.previous.right <= buttons.middle.left + .01f ||
                    buttons.previous.top > buttons.middle.top)
            for (piece in listOf(buttons.previous, buttons.middle, buttons.next)) {
                val corner = piece.topLeft
                val x = abs(piece.centerX - screen / 2f) + piece.width / 2f - corner
                val y = abs(piece.centerY - screen / 2f) + piece.height / 2f - corner
                assertTrue(name, hypot(x, y) + corner < screen / 2f - 1f)
            }
        }
    }

    @Test
    fun glancesRowIsOneSheetAndKitKatsPlayHasOneOfItsOwn() {
        val tints = GlassRowTints(GlassTone.BOTH, 0xFF3366FF.toInt()).at(1f)
        for ((name, screen, layout) in rows()) {
            val buttons = GlassRow.buttons(layout, screen, 1f)
            val orders = buttons.orders(GlassStyle.CLEAR, tints)
            assertTrue(name, orders.size <= GlassButtons.SHEETS)
            assertEquals(name, if (layout.tile) listOf(3) else listOf(2, 1), orders.map { it.cut.pieces.size })
            for (order in orders) {
                assertEquals(name, order.cut.pieces.size, order.tints.size)
                // The dark tint is that of play, whichever sheet play is on.
                order.cut.pieces.zip(order.tints).forEach { (piece, tint) ->
                    assertEquals(name, piece == buttons.middle, tint == tints[1])
                }
            }
        }
    }

    /** KitKat's glass was Glance's row before, and the two layouts looked like one. */
    @Test
    fun kitKatHasThreeRoundDropsThatNeverRunTogether() {
        for ((name, screen, layout) in rows().filterNot { it.third.tile }) {
            for (open in listOf(-.05f, 0f, .5f, 1f, 1.05f)) for (press in listOf(0f, 1f)) {
                val buttons = GlassRow.buttons(layout, screen, open, press, press, press)
                for (side in listOf(buttons.previous, buttons.next)) {
                    assertEquals(name, side.width, side.height, .01f)
                    assertEquals(name, side.half, side.topLeft, .01f)
                    val apart = hypot(side.centerX - buttons.middle.centerX, side.centerY - buttons.middle.centerY)
                    assertTrue("$name $open", apart > side.half + buttons.middle.half + 2f)
                }
                assertTrue(name, buttons.previous.right < buttons.next.left - 2f)
            }
            val rest = GlassRow.buttons(layout, screen, 1f)
            assertEquals(name, layout.stepSize * screen, rest.next.width, .01f)
            assertEquals(name, (.5f + layout.stepX(true)) * screen, rest.next.centerX, .01f)
            assertEquals(name, layout.stepY * screen, rest.next.centerY, .01f)
        }
    }

    @Test
    fun kitKatsPlayIsRoundWhilePausedAndSquareWhilePlaying() {
        for ((name, screen, layout) in rows().filterNot { it.third.tile }) {
            val paused = GlassRow.buttons(layout, screen, 0f).middle
            val playing = GlassRow.buttons(layout, screen, 1f).middle
            assertEquals(name, paused.half, paused.topLeft, .01f)
            assertEquals(name, playing.half * 2f * GlassRow.CORNER, playing.topLeft, .01f)
            assertEquals(name, paused.width, playing.width, .01f)
        }
    }

    @Test
    fun whatAnswersToAFingerIsLargeEnoughAndNeverOverlaps() {
        for ((name, screen, layout) in rows()) {
            val (previous, middle, next) = GlassRow.touch(layout, screen)
            if (layout.stepY != layout.controls) continue
            assertEquals(name, previous.right, middle.left, .01f)
            assertEquals(name, middle.right, next.left, .01f)
            for (area in listOf(previous, middle, next)) {
                assertTrue(name, area.width >= 48f - .01f && area.height >= 48f - .01f)
                assertTrue(name, area.left > 0f && area.right < screen)
            }
            // Each button lies in its own area, moving or not.
            for (open in listOf(0f, 1f)) GlassRow.buttons(layout, screen, open).run {
                assertTrue(name, this.previous.centerX in previous.left..previous.right)
                assertTrue(name, this.next.centerX in next.left..next.right)
                if (layout.tile) {
                    assertEquals(name, middle.width, this.middle.width, middle.width * .12f)
                } else {
                    for ((piece, area) in listOf(this.previous to previous, this.middle to middle, this.next to next)) {
                        assertTrue(name, piece.left > area.left - .01f && piece.right < area.right + .01f)
                    }
                }
            }
        }
    }

    @Test
    fun withBothTonesOnlyTheMiddleOneTurnsDark() {
        val tints = GlassRowTints(GlassTone.BOTH, 0xFF3366FF.toInt())
        val light = GlassTint.light(0xFF3366FF.toInt())
        val dark = GlassTint.dark(0xFF3366FF.toInt())
        assertEquals(listOf(light, light, light), tints.at(0f))
        assertEquals(listOf(light, dark, light), tints.at(1f))
        val between = tints.at(.7f)[1]
        assertTrue(between.shownColor != light.color && between.shownColor != dark.color)
        assertTrue(between.shownInk != light.ink && between.shownInk != dark.ink)
        // With one tone nothing changes with the music, so nothing has to be worked out again.
        val one = GlassRowTints(GlassTone.DARK, 0xFF3366FF.toInt())
        assertEquals(one.at(0f), one.at(.5f))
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
