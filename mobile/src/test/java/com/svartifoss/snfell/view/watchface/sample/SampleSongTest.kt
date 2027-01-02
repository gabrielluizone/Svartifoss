package com.svartifoss.snfell.view.watchface.sample

import com.svartifoss.snfell.common.MiscPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleSongTest {

    @Test
    fun theSongsGoRound() {
        var song = SampleSong.FIRST
        val heard = List(SampleSong.entries.size) { song.also { song = song.next } }

        assertEquals(SampleSong.entries, heard)
        assertEquals(SampleSong.FIRST, song)
        assertEquals(SampleSong.entries.last(), SampleSong.FIRST.after(-1))
        assertEquals(SampleSong.FIRST, SampleSong.FIRST.after(SampleSong.entries.size * 3))
    }

    @Test
    fun aSongIsFoundByTheNameItWasKeptUnder() {
        SampleSong.entries.forEach { assertEquals(it, SampleSong.named(it.name)) }
        // A cover that a later build drops must not leave the previews without one.
        assertEquals(SampleSong.FIRST, SampleSong.named("a cover of another build"))
        assertEquals(SampleSong.FIRST, SampleSong.named(null))
    }

    @Test
    fun everySongTellsItselfApart() {
        assertEquals(SampleSong.entries.size, SampleSong.entries.map { it.title }.toSet().size)
        assertEquals(SampleSong.entries.size, SampleSong.entries.map { it.artist }.toSet().size)
        assertTrue(SampleSong.entries.all { it.durationMs in 120_000L..360_000L })
    }

    @Test
    fun withNothingPlayingATapGoesThroughTheSamples() {
        SampleSong.entries.forEach {
            assertEquals(it.next, nextSample(it, live = false, sampleShown = false))
        }
    }

    /** The cover that is playing is never lost: it is one of the covers a round goes through. */
    @Test
    fun overASongARoundComesBackToTheSong() {
        // Whatever was left chosen, a round over a song starts at the first sample.
        var chosen = SampleSong.PAPER
        var shown: SampleSong? = null
        val round = List(SampleSong.entries.size + 1) {
            shown = nextSample(chosen, live = true, sampleShown = shown != null)
            shown?.let { chosen = it }
            shown
        }

        assertEquals(SampleSong.entries + null, round)
    }

    /** The chosen cover is the phone's own: nothing the watch is sent or a backup holds names it. */
    @Test
    fun theChoiceIsNoSetting() {
        assertFalse(MiscPreferences.EXPORTABLE.any { "sample" in it.key })
    }
}
