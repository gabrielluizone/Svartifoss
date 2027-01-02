package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.WatchTypography
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.InputStream

/**
 * What a font file says about itself: which letters it has and how far its weight, its width and
 * its other axes go.
 *
 * `Paint.hasGlyph` cannot tell whether a family has a letter, because it counts the system's fonts
 * too, and those have nearly everything. Only the tables this needs are read, so asking about the
 * largest family costs a few kilobytes.
 */
class FontFacts private constructor(
        /** The letters it has, as pairs of a first and a last one, in order. */
        private val ranges: IntArray,
        private val axes: Map<String, Axis>
) {
    class Axis(val min: Float, val default: Float, val max: Float)

    fun has(letter: Int): Boolean {
        var low = 0
        var high = ranges.size / 2 - 1
        while (low <= high) {
            val middle = (low + high) ushr 1
            when {
                letter < ranges[middle * 2] -> high = middle - 1
                letter > ranges[middle * 2 + 1] -> low = middle + 1
                else -> return true
            }
        }
        return false
    }

    /** Whether every letter of [text] is in the font. What has no shape of its own does not count. */
    fun draws(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val letter = text.codePointAt(index)
            index += Character.charCount(letter)
            if (!isInvisible(letter) && !has(letter)) return false
        }
        return true
    }

    fun has(axis: String): Boolean = axis in axes

    /**
     * The axis values for a weight, a width in percent and an optical size, each kept to what the
     * font has, with the grade and the roundness of [moved] axes. Null for a font without axes.
     */
    fun settings(
            weight: Int, width: Float, opticalSize: Float?, moved: WatchTypography.FlexAxes? = null
    ): String? {
        if (axes.isEmpty()) return null
        fun value(axis: String, wanted: Float?): String? {
            val limits = axes[axis] ?: return null
            val number = (wanted ?: limits.default).coerceIn(limits.min, limits.max)
            return "'$axis' ${if (number % 1f == 0f) number.toInt().toString() else number.toString()}"
        }
        return listOfNotNull(
                value("wght", weight.toFloat()), value("wdth", width), value("opsz", opticalSize),
                moved?.let { value("GRAD", it.grade) }, moved?.let { value("ROND", it.roundness) })
                .joinToString(", ").ifEmpty { null }
    }

    companion object {
        /** Knows nothing, so every text is drawn in the family that stands in. */
        val NONE = FontFacts(IntArray(0), emptyMap())

        /** Reads a TrueType or OpenType font. [open] is called once and the stream closed. */
        fun read(open: () -> InputStream): FontFacts = open().use { stream ->
            val reader = Forward(stream)
            val header = reader.bytes(12)
            val count = short(header, 4)
            val directory = reader.bytes(count * 16)
            val wanted = (0 until count).mapNotNull { index ->
                val at = index * 16
                val tag = String(directory, at, 4, Charsets.US_ASCII)
                if (tag != "cmap" && tag != "fvar") null
                else Triple(tag, int(directory, at + 8), int(directory, at + 12))
            }.sortedBy { it.second }
            var ranges = IntArray(0)
            var axes = emptyMap<String, Axis>()
            wanted.forEach { (tag, offset, length) ->
                reader.skipTo(offset)
                val table = reader.bytes(length)
                if (tag == "cmap") ranges = letters(table) else axes = axes(table)
            }
            FontFacts(ranges, axes)
        }

        internal fun read(bytes: ByteArray): FontFacts = read { ByteArrayInputStream(bytes) }

        private fun isInvisible(letter: Int): Boolean = Character.isWhitespace(letter) ||
                Character.isSpaceChar(letter) || when (Character.getType(letter).toByte()) {
            Character.FORMAT, Character.CONTROL -> true
            // The marks that only choose how the letter before them looks.
            else -> letter in 0xFE00..0xFE0F || letter in 0xE0100..0xE01EF
        }

        /** The map of the font for whole Unicode when it has one, else the one for its first plane. */
        private fun letters(table: ByteArray): IntArray {
            val count = short(table, 2)
            val offsets = (0 until count).map { int(table, 4 + it * 8 + 4) }
                    .distinct().filter { it >= 0 && it + 4 <= table.size }
            offsets.firstOrNull { short(table, it) == 12 }?.let { return groups(table, it) }
            offsets.firstOrNull { short(table, it) == 4 }?.let { return segments(table, it) }
            return IntArray(0)
        }

        private fun groups(table: ByteArray, at: Int): IntArray {
            val ranges = Ranges()
            repeat(int(table, at + 12)) { index ->
                val group = at + 16 + index * 12
                val first = int(table, group)
                val glyph = int(table, group + 8)
                // Glyph 0 is the box that stands for a missing letter.
                ranges.add(if (glyph == 0) first + 1 else first, int(table, group + 4))
            }
            return ranges.toArray()
        }

        private fun segments(table: ByteArray, at: Int): IntArray {
            val ranges = Ranges()
            val twice = short(table, at + 6)
            val ends = at + 14
            val starts = ends + twice + 2
            val deltas = starts + twice
            val offsets = deltas + twice
            for (segment in 0 until twice step 2) {
                val first = short(table, starts + segment)
                val last = short(table, ends + segment)
                if (first == 0xFFFF) continue
                val offset = short(table, offsets + segment)
                val delta = short(table, deltas + segment)
                for (letter in first..last) {
                    val glyph = if (offset == 0) (letter + delta) and 0xFFFF else {
                        val place = offsets + segment + offset + (letter - first) * 2
                        if (place + 2 > table.size) 0 else short(table, place)
                    }
                    if (glyph != 0) ranges.add(letter, letter)
                }
            }
            return ranges.toArray()
        }

        private fun axes(table: ByteArray): Map<String, Axis> {
            val start = short(table, 4)
            val count = short(table, 8)
            val size = short(table, 10)
            return (0 until count).associate { index ->
                val at = start + index * size
                fun fixed(offset: Int) = int(table, at + offset) / 65536f
                String(table, at, 4, Charsets.US_ASCII) to Axis(fixed(4), fixed(8), fixed(12))
            }
        }

        private fun short(bytes: ByteArray, at: Int): Int =
                (bytes[at].toInt() and 0xFF shl 8) or (bytes[at + 1].toInt() and 0xFF)

        private fun int(bytes: ByteArray, at: Int): Int = short(bytes, at) shl 16 or short(bytes, at + 2)
    }

    private class Ranges {
        private var values = IntArray(256)
        private var used = 0

        fun add(first: Int, last: Int) {
            if (last < first) return
            if (used > 0 && first == values[used - 1] + 1) {
                values[used - 1] = last
                return
            }
            if (used + 2 > values.size) values = values.copyOf(values.size * 2)
            values[used++] = first
            values[used++] = last
        }

        fun toArray(): IntArray = values.copyOf(used)
    }

    /** Reads forwards only, which is all a packaged file allows. */
    private class Forward(private val stream: InputStream) {
        private var position = 0

        fun skipTo(offset: Int) {
            while (position < offset) {
                val skipped = stream.skip((offset - position).toLong()).toInt()
                if (skipped > 0) position += skipped
                else if (stream.read() < 0) throw EOFException() else position++
            }
        }

        fun bytes(count: Int): ByteArray {
            val bytes = ByteArray(count)
            var filled = 0
            while (filled < count) {
                val read = stream.read(bytes, filled, count - filled)
                if (read < 0) throw EOFException()
                filled += read
            }
            position += count
            return bytes
        }
    }
}
