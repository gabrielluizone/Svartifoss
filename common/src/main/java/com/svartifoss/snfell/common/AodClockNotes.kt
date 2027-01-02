package com.svartifoss.snfell.common

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.BatteryManager
import android.text.format.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * What stands by the time on the always-on screen: the date and the battery of the watch, where the
 * theme wants them, and two small bars while the song is paused and nothing else there says so.
 *
 * A layout with a large clock has them as one line over its digits. The small clock at the top of the
 * others has them at its sides, along the glass ([AodClockArc]).
 */
data class AodClockNotes(
        val paused: Boolean = false,
        val date: String = "",
        /** [date] without the month, for where that does not fit. */
        val shortDate: String = "",
        val battery: String = ""
) {
    val isEmpty: Boolean get() = !paused && date.isEmpty() && battery.isEmpty()

    /** The line of them, the longest first. */
    val lines: List<String> by lazy(LazyThreadSafetyMode.NONE) {
        listOf(date, shortDate).map { day ->
            listOf(day, battery).filter(String::isNotEmpty).joinToString(SEPARATOR)
        }.distinct()
    }

    companion object {
        val NONE = AodClockNotes()

        private const val SEPARATOR = " · "

        /** The half height of the bars beside letters that are 1 high. */
        const val BARS = .36f

        /** From the middle of the bars to the letters after them, in the same measure. */
        const val BARS_TO_LETTERS = .72f

        /** @param battery how full it is in percent, or null where it is not wanted or not known. */
        fun of(
                paused: Boolean, showDate: Boolean, now: Date, battery: Int?, locale: Locale = Locale.getDefault()
        ): AodClockNotes {
            fun day(skeleton: String) =
                    SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(now)
            return AodClockNotes(
                    paused = paused,
                    date = if (showDate) day("EEEMMMd") else "",
                    shortDate = if (showDate) day("EEEd") else "",
                    battery = battery?.let { NumberFormat.getPercentInstance(locale).format(it / 100.0) }.orEmpty())
        }

        /** How full the battery of this device is. The system keeps its last answer, so this wakes nothing. */
        fun batteryOf(context: Context): Int? {
            val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
            val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            return if (level < 0 || scale <= 0) null else level * 100 / scale
        }
    }
}

/**
 * The [AodClockNotes] of the small clock: the date at its left and the battery at its right, along
 * the edge of a round glass, which has room for them there over the title. On a square screen they
 * stand in one line with it.
 *
 * Everything in pixels of the canvas. Both apps draw it with this.
 */
class AodClockArc {
    private val letters = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    /**
     * @param size how large the letters are.
     * @param clockWidth how wide the time is, which has its middle at [centreX].
     * @param baseline what the time stands on, from the top of the canvas.
     * @param centreY the middle of the glass.
     * @param edge how much dark glass there is between the letters and the edge of a round one.
     */
    fun draw(
            canvas: Canvas, notes: AodClockNotes, centreX: Float, centreY: Float, baseline: Float,
            clockWidth: Float, size: Float, typeface: Typeface?, color: Int, round: Boolean, edge: Float
    ) {
        if (notes.isEmpty) return
        letters.typeface = typeface
        letters.textSize = size
        letters.color = color
        bar.color = color
        // As far out as the glass lets them: on the line of the clock they came down into the title.
        val radius = if (round) max(centreY - baseline, centreY - edge - size * CAPITALS) else centreY - baseline
        val gap = size * GAP
        var left = clockWidth / 2f + gap
        if (notes.shortDate.isNotEmpty()) {
            val width = letters.measureText(notes.shortDate)
            write(canvas, notes.shortDate, -left - width, centreX, centreY, radius, round)
            left += width + gap * .8f
        }
        if (notes.paused) bars(canvas, -left - size * AodClockNotes.BARS, centreX, centreY, radius, size, round)
        if (notes.battery.isNotEmpty()) {
            write(canvas, notes.battery, clockWidth / 2f + gap, centreX, centreY, radius, round)
        }
    }

    /** [text], beginning [from] pixels along the line from the middle of the time. */
    private fun write(
            canvas: Canvas, text: String, from: Float, centreX: Float, centreY: Float, radius: Float, round: Boolean
    ) {
        if (!round) {
            canvas.drawText(text, centreX + from, centreY - radius, letters)
            return
        }
        // The upper half of the circle, from nine o'clock. Its middle is at the time.
        path.rewind()
        path.addArc(centreX - radius, centreY - radius, centreX + radius, centreY + radius, 180f, 180f)
        canvas.drawTextOnPath(text, path, Math.PI.toFloat() / 2f * radius + from, 0f, letters)
    }

    private fun bars(
            canvas: Canvas, at: Float, centreX: Float, centreY: Float, radius: Float, size: Float, round: Boolean
    ) {
        val half = size * AodClockNotes.BARS
        canvas.save()
        if (round) canvas.rotate(Math.toDegrees((at / radius).toDouble()).toFloat(), centreX, centreY)
        else canvas.translate(at, 0f)
        for (side in BAR_LEFTS) {
            val x = centreX + half * side
            canvas.drawRect(x, centreY - radius - half * 2f, x + half * BAR_WIDTH, centreY - radius, bar)
        }
        canvas.restore()
    }

    companion object {
        /** How large the letters are beside a clock that is 1 large. */
        const val SIZE = .7f

        private const val GAP = .55f

        /** How high a capital of letters that are 1 large is. */
        private const val CAPITALS = .74f
        private const val BAR_WIDTH = .5f
        private val BAR_LEFTS = floatArrayOf(-.75f, .25f)
    }
}
