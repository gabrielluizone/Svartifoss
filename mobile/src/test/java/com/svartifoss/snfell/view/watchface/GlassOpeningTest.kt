package com.svartifoss.snfell.view.watchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassOpeningTest {
    private val opening = GlassOpening()

    private fun at(now: Long, playing: Boolean, moves: Boolean = true) =
            opening.advance(playing, moves, now)

    @Test
    fun theFirstLookShowsTheSongAsItIs() {
        assertFalse(at(5_000, playing = true))
        assertEquals(1f, opening.open, 0f)
        assertFalse(at(5_500, playing = true))
        assertEquals(1f, opening.open, 0f)
    }

    @Test
    fun aPauseIsASpringThatComesToRest() {
        at(0, playing = true)
        assertTrue(at(1_000, playing = false))
        assertEquals("It starts where it was", 1f, opening.open, .001f)
        assertTrue(at(1_100, playing = false))
        assertTrue("${opening.open}", opening.open in .2f..0.9f)
        assertFalse(at(2_000, playing = false))
        assertEquals(0f, opening.open, 0f)
        assertFalse("And stays there", at(9_000, playing = false))
    }

    @Test
    fun aSecondPressOnTheWayTurnsBackFromWhereItIs() {
        at(0, playing = true)
        at(1_000, playing = false)
        at(1_080, playing = false)
        val turned = opening.open
        assertTrue(at(1_090, playing = true))
        assertEquals(turned, opening.open, .001f)
        at(3_000, playing = true)
        assertEquals(1f, opening.open, 0f)
    }

    @Test
    fun aPictureThatStandsStillShowsTheStateAtOnce() {
        at(0, playing = true, moves = false)
        assertFalse(at(10, playing = false, moves = false))
        assertEquals(0f, opening.open, 0f)
        // And has nothing left to make up for when it is seen moving afterwards.
        assertFalse(at(20, playing = false))
        assertEquals(0f, opening.open, 0f)
    }
}
