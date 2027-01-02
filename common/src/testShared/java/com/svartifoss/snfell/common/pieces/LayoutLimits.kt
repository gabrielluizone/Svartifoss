package com.svartifoss.snfell.common.pieces

/**
 * What a layout cannot have changed, and why. These are the only ones: a setting that does nothing on
 * a layout and is not in here fails the test, and so does one in here that has started to work.
 *
 * It is a last resort. A piece that is the whole idea of a design can still have its font, its colour
 * or its background changed, or be switched off, and that comes before a line in this list.
 */
object LayoutLimits {

    private class Limit(val why: String, val faces: Set<String>, val pieces: Set<String>)

    private fun limit(why: String, faces: String, vararg pieces: String) =
            Limit(why, faces.split(' ').toSet(), pieces.toSet())

    private val CLOCK_TEXT = arrayOf("clock.opacity", "clock.font", "clock.weight", "clock.weight.playfair",
            "clock.italic", "clock.size", "clock.tracking", "clock.width", "clock.roundness", "dim.clock.font")

    private val ALL = listOf(
            limit("Every letter is on a flap of its own", "departures",
                    "title.tracking", "artist.tracking", "clock.tracking", "title.lines", "artist.lines"),
            limit("Its clock is two hands", "movement", *CLOCK_TEXT),
            limit("The title is one line along a curve or a band", "side_a countdown encore", "title.lines"),
            limit("The artist is one line along a curve or an edge", "swell side_a countdown", "artist.lines"),
            limit("The title has one line of its card", "chat metadata zine", "title.lines"),
            limit("The artist has one line of its card", "ticket chat eight_bit", "artist.lines"),
            limit("The artist is a word of the title's sentence", "note",
                    "artist.size", "artist.lines", "artist.shadow", "artist.outline", "artist.backdrop"),
            limit("Its buttons are the ones of the chat", "chat", "buttons.place"),
            limit("What it adds only moves", "rose_window contour", "ground.details"))

    /** Why [piece] does nothing on [face], or null where it has to work. */
    fun reason(face: String, piece: String): String? =
            ALL.firstOrNull { face in it.faces && piece in it.pieces }?.why

    /** All of them, as the layout and the piece. */
    val CELLS: Set<Pair<String, String>> =
            ALL.flatMap { limit -> limit.faces.flatMap { face -> limit.pieces.map { face to it } } }.toSet()
}
