package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.AodStandaloneStyles
import com.svartifoss.snfell.common.AppearanceNumericRanges
import com.svartifoss.snfell.common.ArchivedFaces
import com.svartifoss.snfell.common.BackgroundLayerStack
import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.TextBlockPlacementSupport
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What every layout of [SceneFaces] has to be, whatever it draws. */
class SceneFacesTest {

    @Test
    fun `each one is a layout of its own that both apps know`() {
        assertEquals(SceneFaces.ALL.size, SceneFaces.KEYS.size)
        assertEquals("two layouts have one name",
                SceneFaces.ALL.size, SceneFaces.ALL.map { it.label }.toSet().size)
        SceneFaces.KEYS.forEach { key ->
            assertTrue(key, key in ThemeAppearance.ALLOWED_BASE_FACES)
            assertFalse(key, key in ArchivedFaces.KEYS)
            assertEquals(key, SceneFaces.of(key)?.key)
        }
        assertNull(SceneFaces.of("classic"))
        assertNull(SceneFaces.of(null))
    }

    @Test
    fun `they come first in the lists of layouts`() {
        assertEquals(SceneFaces.KEYS.toList(),
                ThemeAppearance.ALLOWED_BASE_FACES.take(SceneFaces.KEYS.size))
    }

    @Test
    fun `the registries say what each one draws`() {
        SceneFaces.ALL.forEach { face ->
            val key = face.key
            assertEquals(key, face.drawsTime, FaceElements.drawsTrackTime(key))
            assertFalse(key, FaceElements.drawsSourceIcon(key))
            assertFalse(key, FaceElements.drawsUpNextPill(key))
            assertEquals(key, face.drawsCover, key in FaceElements.COVER_UNDER_HIDDEN_BACKGROUND_FACES)
            assertFalse("$key hides the background for good", key in BackgroundLayerStack.SELF_BACKDROP_FACES)
            assertEquals(key, face.background, PlayerBackgroundStyle.defaultForFace(key))
            assertEquals(key, face.hasButtons, key in TransportRow.allFaces)
            assertEquals(key, face.hasButtons, face.scene.buttons != null)
            assertFalse(key, TextBlockPlacementSupport.allowsAlign(key))
            assertFalse(key, TextBlockPlacementSupport.allowsPosition(key))
            assertTrue(key, AodStandaloneStyles.hasOwnClock(key))
        }
    }

    /**
     * A value from before the settings were kept per layout would otherwise reach a layout that did
     * not exist when it was chosen.
     */
    @Test
    fun `each one has an answer for every setting of the look`() {
        val placed = setOf(MiscPreferences.WEAR_TEXT_BLOCK_ALIGN.key, MiscPreferences.WEAR_TEXT_BLOCK_POSITION.key)
        SceneFaces.KEYS.forEach { face ->
            FaceScopedPreferences.SCOPED_DEFINITIONS.filterNot { it.key in placed }.forEach { setting ->
                val value = FaceScopedPreferences.perFaceDefault(face, setting.key)
                assertNotNull("${setting.key} on $face", value)
                when (setting.defaultValue) {
                    is Boolean -> assertNotNull("${setting.key} on $face is $value", value!!.toBooleanStrictOrNull())
                    is Int -> assertNotNull("${setting.key} on $face is $value", value!!.toIntOrNull())
                }
                AppearanceNumericRanges.RANGES[setting.key]?.let {
                    assertTrue("${setting.key} on $face is $value, outside $it", value!!.toInt() in it)
                }
            }
            placed.forEach { assertNull("$it on $face", FaceScopedPreferences.perFaceDefault(face, it)) }
        }
    }

    /** A name that is not one would be ignored without a word. */
    @Test
    fun `it only sets what is kept per layout`() {
        val known = FaceScopedPreferences.SCOPED_DEFINITIONS.map { it.key }.toSet()
        SceneFaces.ALL.forEach { face ->
            assertEquals(face.key, emptySet<String>(), face.settings - known)
        }
    }

    /** The watch must not have to ask the phone for the letters of a layout. */
    @Test
    fun `its fonts are in the watch app`() {
        SceneFaces.ALL.forEach { face ->
            setOf(face.font, face.clockFont, face.timeFont).forEach {
                assertTrue("${face.key} uses $it", it in CatalogFontContract.ON_WATCH)
            }
        }
    }

    // ------------------------------------------------------------- its lines

    private fun moments(): List<SceneMoment> = listOf(true, false).flatMap { playing ->
        listOf(false, true).flatMap { message ->
            listOf(0f, .37f, 1f, null).map { heard ->
                SceneMoment().apply {
                    title = if (message) "Nothing playing" else "A long name for a song that never ends"
                    artist = if (message) "" else "Somebody & The Others"
                    isMessage = message
                    this.playing = playing
                    progress = heard
                    durationMs = if (heard == null) 0L else 236_000L
                    positionMs = if (heard == null) 83_000L else (heard * 236_000L).toLong()
                    clock = "10:09"
                    colors = SceneColors(0xC2185B, 0x2C4FD6, 0xE0A030)
                }
            }
        }
    }

    /** The screens of the watches there are, in dp. The first is the one Google reviews on. */
    private val screens = listOf(192f, 213f, 225f, 240f)

    @Test
    fun `countdown centres both rows between the arcs and above the clock at every size`() {
        val clock = CountdownScene.lines(SceneMoment()).single()
        for (screen in screens) for (width in listOf(.8f, 1.6f)) for (scale in listOf(.5f, 1f, 1.5f)) {
            val rows = CountdownScene.Rows(SceneFont("alegreya"), SceneType(scale = scale, trackingEm = .1f),
                    width, .72f, .08f, CountdownScene.Layout(SceneTypes(), true, true))
            val unit = screen / SceneMath.SIZE
            val size = rows.letters.size
            val top = rows.upper - .72f * size
            val bottom = rows.lower + .08f * size
            assertEquals(screen / 2f, unit * (top + bottom) / 2f, .001f)
            assertTrue(bottom < clock.top)
            assertTrue(rows.upper + .08f * size < rows.lower - .72f * size)
            assertTrue(width * size + rows.letters.tracking <= 112.01f)
            assertTrue(SceneMath.halfWidth(top, 3f) >= 56f)
        }
    }

    @Test
    fun `every Countdown title and artist pairing leaves room for the digits and clock`() {
        val edges = listOf("top", "right", "bottom", "left")
        val clock = CountdownScene.lines(SceneMoment()).single()
        for (title in edges) for (artist in edges) {
            val types = SceneTypes(countdownTitlePosition = title, countdownArtistPosition = artist)
            val layout = CountdownScene.Layout(types, true, true)
            val rows = CountdownScene.Rows(SceneFont("alegreya"), SceneType(), .8f, .7f, .1f, layout)
            assertEquals(title, layout.title)
            assertEquals(artist, layout.artist)
            assertEquals(SceneMath.CENTER, (rows.top + rows.bottom) / 2f, .001f)
            for ((edge, y) in listOf(title to layout.titleY, artist to layout.artistY)) {
                when (edge) {
                    "top" -> assertTrue(y + 9f < rows.top)
                    "bottom" -> assertTrue(y - 9f > rows.bottom && y + 9f < clock.top)
                    else -> if (layout.together) assertTrue(layout.rowWidth < 90f)
                }
            }
            if (title == artist && title in listOf("top", "bottom")) {
                assertTrue(layout.artistY - layout.titleY >= 18f)
                assertTrue(CountdownScene.Layout(types, true, false).rowHeight > layout.rowHeight)
            }
        }
    }

    @Test
    fun `every line has its room inside the glass on every watch`() {
        forEachLine { face, line, scale ->
            val size = line.sizeAt(scale, setting = 1f) / scale
            // A line set from one side runs from there. The others lie around their middle.
            val left = when (line.side) {
                SceneLine.Side.START -> line.x
                SceneLine.Side.CENTER -> line.x - line.width / 2f
                SceneLine.Side.END -> line.x - line.width
            }
            val top = line.y - size * .7f - (line.lines - 1) * size * 1.15f
            for (y in listOf(top, line.y)) {
                val half = SceneMath.halfWidth(y, margin = 3f)
                val where = "${face.key}: ${line.part} at $y on a screen of ${scale * SceneMath.SIZE} dp"
                assertTrue("$where starts at $left", left >= SceneMath.CENTER - half - .01f)
                assertTrue("$where ends at ${left + line.width}",
                        left + line.width <= SceneMath.CENTER + half + .01f)
            }
        }
    }

    @Test
    fun `no line reaches into another one, however large its text is set`() {
        SceneFaces.ALL.forEach { face ->
            screens.forEach { screen ->
                val scale = screen / SceneMath.SIZE
                listOf(1f, 3f).forEach { setting ->
                    moments().forEach { now ->
                        val placed = face.scene.lines(now).map { line ->
                            val size = line.sizeAt(scale, setting) * setting / scale
                            Triple(line, line.y - size * .7f - (line.lines - 1) * size * 1.15f, line.y)
                        }
                        placed.forEachIndexed { index, (line, top, bottom) ->
                            placed.drop(index + 1).forEach { (other, otherTop, otherBottom) ->
                                assertTrue("${face.key} on $screen dp at $setting: ${line.part} " +
                                        "($top to $bottom) and ${other.part} ($otherTop to $otherBottom)",
                                        beside(line, other) || bottom <= otherTop + .5f || otherBottom <= top + .5f)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * What is written on a photo, a note or a ticket that lies askew turns with it, and the corners of
     * its room have to stay on the glass. Only these three have such text: a new one is added here.
     */
    @Test
    fun `text on a thing that lies askew turns with it and stays on the glass`() {
        val askew = mutableSetOf<String>()
        val pose = ScenePose()
        SceneFaces.ALL.forEach { face ->
            moments().forEach { now ->
                val lines = face.scene.lines(now).map { Triple(it.part, it, it.y - it.size * .7f) } +
                        listOfNotNull(face.scene.block(now)).map {
                            val line = SceneLine(SceneLine.Part.TITLE, y = it.bottom, size = it.title, color = 0,
                                    width = it.width * SceneBlock.ARTIST_WIDTH, top = it.top, x = it.x)
                            Triple(line.part, line, it.top)
                        }
                for ((part, line, top) in lines) {
                    if (!face.scene.lies(part, now, pose)) continue
                    askew += face.key
                    assertTrue("${face.key}: $part is turned by ${pose.turn}",
                            kotlin.math.abs(pose.turn) in 1f..SceneDeal.MOST + 1f)
                    // The room of a block has empty corners, as everywhere else.
                    if (face.scene.block(now) != null) continue
                    val angle = Math.toRadians(pose.turn.toDouble())
                    for (x in listOf(line.x - line.width / 2f, line.x + line.width / 2f)) for (y in listOf(top, line.y)) {
                        val right = (x - pose.x) * cos(angle) - (y - pose.y) * sin(angle) + pose.x
                        val down = (x - pose.x) * sin(angle) + (y - pose.y) * cos(angle) + pose.y
                        val far = kotlin.math.hypot(right - SceneMath.CENTER, down - SceneMath.CENTER)
                        assertTrue("${face.key}: $part reaches $far", far <= SceneMath.RADIUS - 3f)
                    }
                }
            }
        }
        assertEquals(setOf("instant", "lamplight", "ticket"), askew)
    }

    @Test
    fun `a layout that deals its songs writes their names on the cards`() {
        SceneFaces.ALL.forEach { face ->
            assertEquals(face.key, face.key == "instant", face.scene.deals)
            val now = moments().first { !it.isMessage }
            face.scene.onCard.forEach { part ->
                assertTrue("${face.key}: $part", face.scene.lines(now).any { it.part == part })
                assertTrue("${face.key}: $part", face.scene.lies(part, now, ScenePose()))
            }
        }
    }

    /** The block may use all of its room, so the room itself has to be on the glass and free. */
    @Test
    fun `a block of title and artist has a place of its own`() {
        SceneFaces.ALL.forEach { face ->
            moments().forEach { now ->
                val block = face.scene.block(now) ?: return@forEach
                // The corners stay empty: the first and the last line are the artist's and one of
                // three, and both are narrower.
                val width = block.width * SceneBlock.ARTIST_WIDTH
                val left = when (block.side) {
                    SceneLine.Side.START -> block.x
                    SceneLine.Side.CENTER -> block.x - width / 2f
                    SceneLine.Side.END -> block.x - width
                }
                for (y in listOf(block.top + block.title * .4f, block.bottom - block.artist * .3f)) {
                    val half = SceneMath.halfWidth(y, margin = 3f)
                    assertTrue("${face.key} at $y starts at $left", left >= SceneMath.CENTER - half)
                    assertTrue("${face.key} at $y ends at ${left + width}", left + width <= SceneMath.CENTER + half)
                }
                face.scene.lines(now).forEach { line ->
                    assertFalse(face.key, line.part == SceneLine.Part.TITLE || line.part == SceneLine.Part.ARTIST)
                    assertTrue("${face.key}: ${line.part}", line.y <= block.top + .01f || line.top >= block.bottom - .01f)
                }
            }
        }
    }

    private fun beside(a: SceneLine, b: SceneLine): Boolean {
        fun left(line: SceneLine) = when (line.side) {
            SceneLine.Side.START -> line.x
            SceneLine.Side.CENTER -> line.x - line.width / 2f
            SceneLine.Side.END -> line.x - line.width
        }
        return left(a) + a.width <= left(b) || left(b) + b.width <= left(a)
    }

    @Test
    fun `text is never smaller than what can be read on a wrist`() {
        forEachLine { face, line, scale ->
            val smallest = if (line.part == SceneLine.Part.TITLE) 12f else 10f
            assertTrue("${face.key}: ${line.part}", line.min >= smallest)
            assertTrue("${face.key}: ${line.part} on ${scale * SceneMath.SIZE} dp is ${line.sizeAt(scale, 1f)}",
                    line.sizeAt(scale, 1f) >= smallest)
        }
    }

    /** Without this a paused song would look like one that plays. */
    @Test
    fun `a paused song shows in one place`() {
        SceneFaces.ALL.forEach { face ->
            val now = moments().first { !it.playing && !it.isMessage }
            assertTrue(face.key, face.scene.lines(now).count { it.marksPause } <= 1)
        }
    }

    private fun forEachLine(check: (SceneFace, SceneLine, Float) -> Unit) {
        SceneFaces.ALL.forEach { face ->
            moments().forEach { now ->
                face.scene.lines(now).forEach { line ->
                    screens.forEach { check(face, line, it / SceneMath.SIZE) }
                }
            }
        }
    }

    // ------------------------------------------------------------ its frames

    @Test
    fun `hiding Acoustic strings leaves the rosette running at its own speed`() {
        val now = SceneMoment().apply {
            playing = true
            durationMs = 180_000L
            progress = .5f
        }
        val ringing = AcousticScene.speed(now)
        now.acousticStrings = false
        val progress = AcousticScene.speed(now)
        assertTrue(progress > 0f && progress < ringing)
        now.decorated = false
        assertEquals(progress, AcousticScene.speed(now), 0f)
        now.playing = false
        assertEquals(0f, AcousticScene.speed(now), 0f)
    }

    @Test
    fun `nothing asks for frames while the song is paused`() {
        SceneFaces.ALL.forEach { face ->
            moments().filterNot { it.playing }.forEach { now ->
                listOf(true, false).forEach { decorated ->
                    now.decorated = decorated
                    assertEquals(face.key, 0f, face.scene.speed(now), 0f)
                }
            }
        }
    }

    /** With "remove animations" only the song itself moves, which is slow. */
    @Test
    fun `without animations a frame a second is enough`() {
        SceneFaces.ALL.forEach { face ->
            moments().filter { it.playing }.forEach { now ->
                now.decorated = false
                val speed = face.scene.speed(now)
                assertTrue("${face.key} moves $speed dp a second", speed in 0f..4f)
            }
        }
    }

    /** What a scene draws on the open ground is light, and has to be seen on a pale page too. */
    @Test
    fun `the light parts of a drawing turn dark on a pale background that was picked`() {
        val cream = 0xFFECE2CA.toInt()
        val background = GroundPicture(2, 2, IntArray(4) { cream })
        SceneFaces.ALL.forEach { face ->
            assertNull(face.key, face.pageOf(null, ground = false))
            assertEquals(face.key, cream, face.pageOf(background, ground = false))
            assertEquals(face.key, if (face.grounded) null else cream, face.pageOf(background, ground = true))
        }
        val now = SceneMoment()
        assertEquals(ScenePen.WHITE, now.open(ScenePen.WHITE))
        now.page = cream
        assertTrue(Legibility.ratio(now.open(ScenePen.WHITE), cream) >= Legibility.TEXT - .05)
    }
}
