package com.svartifoss.snfell.common.scene

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pile of photos of Instant: what leaves, what comes, how it lies and when it stands still. */
class SceneDealTest {
    private val deal = SceneDeal()
    private val pose = ScenePose()
    private var clock = 1_000L
    private val colors = SceneColors(0xC2185B, 0x2C4FD6, 0xE0A030)

    private fun pictures(title: String, artist: String = "Somebody", scene: Scene = InstantScene) =
            SceneStage.Shown(scene, SceneSong(title, artist, null, colors, 2f), object : Scene.Prepared() {
                override fun draw(pen: ScenePen, now: SceneMoment) = Unit
            })

    private fun names() = deal.cards.map { it.shown.song.title }

    private fun frame(hasNext: Boolean = true, animated: Boolean = true) =
            deal.advance(clock.also { clock += 16 }, animated, hasNext)

    /** Frames until nothing moves, and how many that took. */
    private fun rest(hasNext: Boolean = true): Int {
        var frames = 0
        do {
            frame(hasNext)
            frames++
            assertTrue("it never comes to rest", frames < 200)
        } while (deal.isMoving)
        return frames
    }

    private fun lay(card: SceneDeal.Card?) = pose.also { deal.lay(card!!, 112.5f, 104f, 0f, it) }

    @Test
    fun `a song that is not the first pulls the one before it away`() {
        deal.show(pictures("A"), animated = true)
        rest()
        assertEquals(listOf("A"), names())
        val lay = lay(deal.top).turn
        val under = deal.underTurn

        deal.show(pictures("B"), animated = true)
        assertEquals("the one that leaves is over the one that stays", listOf("B", "A"), names())
        frame()
        assertEquals("nothing jumps in the first frame", lay, lay(deal.cards.last()).turn, 1e-3f)
        assertEquals(0f, pose.right, 1e-3f)
        assertEquals("it lies where it was seen", under, lay(deal.top).turn, 1e-3f)

        var right = 0f
        repeat(20) {
            frame()
            val now = lay(deal.cards.last()).right
            assertTrue(now <= right)
            right = now
        }
        rest()
        assertEquals(listOf("B"), names())
        assertEquals(under, lay(deal.top).turn, 1e-3f)
        assertEquals(0f, pose.right, 0f)
        assertEquals(1f, pose.size, 0f)
    }

    /** Half of the card, from its middle to a corner, and the glass it has to leave. */
    @Test
    fun `a card that left is out of the glass`() {
        deal.show(pictures("A"), animated = true)
        rest()
        val card = deal.top!!
        deal.show(pictures("B"), animated = true)
        rest()
        val reach = kotlin.math.hypot(62f, 76f) * lay(card).size
        assertTrue(SceneMath.CENTER + pose.right + reach < 1f)
    }

    @Test
    fun `no two songs in a row lie the same way`() {
        for (hasNext in listOf(true, false)) for (animated in listOf(true, false)) {
            deal.clear()
            var before: Float? = null
            val seen = mutableSetOf<Float>()
            for (song in 0 until 60) {
                // Six songs over and over, so that each comes round many times.
                deal.show(pictures("Song ${song % 6}"), animated)
                // Some of them are skipped before they have come to rest.
                if (song % 3 == 0) repeat(4) { frame(hasNext, animated) } else rest(hasNext)
                val turn = deal.top!!.turn
                assertTrue(abs(turn) in SceneDeal.LEAST..SceneDeal.MOST)
                before?.let { assertTrue("$it then $turn", abs(it - turn) >= SceneDeal.APART) }
                before = turn
                seen += turn
            }
            assertTrue("only ${seen.size} ways to lie", seen.size > 20)
        }
    }

    @Test
    fun `the one before comes back over the one it covers`() {
        deal.show(pictures("A"), animated = true)
        rest()
        deal.show(pictures("B"), animated = true)
        rest()
        val covered = deal.top!!.turn

        deal.show(pictures("A"), animated = true)
        assertEquals(listOf("B", "A"), names())
        assertEquals("A", deal.top!!.shown.song.title)
        frame()
        assertTrue("it comes from outside", lay(deal.top).right < -150f)
        rest()
        assertEquals(listOf("A"), names())
        assertEquals("the one it covers stays as it lay", covered, deal.underTurn, 1e-3f)
        assertTrue(deal.showsUnder)
        assertTrue("its photo is not taken again", deal.top!!.returned)

        // And on from there, that one is on top again, as it lay.
        deal.show(pictures("B"), animated = true)
        rest()
        assertEquals(covered, deal.top!!.turn, 1e-3f)
    }

    /** The queue knows what was before the first song that was seen. */
    @Test
    fun `a song the queue has before this one comes back too`() {
        deal.show(pictures("B"), animated = true)
        deal.top!!.follow(SceneMoment().apply {
            title = "B"
            artist = "Somebody"
            previousTitle = "A"
            nextTitle = "C"
        })
        rest()
        deal.show(pictures("A"), animated = true)
        assertEquals(listOf("B", "A"), names())
    }

    @Test
    fun `two songs in turn always go forward`() {
        for (song in listOf("A", "B", "A", "B")) {
            val other = if (song == "A") "B" else "A"
            deal.show(pictures(song), animated = true)
            deal.top!!.follow(SceneMoment().apply {
                title = song
                artist = "Somebody"
                previousTitle = other
                nextTitle = other
            })
            assertEquals("the new one is the lowest", song, names().first())
            rest()
        }
    }

    @Test
    fun `songs skipped in a hurry leave one after the other`() {
        for (song in listOf("A", "B", "C", "D")) {
            deal.show(pictures(song), animated = true)
            repeat(6) { frame() }
        }
        assertEquals(listOf("D", "C", "B", "A"), names())
        assertEquals("D", deal.top!!.shown.song.title)
        rest()
        assertEquals(listOf("D"), names())
    }

    @Test
    fun `turning back in the middle brings the same card back`() {
        deal.show(pictures("A"), animated = true)
        rest()
        val first = deal.top!!
        deal.show(pictures("B"), animated = true)
        repeat(12) { frame() }
        val at = lay(first).right
        deal.show(pictures("A"), animated = true)
        assertSame(first, deal.top)
        assertEquals("it turns round where it is", at, lay(first).right, 1e-3f)
        rest()
        assertEquals(listOf("A"), names())
        assertEquals(0f, lay(first).right, 0f)

        // And once more, before the one that comes back has landed.
        deal.show(pictures("B"), animated = true)
        repeat(12) { frame() }
        deal.show(pictures("A"), animated = true)
        repeat(3) { frame() }
        deal.show(pictures("B"), animated = true)
        rest()
        assertEquals(listOf("B"), names())
    }

    @Test
    fun `without animations the next song is there at once`() {
        deal.show(pictures("A"), animated = false)
        frame(animated = false)
        deal.show(pictures("B"), animated = false)
        assertEquals(listOf("B"), names())
        frame(animated = false)
        assertFalse(deal.isMoving)
        assertEquals(0f, lay(deal.top).right, 0f)
        assertTrue(deal.showsUnder)

        // Switched off in the middle of a change, which ends there.
        deal.show(pictures("C"), animated = true)
        frame()
        frame(animated = false)
        assertEquals(listOf("C"), names())
        assertFalse(deal.isMoving)
    }

    @Test
    fun `a cover that comes later and a message are not dealt`() {
        deal.show(pictures("A"), animated = true)
        rest()
        val card = deal.top
        val withCover = pictures("A")
        deal.show(withCover, animated = true)
        assertSame(card, deal.top)
        assertSame(withCover, deal.top!!.shown)
        deal.show(pictures("", ""), animated = true)
        assertSame(card, deal.top)
        deal.show(pictures("B"), animated = true)
        assertEquals(listOf("B"), names())
    }

    @Test
    fun `another layout starts a pile of its own`() {
        deal.show(pictures("A"), animated = true)
        rest()
        val card = deal.top
        deal.show(pictures("A", scene = LamplightScene), animated = true)
        assertNotSame(card, deal.top)
        assertEquals(1, deal.cards.size)
        deal.show(null, animated = true)
        assertNull(deal.top)
        assertFalse(frame())
        assertFalse(deal.isMoving)
    }

    @Test
    fun `the next one comes out when the queue arrives`() {
        deal.show(pictures("A"), animated = true)
        rest(hasNext = false)
        assertFalse(deal.showsUnder)
        assertEquals(deal.top!!.turn, deal.underTurn, 1e-3f)
        rest(hasNext = true)
        assertTrue(deal.showsUnder)
        assertTrue(abs(deal.underTurn - deal.top!!.turn) >= SceneDeal.APART)
    }

    @Test
    fun `a still pile asks for no frames`() {
        deal.show(pictures("A"), animated = true)
        assertEquals("the first song is simply there", 1, rest())
        frame()
        assertFalse(deal.isMoving)
        deal.show(pictures("B"), animated = true)
        val frames = rest()
        assertTrue("$frames frames", frames * 16 in 500..1_000)
    }

    @Test
    fun `a card keeps its own names and its own place in the song`() {
        deal.show(pictures("A"), animated = true)
        val card = deal.top!!
        val now = SceneMoment().apply {
            title = "A"
            artist = "Somebody"
            positionMs = 90_000L
        }
        card.follow(now)
        assertNull("its own song is what the app writes", card.says(SceneLine.Part.TITLE, now))

        now.title = "B"
        now.artist = "Another"
        now.positionMs = 0L
        card.follow(now)
        assertEquals("A", card.says(SceneLine.Part.TITLE, now))
        assertEquals("Somebody", card.says(SceneLine.Part.ARTIST, now))
        assertNull(card.says(SceneLine.Part.CLOCK, now))
        assertEquals(90_000L, card.positionMs)
    }

    @Test
    fun `the always-on screen lies as the player does`() {
        assertEquals("before any song was seen", SceneDeal.turnOf("A", "Somebody"), deal.turnOf("A", "Somebody"), 0f)
        deal.show(pictures("A"), animated = false)
        assertEquals(deal.top!!.turn, deal.turnOf("A", "Somebody"), 0f)
        assertEquals(SceneDeal.turnOf("A", "Somebody"), deal.top!!.turn, 0f)

        // A song that came while the screen was dim lies there as it will once the player is back.
        val dim = deal.turnOf("B", "Somebody")
        assertTrue(abs(dim - deal.top!!.turn) >= SceneDeal.APART)
        deal.show(pictures("B"), animated = false)
        assertEquals(dim, deal.top!!.turn, 0f)
        assertNotNull(deal.top)
    }
}
