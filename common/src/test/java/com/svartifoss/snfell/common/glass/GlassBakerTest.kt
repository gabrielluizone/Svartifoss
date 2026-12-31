package com.svartifoss.snfell.common.glass

import com.svartifoss.snfell.common.glass.GlassBaker.Companion.contrast
import com.svartifoss.snfell.common.glass.GlassBaker.Companion.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class GlassBakerTest {
    private val baker = GlassBaker()
    private val side = 233

    private fun picture(color: (x: Int, y: Int) -> Long) = GlassBehind(
            IntArray(side * side) { color(it % side, it / side).toInt() or (0xFF shl 24) }, side, side, 1f)

    private val pictures = mapOf(
            "black" to picture { _, _ -> 0x000000 },
            "white" to picture { _, _ -> 0xFFFFFF },
            "grey" to picture { _, _ -> 0x808080 },
            "yellow" to picture { _, _ -> 0xFFE100 },
            "blue" to picture { _, _ -> 0x1030FF },
            "stripes" to picture { x, _ -> if (x / 6 % 2 == 0) 0xFFFFFF else 0x000000 },
            "half and half" to picture { x, _ -> if (x < 116) 0x000000 else 0xFFFFFF },
            "checks" to picture { x, y -> if ((x / 9 + y / 9) % 2 == 0) 0xFF3B00 else 0x00E5FF })

    private val accents = listOf(0xFF8855CC, 0xFFFFE100, 0xFF0A0A30, 0xFFFFFFFF, 0xFF808080, 0xFFFF0000,
            0xFF00FF66, 0xFF000000).map { it.toInt() }

    private fun colorAt(x: Int, y: Int) = baker.body[(y - baker.top) * baker.width + x - baker.left]

    @Test
    fun theGlassFillsItsCutAndNothingElse() {
        val shape = GlassShape(40.3f, 60.7f, 121.2f, 118.4f, 24f, 6f, 30f, 0f)
        baker.bake(GlassOrder(GlassStyle.CLEAR, GlassCut(shape), listOf(GlassTint.dark(accents[0]))),
                pictures.getValue("stripes"))
        for (y in baker.top until baker.top + baker.height) for (x in baker.left until baker.left + baker.width) {
            val distance = shape.distance(x + .5f, y + .5f)
            val at = (y - baker.top) * baker.width + x - baker.left
            assertEquals("$x $y", distance <= 1.5f, baker.body[at] != 0)
            if (distance < -3.1f) assertEquals(0, baker.light[at])
            if (distance > -2.9f && distance < 1.4f) assertTrue(baker.light[at] != 0)
        }
    }

    /** What the whole look rests on: an icon can be read on the glass over any cover there is. */
    @Test
    fun theIconCanBeReadOverEveryPicture() {
        for (style in GlassStyle.entries) for ((name, raw) in pictures) {
            val picture = raw.softenedFor(style)
            for (accent in accents) for (tone in GlassTone.entries) for (playing in listOf(0f, 1f)) {
                val cut = GlassRow.cut(116.5f, 116.5f, 176f, 60f, playing)
                val tints = GlassRowTints(tone, accent).at(playing)
                baker.bake(GlassOrder(style, cut, tints), picture)
                cut.pieces.forEachIndexed { i, piece ->
                    val ink = luminance(tints[i].shownInk)
                    val seen = ArrayList<Float>()
                    for (dy in -8..8 step 2) for (dx in -8..8 step 2) seen += contrast(ink,
                            luminance(colorAt((piece.centerX + dx).toInt(), (piece.centerY + dy).toInt())))
                    seen.sort()
                    assertTrue("$style over $name, $tone at $playing, accent ${Integer.toHexString(accent)}: ${seen[4]}",
                            seen[4] >= 3f)
                }
            }
        }
    }

    /** Previous and next on a sheet have nothing around them to be found by. */
    @Test
    fun theIconsOnASheetCanBeReadOverEveryPicture() {
        val style = GlassStyle.SOFT
        for ((name, raw) in pictures) {
            val picture = raw.softenedFor(style)
            for (accent in accents) for (tone in listOf(GlassTone.LIGHT, GlassTone.DARK)) {
                val cut = GlassSheet.expressive(side.toFloat())
                val tint = GlassTint.sheet(tone, accent)
                baker.bake(GlassOrder(style, cut, listOf(tint, tint)), picture)
                for (piece in cut.pieces) {
                    val seen = ArrayList<Float>()
                    for (dy in -10..10 step 2) for (dx in -10..10 step 2) seen += contrast(luminance(tint.ink),
                            luminance(colorAt((piece.centerX + dx).toInt(), (piece.centerY + dy).toInt())))
                    seen.sort()
                    assertTrue("$tone over $name, accent ${Integer.toHexString(accent)}: ${seen[6]}",
                            seen[6] >= 4f)
                }
            }
        }
    }

    @Test
    fun glassWithLobesFillsThemAndNothingElse() {
        val shape = GlassShape.lobed(60f, 60f, 22f, GlassLobes(4, .2f))
        baker.bake(GlassOrder(GlassStyle.CLEAR, GlassCut(shape), listOf(GlassTint.dark(accents[0]))),
                pictures.getValue("checks"))
        for (y in baker.top until baker.top + baker.height) for (x in baker.left until baker.left + baker.width) {
            val distance = shape.distance(x + .5f, y + .5f)
            if (distance < 1.4f) assertTrue("$x $y", colorAt(x, y) != 0)
            // Between two lobes a row can leave the glass and come back to it.
            if (distance > 8f) assertEquals("$x $y", 0, colorAt(x, y))
        }
    }

    /** A button that is turned shows what is behind it, and not what is beside it. */
    @Test
    fun aPlaceTurnsAroundAnyPointOfTheCut() {
        val place = GlassPlace(100f, 40f, 15f)
        assertEquals(place, place.turned(0f, 20f, 20f))
        val turned = place.turned(-40f, 20f, 20f)
        fun GlassPlace.shows(x: Float, y: Float): Pair<Float, Float> {
            val angle = Math.toRadians(degrees.toDouble())
            return this.x + (cos(angle) * x - sin(angle) * y).toFloat() to
                    this.y + (sin(angle) * x + cos(angle) * y).toFloat()
        }
        assertEquals(-25f, turned.degrees, 0f)
        val (x, y) = place.shows(20f, 20f)
        assertEquals(x, turned.shows(20f, 20f).first, .001f)
        assertEquals(y, turned.shows(20f, 20f).second, .001f)
    }

    /** It is worked out while the screen is drawn, where a mistake would close the app. */
    @Test
    fun aPieceOfAnySizeCanBeWorkedOut() {
        for (tenths in 0..400 step 3) {
            val size = tenths / 10f
            val shape = GlassShape(20.3f, 30.7f, 20.3f + size, 30.7f + size, size / 2f)
            GlassBaker().bake(GlassOrder(GlassStyle.CLEAR, GlassCut(shape), listOf(GlassTint.dark(accents[0]))),
                    pictures.getValue("checks"))
        }
    }

    @Test
    fun frostedGlassShowsLessOfWhatIsBehindIt() {
        val shape = GlassShape(40f, 80f, 190f, 140f, 30f)
        fun unrest(style: GlassStyle): Int {
            baker.bake(GlassOrder(style, GlassCut(shape), listOf(GlassTint.light(accents[0]))),
                    pictures.getValue("checks").softenedFor(style))
            return (70 until 160).sumOf { abs((colorAt(it, 110) and 0xFF) - (colorAt(it + 1, 110) and 0xFF)) }
        }
        assertTrue(unrest(GlassStyle.FROSTED) * 3 < unrest(GlassStyle.CLEAR))
    }

    @Test
    fun aPieceSeesThePartOfThePictureItLiesOver() {
        val picture = pictures.getValue("half and half")
        val shape = GlassShape(-15f, -15f, 15f, 15f, 15f)
        fun middle(place: GlassPlace): Int {
            baker.bake(GlassOrder(GlassStyle.CLEAR, GlassCut(shape), listOf(GlassTint.light(accents[4])), place), picture)
            return colorAt(0, 0) and 0xFF
        }
        assertTrue(middle(GlassPlace(60f, 60f)) < middle(GlassPlace(180f, 60f)))
        // Turned by half a circle, what lies to its right is to the left of the screen.
        baker.bake(GlassOrder(GlassStyle.CLEAR, GlassCut(shape), listOf(GlassTint.light(accents[4])),
                GlassPlace(116f, 60f, 180f)), picture)
        assertTrue((colorAt(6, 0) and 0xFF) < (colorAt(-6, 0) and 0xFF))
    }

    /** While it parts, one colour runs into the other without a step. */
    @Test
    fun theColoursRunIntoEachOtherWhileTheGlassParts() {
        val picture = pictures.getValue("grey")
        for (open in listOf(.1f, .3f, .5f, .8f)) {
            baker.bake(GlassOrder(GlassStyle.CLEAR, GlassRow.cut(116.5f, 116.5f, 176f, 60f, open),
                    GlassRowTints(GlassTone.BOTH, accents[0]).at(open)), picture)
            for (x in 45 until 188) {
                val step = abs((colorAt(x, 116) shr 8 and 0xFF) - (colorAt(x + 1, 116) shr 8 and 0xFF))
                assertTrue("$open at $x: $step", step < 30)
            }
        }
    }

    @Test
    fun theLightIsStrongestTowardsTheUpperLeftHoweverThePieceIsTurned() {
        val shape = GlassShape.circle(0f, 0f, 20f)
        fun lightAt(x: Int, y: Int) = baker.light[(y - baker.top) * baker.width + x - baker.left] ushr 24
        fun bake(degrees: Float) = baker.bake(GlassOrder(GlassStyle.CLEAR, GlassCut(shape),
                listOf(GlassTint.light(accents[0])), GlassPlace(100f, 100f, degrees)), pictures.getValue("grey"))
        bake(0f)
        assertTrue(lightAt(-13, -15) > lightAt(13, 13))
        assertTrue(lightAt(-13, -15) > 2 * lightAt(14, -14))
        bake(180f)
        assertTrue(lightAt(13, 13) > lightAt(-13, -15))
    }
}
