package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepFadeTest {
    private var volume = 9
    private val fade = SleepFade({ volume }, { volume = it })

    private fun fadeUntil(leftMs: Long) {
        for (left in SleepFade.LENGTH_MS downTo leftMs step SleepFade.STEP_MS) fade.step(left)
    }

    @Test
    fun `the volume falls evenly and stays audible until the pause`() {
        assertEquals(9, SleepFade.levelAt(60_000L, 9))
        assertEquals(5, SleepFade.levelAt(30_000L, 9))
        assertEquals(1, SleepFade.levelAt(1L, 9))
        assertEquals(1, SleepFade.levelAt(0L, 9))
        val levels = (SleepFade.LENGTH_MS downTo 0L step SleepFade.STEP_MS).map { SleepFade.levelAt(it, 9) }
        assertTrue(levels.zipWithNext().all { (before, after) -> before - after in 0..1 })
    }

    @Test
    fun `a volume with nothing to lower is left as it is`() {
        assertEquals(1, SleepFade.levelAt(0L, 1))
        assertEquals(0, SleepFade.levelAt(0L, 0))
    }

    @Test
    fun `the volume is back after the pause`() {
        fadeUntil(0L)
        assertEquals(1, volume)
        fade.finish()
        assertEquals(9, volume)
    }

    @Test
    fun `whoever turns the volume keeps it`() {
        fadeUntil(20_000L)
        volume = 7
        fade.step(19_000L)
        fade.step(1_000L)
        assertEquals(7, volume)
        fade.finish()
        assertEquals(7, volume)
    }

    @Test
    fun `a volume turned after the last step is kept too`() {
        fadeUntil(0L)
        volume = 0
        fade.finish()
        assertEquals(0, volume)
    }

    @Test
    fun `a timer that never came to its last minute changes nothing`() {
        fade.finish()
        assertEquals(9, volume)
    }

    @Test
    fun `the next timer fades again, also after somebody took over`() {
        fadeUntil(30_000L)
        volume = 6
        fade.step(29_000L)
        fade.finish()
        fadeUntil(0L)
        assertEquals(1, volume)
        fade.finish()
        assertEquals(6, volume)
    }
}
