package com.svartifoss.snfell.quickstart

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * The first open goes from the opening's logo to the welcome screen in one movement. What makes it
 * one is that it starts exactly as the opening ends and stops exactly as the screen rests, with no
 * step back on the way.
 */
class WelcomeIntroMotionTest {

    private val end = WelcomeIntroMotion.TOTAL_MS

    private val parts: List<Pair<String, (WelcomeIntroFrame) -> Float>> = listOf(
            "loop" to { 1f - it.loop }, "outline" to { it.outline }, "fill" to { it.fill },
            "rise" to { it.rise }, "curtain" to { 1f - it.curtain },
            "settle" to { it.settle }, "name" to { it.name }, "headline" to { it.headline },
            "lede" to { it.lede }, "actions" to { it.actions })

    @Test
    fun itStartsWithTheStrokesAloneAndEndsWithTheScreenAtRest() {
        val first = WelcomeIntroMotion.at(0f)
        val last = WelcomeIntroMotion.at(end.toFloat())
        for ((name, done) in parts) {
            assertEquals(name, 0f, done(first), 0f)
            assertEquals(name, 1f, done(last), 0f)
        }
    }

    @Test
    fun nothingGoesBackOrJumps() {
        for ((name, done) in parts) {
            var before = 0f
            for (ms in 0..end) {
                val now = done(WelcomeIntroMotion.at(ms.toFloat()))
                assertTrue("$name goes back at $ms ms", now >= before - 0.001f)
                // A frame is 16 ms: no part may cover more than a quarter of its way in one.
                assertTrue("$name jumps at $ms ms", now - before < 0.25f / 16f + 0.002f)
                before = now
            }
        }
    }

    /** Where the logo is on a phone of 1080 by 2400, as WelcomeIntro finds the two places. */
    private val from = MarkPlace(540f, 1200f, 2.1f)
    private val home = MarkPlace(349f, 186f, 0.577f)

    private fun logo(ms: Long) = from.towards(home, WelcomeIntroMotion.at(ms.toFloat()).rise)

    @Test
    fun theWayUpIsOneGesture() {
        val speed = (0 until end).map { ms ->
            val (a, b) = logo(ms) to logo(ms + 1)
            hypot(b.x - a.x, b.y - a.y)
        }
        val fastest = speed.indices.maxByOrNull { speed[it] }!!
        // It gets faster once and slower once: no second push, and no stop in between.
        for (ms in 1 until speed.size) {
            val change = speed[ms] - speed[ms - 1]
            assertTrue("a second push at $ms ms", if (ms <= fastest) change > -0.02f else change < 0.02f)
        }
        // At its fastest a frame moves it a thirtieth of the way, so the eye can keep up.
        assertTrue("${speed[fastest] * 1000 / 60} px in a frame", speed[fastest] * 1000 / 60 < 0.035f * 1032)
        // The landing takes longer than the leaving.
        val moves = speed.indices.filter { speed[it] > speed[fastest] / 50 }
        assertTrue(moves.last() - fastest > 1.5 * (fastest - moves.first()))
    }

    @Test
    fun theLogoLeavesAsItFills() {
        val leaves = (0..end).first { WelcomeIntroMotion.at(it.toFloat()).rise > 0f }
        assertTrue("it waits", leaves < WelcomeIntroMotion.FILL_MS)
        // And it is whole before anyone can see it go.
        val filled = (0..end).first { WelcomeIntroMotion.at(it.toFloat()).fill == 1f }
        assertTrue(WelcomeIntroMotion.at(filled.toFloat()).rise < 0.02f)
        assertTrue(WelcomeIntroMotion.at(filled.toFloat()).curtain > 0.97f)
    }

    @Test
    fun theWayBendsToOneSideOnly() {
        for (step in 1..99) {
            val at = from.towards(home, step / 100f)
            val straight = from.x + (home.x - from.x) * step / 100f
            assertTrue("$step", at.x < straight && at.x > home.x - 0.001f)
        }
    }

    @Test
    fun theNameIsNotSeenUnderTheLogo() {
        for (ms in 0..end) {
            if (WelcomeIntroMotion.at(ms.toFloat()).name < 0.3f) continue
            val logo = logo(ms)
            // The name starts 30 px from the logo at rest.
            val reach = 153f - MarkPlace.MIDDLE_X
            assertTrue("$ms ms", logo.x + reach * logo.unit < home.x + reach * home.unit + 30f)
        }
    }

    @Test
    fun theWordsNeedThePhotoBehindThem() {
        for (ms in 0..end) {
            val frame = WelcomeIntroMotion.at(ms.toFloat())
            if (frame.headline > 0f) assertTrue("words over the background at $ms ms", frame.curtain < 0.2f)
            if (frame.name > 0f) assertTrue("name over the background at $ms ms", frame.curtain < 0.2f)
        }
    }

    @Test
    fun theLogoTurnsWhiteOnTheWay() {
        for (light in listOf(true, false)) for (down in listOf(0f, 0.5f, 1f)) {
            assertEquals(0f, WelcomeIntroMotion.white(1f, light, down), 0f)
            assertEquals(1f, WelcomeIntroMotion.white(0f, light, down), 0f)
        }
        // Over a light background the white comes from above, and the logo is never all in between,
        // where it would be as light as the photo behind it.
        for (step in 0..100) {
            val curtain = step / 100f
            val top = WelcomeIntroMotion.white(curtain, light = true, down = 0f)
            val foot = WelcomeIntroMotion.white(curtain, light = true, down = 1f)
            assertTrue(top >= foot)
            assertTrue("$curtain", top > 0.7f || foot < 0.3f)
        }
    }

    @Test
    fun itIsShort() {
        assertTrue(WelcomeIntroMotion.TRACE_MS + WelcomeIntroMotion.TOTAL_MS <= 2_500)
        // The buttons are there well before the end: what is left is only the last of the settling.
        assertTrue(WelcomeIntroMotion.at(1_350f).actions > 0.9f)
        assertTrue(WelcomeIntroMotion.SKIP_MS <= 250)
    }

    @Test
    fun theWayEndsExactlyAtTheLogosPlace() {
        assertEquals(from, from.towards(home, rise = 0f))
        val there = from.towards(home, rise = 1f)
        assertEquals(home.x, there.x, 0.001f)
        assertEquals(home.y, there.y, 0.001f)
        assertEquals(home.unit, there.unit, 0.001f)
    }

    @Test
    fun aGlideIsTheAreaUnderItsSpeed() {
        for ((leave, land) in listOf(2 to 4, 1 to 1, 1 to 3, 1 to 4)) {
            val steps = 20_000
            val speed = { t: Double -> t.pow(leave) * (1 - t).pow(land) }
            val whole = (0 until steps).sumOf { speed((it + 0.5) / steps) }
            var sum = 0.0
            for (step in 0 until steps) {
                if (step % 1_000 == 0) assertEquals("$leave, $land at $step", (sum / whole).toFloat(),
                        WelcomeIntroMotion.glide(step / steps.toFloat(), leave, land), 0.001f)
                sum += speed((step + 0.5) / steps)
            }
            assertEquals(1f, WelcomeIntroMotion.glide(1f, leave, land), 0f)
        }
    }

    @Test
    fun theEasingIsTheOneAndroidDraws() {
        // Values of cubic-bezier(0.4, 0, 0.2, 1), Android's fast out, slow in.
        assertEquals(0.5f, WelcomeIntroMotion.ease(0.5f, 0.25f, 0.25f, 0.75f, 0.75f), 0.002f)
        assertEquals(0.776f, WelcomeIntroMotion.ease(0.5f, 0.4f, 0f, 0.2f, 1f), 0.005f)
        assertEquals(0f, WelcomeIntroMotion.ease(0f, 0.4f, 0f, 0.2f, 1f), 0f)
        assertEquals(1f, WelcomeIntroMotion.ease(1f, 0.4f, 0f, 0.2f, 1f), 0f)
    }

    // ---- the numbers MarkPlace repeats from the two drawings ----

    private fun drawing(path: String): Element {
        val file = listOf(File(path), File("../$path")).first { it.exists() }
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
    }

    private fun Element.first(tag: String) = getElementsByTagName(tag).item(0) as Element

    private fun Element.number(name: String) = getAttribute("android:$name").toFloat()

    @Test
    fun theDrawingsAreTheOnesInTheResources() {
        val res = "mobile/src/main/res/drawable"
        for ((name, expected) in listOf("traco_mark" to MarkDrawing.OPENING, "welcome_mark" to MarkDrawing.WELCOME)) {
            val drawing = drawing("$res/$name.xml")
            assertEquals(name, expected.viewport, drawing.number("viewportWidth"), 0f)
            assertEquals(name, expected.viewport, drawing.number("viewportHeight"), 0f)
            val group = drawing.first("group")
            assertEquals(name, expected.left, group.number("translateX"), 0f)
            assertEquals(name, expected.top, group.number("translateY"), 0f)
        }
    }

    @Test
    fun theFirstCornerOfTheLogoIsDrawnWhereEachDrawingDrawsIt() {
        for (drawing in MarkDrawing.values()) {
            val side = 200f
            val place = MarkPlace.of(drawing, x = 300f, y = 500f, side = side)
            // (0, 0) of the outlines, drawn the way WelcomeIntroView draws them.
            assertEquals(300f - side / 2 + drawing.left * side / drawing.viewport,
                    place.x - MarkPlace.MIDDLE_X * place.unit, 0.001f)
            assertEquals(500f - side / 2 + drawing.top * side / drawing.viewport,
                    place.y - MarkPlace.MIDDLE_Y * place.unit, 0.001f)
        }
    }

    @Test
    fun theOutlineAndTheFillAreTheOpenings() {
        val res = "mobile/src/main/res"
        val outlines = drawing("$res/values/traco.xml").getElementsByTagName("string")
        for (at in 0 until outlines.length) {
            val numbers = Regex("-?\\d+(\\.\\d+)?").findAll(outlines.item(at).textContent).map { it.value.toFloat() }.toList()
            for ((x, y) in numbers.chunked(2).map { it[0] to it[1] }) {
                assertTrue("$x, $y would be cut", abs(x - MarkPlace.MIDDLE_X) + MarkPlace.LINE / 2 <= MarkPlace.REACH &&
                        abs(y - MarkPlace.MIDDLE_Y) + MarkPlace.LINE / 2 <= MarkPlace.REACH)
            }
        }
        assertEquals(MarkPlace.LINE, drawing("$res/drawable/traco_mark.xml").first("path").number("strokeWidth"), 0f)
        assertEquals(WelcomeIntroMotion.FILL_MS.toFloat(), drawing("$res/animator/traco_fill.xml").number("duration"), 0f)
    }
}
