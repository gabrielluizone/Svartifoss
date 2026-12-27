package com.svartifoss.snfell.common.scene

import java.text.BreakIterator
import java.util.Locale

/**
 * Breaks a text into lines where its language allows it, and finds the largest size all of it fits
 * at. The two apps and the letters a scene draws by itself share it, so a title breaks at the same
 * places on the watch and in the preview.
 *
 * Any unit works, as long as sizes, rooms and widths are in the same one.
 */
object TextFit {
    class Fitted(val size: Float, val lines: List<String>)

    /**
     * [text] in at most [most] lines, at the largest size from [largest] down to [smallest] that
     * holds all of it. Each line has the width [room] gives for its place and the size, and all of
     * them together the [height], a line being [leading] times as high as its letters. What does
     * not even fit at [smallest] ends in an ellipsis.
     */
    fun fit(
            text: String, largest: Float, smallest: Float, most: Int,
            height: Float = Float.MAX_VALUE, leading: Float = 1.15f, step: Float = .5f,
            width: (text: String, size: Float) -> Float,
            room: (line: Int, size: Float) -> Float
    ): Fitted {
        var size = largest
        while (true) {
            val lines = minOf(most, (height / (size * leading)).toInt())
            wrap(text, lines, { room(it, size) }, { width(it, size) })?.let { return Fitted(size, it) }
            if (size <= smallest) break
            size = maxOf(size - step, smallest)
        }
        val lines = minOf(most, (height / (smallest * leading)).toInt()).coerceAtLeast(1)
        return Fitted(smallest, cut(text, lines, { room(it, smallest) }, { width(it, smallest) }))
    }

    /**
     * [text] in as few lines as it needs, or null when that is more than [most] or one of its words
     * is longer than a line. The lines are made about as long as each other, so that no word is
     * left alone on the last one.
     */
    fun wrap(text: String, most: Int, room: (line: Int) -> Float, width: (String) -> Float): List<String>? {
        val ends = breaksOf(text)
        var best = greedy(text, ends, most, room, width) ?: return null
        if (best.size == 1) return best
        var narrower = 1f - NARROWING
        while (narrower > .5f) {
            best = greedy(text, ends, best.size, { room(it) * narrower }, width) ?: break
            narrower -= NARROWING
        }
        return best
    }

    /** The largest size from [largest] down to [smallest] at which every word of [text] has [room]. */
    fun sizeForWords(
            text: String, largest: Float, smallest: Float, room: Float, step: Float = .5f,
            width: (text: String, size: Float) -> Float
    ): Float {
        val words = piecesOf(text).map { it.trim() }
        var size = largest
        while (size > smallest && words.any { width(it, size) > room }) size = maxOf(size - step, smallest)
        return size
    }

    /** As much of [text] as [lines] hold, with an ellipsis at its end. */
    fun cut(text: String, lines: Int, room: (line: Int) -> Float, width: (String) -> Float): List<String> {
        // Counted in letters as they are read, so that none is cut in half.
        val letters = endsOf(BreakIterator.getCharacterInstance(Locale.ROOT), text)
        var kept = 0
        var tooLong = letters.size
        var best = listOf("…")
        while (tooLong - kept > 1) {
            val middle = (kept + tooLong) / 2
            val shorter = text.substring(0, letters[middle - 1]).trimEnd() + "…"
            val wrapped = greedy(shorter, breaksOf(shorter), lines, room, width)
            if (wrapped == null) {
                tooLong = middle
            } else {
                kept = middle
                best = wrapped
            }
        }
        return best
    }

    private fun greedy(
            text: String, ends: List<Int>, most: Int, room: (Int) -> Float, width: (String) -> Float
    ): List<String>? {
        if (most < 1) return null
        val lines = ArrayList<String>(most)
        var start = 0
        var held = 0
        for (end in ends) {
            if (width(text.substring(start, end).trim()) <= room(lines.size)) {
                held = end
                continue
            }
            if (held == start || lines.size == most - 1) return null
            lines += text.substring(start, held).trim()
            start = held
            if (width(text.substring(start, end).trim()) > room(lines.size)) return null
            held = end
        }
        lines += text.substring(start).trim()
        return lines
    }

    /** [text] in the parts a line may end after. A space belongs to the word before it. */
    fun piecesOf(text: String): List<String> = partsOf(text, breaksOf(text))

    /** [text] letter by letter, as it is read. One of them may be several characters. */
    fun lettersOf(text: String): List<String> =
            partsOf(text, endsOf(BreakIterator.getCharacterInstance(Locale.ROOT), text))

    private fun partsOf(text: String, ends: List<Int>): List<String> {
        var start = 0
        return ends.map { end -> text.substring(start, end).also { start = end } }
    }

    /** Where a line may end: after a space or a hyphen, and between the letters of some scripts. */
    private fun breaksOf(text: String): List<Int> =
            endsOf(BreakIterator.getLineInstance(Locale.ROOT), text)

    private fun endsOf(places: BreakIterator, text: String): List<Int> {
        places.setText(text)
        return generateSequence { places.next().takeIf { it != BreakIterator.DONE } }.toList()
    }

    private const val NARROWING = .04f
}
