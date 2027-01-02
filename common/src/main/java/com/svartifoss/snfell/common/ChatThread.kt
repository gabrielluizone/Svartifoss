package com.svartifoss.snfell.common

import kotlin.math.max
import kotlin.math.min

/**
 * Where Chat has its messages and its circles, in dp from the top of the glass, for the watch and
 * the phone's miniature alike.
 *
 * The thread stands on the row of circles and grows upwards, so what is oldest leaves first when
 * there is no room: the day above the messages. It used to be a plain column, and there the circles
 * came last and got what was left. On a small watch that pressed them flat.
 *
 * A third circle reaches the edge of a round screen. The outer two are raised until they are whole,
 * and the time, which was above the last of them, goes into the gap that leaves over the middle one.
 */
class ChatThread private constructor(
        /** The top of the day, or null where it has no room. */
        val day: Float?,
        val message: Float,
        val voice: Float,
        val voiceHeight: Float,
        val time: Float,
        /** Whether the time stands in the middle, between the outer circles, and not at the end. */
        val timeInRow: Boolean,
        /** How far the whole thread was moved up by the place the user chose for it. */
        val lift: Float
) {

    /** The circles under the thread, [diameter] large and [gap] apart. */
    class Circles internal constructor(
            val count: Int, val diameter: Float, val gap: Float, private val middle: Float, private val outer: Float
    ) {
        /** The middle of the circle at [index], from the top of the glass. */
        fun centre(index: Int): Float = if (index == 0 || index == count - 1) outer else middle

        /** The same, from the middle of the screen to the right. */
        fun offset(index: Int): Float = (index - (count - 1) / 2f) * (diameter + gap)

        internal val top: Float get() = min(middle, outer) - diameter / 2f

        /** Where the gap over a middle circle ends, or [top] without one. */
        internal val gapEnd: Float get() = if (count < 3) top else middle - diameter / 2f
    }

    companion object {
        private val geometry = FaceGeometry.Chat

        /** What the gaps and the voice message can be made smaller to. */
        private const val LEAST_ACTION_GAP = 3f
        private const val LEAST_MESSAGE_GAP = 3f
        private const val LEAST_DAY_GAP = 4f
        private const val LEAST_TIME_GAP = 1f
        private const val LEAST_VOICE = 48f

        /** The day is short and can go closer to the edge than a message, which is cut there, but
         *  not over the clock. */
        private const val DAY_TOP = .05f
        private const val CLOCK_END = 22f
        private const val MESSAGE_TOP = .14f

        fun circles(screen: Float, count: Int, diameter: Float, gap: Float, round: Boolean): Circles {
            val middle = screen * (1f - geometry.BOTTOM_PADDING_FRACTION) - diameter / 2f
            val outer = AmbientGeometry.circleRowCentreDp(screen, diameter, gap, count, middle, round)
            return Circles(count, diameter, gap, middle, outer)
        }

        /**
         * @param day how tall the day is
         * @param message how tall the message with the title is, 0 without one
         * @param time how tall the time is, 0 while it is hidden
         */
        fun of(
                screen: Float, circles: Circles, day: Float, message: Float, time: Float, clock: Boolean,
                position: TextBlockPosition = TextBlockPosition.FOLLOW
        ): ChatThread {
            val inRow = time > 0f && circles.gapEnd - circles.top >= time * LEAST_RISE
            val highestDay = if (clock) max(screen * geometry.TOP_PADDING_FRACTION, CLOCK_END)
                    else screen * DAY_TOP

            val timeRow = if (inRow) 0f else time
            var timeGap = 0f
            var actionGap = 0f
            var messageGap = 0f
            var dayGap = 0f
            var voiceHeight = 0f
            fun asDrawn() {
                timeGap = if (timeRow > 0f) geometry.TIME_TOP_PADDING_DP else 0f
                actionGap = geometry.VOICE_TO_ACTION_GAP_DP
                messageGap = geometry.CURRENT_TO_VOICE_GAP_DP
                dayGap = geometry.DAY_TO_MESSAGE_GAP_DP
                voiceHeight = geometry.VOICE_BUBBLE_HEIGHT_DP
            }

            fun messageTop() = circles.top - actionGap - timeRow - timeGap - voiceHeight - messageGap - message

            /** Makes [missing] of room, first from the gaps, and says whether there was enough. */
            fun tighten(missing: Float): Boolean {
                var left = max(missing, 0f)
                fun from(size: Float, least: Float): Float {
                    val taken = min(left, max(size - least, 0f))
                    left -= taken
                    return size - taken
                }
                dayGap = from(dayGap, LEAST_DAY_GAP)
                actionGap = from(actionGap, LEAST_ACTION_GAP)
                messageGap = from(messageGap, LEAST_MESSAGE_GAP)
                timeGap = from(timeGap, LEAST_TIME_GAP)
                voiceHeight = from(voiceHeight, LEAST_VOICE)
                return left <= 0f
            }

            asDrawn()
            val showsDay = tighten(highestDay - (messageTop() - dayGap - day))
            if (!showsDay) {
                asDrawn()
                dayGap = 0f
                tighten(screen * MESSAGE_TOP - messageTop())
            }

            val free = if (showsDay) messageTop() - dayGap - day - highestDay
                    else messageTop() - screen * MESSAGE_TOP
            val lift = max(free, 0f) * when (position) {
                TextBlockPosition.TOP -> 1f
                TextBlockPosition.MIDDLE -> .5f
                else -> 0f
            }
            val messageTop = messageTop() - lift
            val voice = messageTop + message + messageGap
            val voiceEnd = voice + voiceHeight
            return ChatThread(
                    day = (messageTop - dayGap - day).takeIf { showsDay },
                    message = messageTop,
                    voice = voice,
                    voiceHeight = voiceHeight,
                    time = if (inRow) (voiceEnd + circles.gapEnd - lift - time) / 2f else voiceEnd + timeGap,
                    timeInRow = inRow,
                    lift = lift)
        }

        /** How much of the time's height the outer circles are raised by before it goes between them. */
        private const val LEAST_RISE = .6f
    }
}
