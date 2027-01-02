package com.svartifoss.snfell.quickstart

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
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
            "rise" to { it.rise }, "aside" to { it.aside }, "curtain" to { 1f - it.curtain },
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

    @Test
    fun theLogoIsWholeBeforeItLeavesAndThePhotoIsThereBeforeTheWords() {
        val leaves = (0..end).first { WelcomeIntroMotion.at(it.toFloat()).rise > 0f }
        assertEquals(1f, WelcomeIntroMotion.at(leaves.toFloat()).fill, 0f)
        assertEquals(1f, WelcomeIntroMotion.at(leaves.toFloat()).curtain, 0f)
        // The name, the words and the buttons are white: they need the photo behind them.
        for (ms in 0..end) {
            val frame = WelcomeIntroMotion.at(ms.toFloat())
            if (frame.headline > 0f) assertTrue("words over the background at $ms ms", frame.curtain < 0.2f)
            if (frame.name > 0.3f) assertTrue("name over the background at $ms ms", frame.curtain < 0.2f)
        }
    }

    @Test
    fun theLogoTurnsWhiteOnTheWay() {
        for (light in listOf(true, false)) {
            assertEquals(0f, WelcomeIntroMotion.white(1f, light), 0f)
            assertEquals(1f, WelcomeIntroMotion.white(0f, light), 0f)
        }
        // Over a light background it is as dark as the background for a moment: a short one.
        val between = (0..end).count {
            WelcomeIntroMotion.white(WelcomeIntroMotion.at(it.toFloat()).curtain, light = true) in 0.05f..0.95f
        }
        assertTrue("$between ms between the two colours", between in 1..80)
    }

    @Test
    fun itIsShort() {
        assertTrue(WelcomeIntroMotion.TRACE_MS + WelcomeIntroMotion.TOTAL_MS <= 2_400)
        assertTrue(WelcomeIntroMotion.SKIP_MS <= 250)
    }

    @Test
    fun theWayEndsExactlyAtTheLogosPlace() {
        val from = MarkPlace(540f, 1170f, 2.1f)
        val home = MarkPlace(371.5f, 148f, 0.577f)
        assertEquals(from, from.towards(home, rise = 0f, aside = 0f))
        val there = from.towards(home, rise = 1f, aside = 1f)
        assertEquals(home.x, there.x, 0.001f)
        assertEquals(home.y, there.y, 0.001f)
        assertEquals(home.unit, there.unit, 0.001f)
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
