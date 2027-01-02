package com.svartifoss.snfell.view.watchface.sample

import android.content.Context

/**
 * The songs a preview of the watch shows when nothing is playing, each with a cover drawn in
 * [SampleCovers]. Each cover is hard on a theme in its own way: a sunset, one with no colour, a
 * loud yellow one, a deep blue one, a pale one, a dark green one full of detail, a warm one and a
 * violet one. The songs and the artists do not exist, and their names stay as they are in every
 * language.
 */
enum class SampleSong(val title: String, val artist: String, val durationMs: Long) {
    SUNSET("Harbour Lights", "The Long Weekend", 214_000L),
    SMOKE("Nine", "Ada Fenn", 161_000L),
    CITRUS("Citrus", "Tropical Static", 183_000L),
    STAIRS("Midnight Blueprint", "Cobalt Room", 198_000L),
    PAPER("Paper Garden", "Sol & Vera", 252_000L),
    FERN("Saudade Elétrica", "Irmãos Vidal", 232_000L),
    CLAY("Everything We Left on the Table", "Northbound Choir", 305_000L),
    BLOOM("Ultraviolet", "Kite & Comet", 192_000L);

    /** The song after this one, which is also what a preview calls the next in the queue. */
    val next: SampleSong get() = after(1)

    /** The song [places] after this one, going round; before it where [places] is negative. */
    fun after(places: Int): SampleSong = entries[(ordinal + places).mod(entries.size)]

    companion object {
        /** What a new install shows, and every picture that has to come out the same for everyone. */
        val FIRST = SUNSET

        /** The song [name] stands for; a name no build knows any more is the first song. */
        fun named(name: String?): SampleSong = entries.firstOrNull { it.name == name } ?: FIRST
    }
}

/**
 * What a tap on the covers beside a preview brings up, or null for the song that is playing.
 *
 * With nothing playing ([live] false) the samples simply go round. Over a song that plays, its own
 * cover comes first and the samples follow it in order, so it is met again on every round.
 */
internal fun nextSample(chosen: SampleSong, live: Boolean, sampleShown: Boolean): SampleSong? = when {
    !live -> chosen.next
    !sampleShown -> SampleSong.FIRST
    chosen == SampleSong.entries.last() -> null
    else -> chosen.next
}

/**
 * The sample song every preview on the phone shows, so that themes are always compared on one cover
 * and trying another cover changes them all.
 *
 * It belongs to this phone's previews and to nothing else: it is kept in a file of its own, because
 * the default preferences are what the watch is sent, what a theme is captured from and what a
 * backup holds.
 */
object SampleSongChoice {
    private const val PREFS = "preview_sample"
    private const val SONG = "song"

    private var chosen: SampleSong? = null

    fun current(context: Context): SampleSong = chosen
            ?: SampleSong.named(store(context).getString(SONG, null)).also { chosen = it }

    fun choose(context: Context, song: SampleSong) {
        if (song == current(context)) return
        chosen = song
        store(context).edit().putString(SONG, song.name).apply()
    }

    private fun store(context: Context) =
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
