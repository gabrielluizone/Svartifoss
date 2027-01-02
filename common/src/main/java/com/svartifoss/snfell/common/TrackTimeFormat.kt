package com.svartifoss.snfell.common

import java.util.Locale

/**
 * How a position or a length is written wherever the player shows track time.
 *
 * `m:ss` under an hour and `h:mm:ss` from the first hour on, so a four-hour podcast reads
 * `4:00:00` rather than `240:00`. The minutes field used to just keep counting: every surface
 * carried a copy of `"%d:%02d"` - the watch's two track-time lines, its progress screen, the quick
 * panel's seek block, the phone's player dialog and the Watch tab's miniature - and none of them
 * knew an hour existed. The copies had also drifted (some clamped a negative reading and some
 * printed `0:-1`, one pinned its digits to `Locale.US` while the rest followed the device), so they
 * now share this one, for the reason `FaceGeometry` and `PaletteTransforms` live in `common`: the
 * miniature on the phone must not be able to disagree with the wrist about what a position looks
 * like.
 *
 * The hour is not zero-padded, as the minute is not: `1:03:10`, never `01:03:10`. That is how the
 * music and video apps that feed this one write it, and a padded first field would cost a character
 * of a line that already has to fit a 192 dp round display next to its own total
 * (`1:03:10 / 4:00:00`).
 */
object TrackTimeFormat {

    /**
     * [timeMs] as `m:ss`, or `h:mm:ss` once it reaches an hour. Never negative: a position
     * extrapolated just before the sample that corrects it can briefly land under zero, and
     * `0:-1` reads as a bug rather than as rounding.
     *
     * @param locale only decides the digits (some locales have their own); the layout is the same
     *   everywhere. Callers keep the locale they always used - the progress screen's is fixed.
     */
    fun format(timeMs: Long, locale: Locale = Locale.getDefault()): String {
        val totalSeconds = (timeMs / 1000L).coerceAtLeast(0L)
        val seconds = totalSeconds % 60
        val minutes = (totalSeconds / 60) % 60
        val hours = totalSeconds / 3600
        return if (hours > 0) {
            String.format(locale, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(locale, "%d:%02d", minutes, seconds)
        }
    }

    /** The sign before a time that counts down. A real minus, the width of a digit, not a hyphen. */
    const val MINUS: String = "\u2212"

    /**
     * The ways a face can write its track time - what [MiscPreferences.WEAR_TRACK_TIME_COUNT]
     * stores, and, apart from [DESIGN], what a face is drawn with when nobody chose.
     *
     * One choice for every face rather than one per kind of face: how somebody reads a time is
     * theirs, not the theme's, so the drawn layouts, the Compose faces, the two View faces and the
     * phone's miniature all read the same key and write it through [readout].
     */
    enum class Count(
            val preferenceValue: String,
            /** Up with the song, down to its end, or null for the face's own way. */
            val countsUp: Boolean?,
            /** Whether the length follows the position, as in `2:00 / 3:00`. */
            val withLength: Boolean = false,
            /** Whether time left carries [MINUS], as in `−1:00`, or reads `1:00`. */
            val signed: Boolean = true
    ) {
        DESIGN("design", null),
        ELAPSED("elapsed", true),
        REMAINING("remaining", false),
        ELAPSED_WITH_LENGTH("elapsed_total", true, withLength = true),
        REMAINING_UNSIGNED("remaining_unsigned", false, signed = false);

        companion object {
            /** An unknown or missing value is the face's own way, which is also the default. */
            fun fromPreference(value: String?): Count =
                    values().firstOrNull { it.preferenceValue == value } ?: DESIGN
        }
    }

    /** What [MiscPreferences.WEAR_TRACK_TIME_COUNT] asks for: up, down, or null for the drawing's way. */
    fun countsUp(choice: String?): Boolean? = Count.fromPreference(choice).countsUp

    /**
     * The track time as [chosen] asks for it, or as the face was [drawn] where nobody chose.
     *
     * Time left needs a length, so on a stream or before the length is known a choice that counts
     * down shows the position instead, and one that adds the length shows the position alone: a
     * `−0:00` or a `/ 0:00` would read as a bug. A face's own way is written exactly as it always
     * was, so [Count.DESIGN] changes nothing on any face.
     *
     * @param drawn the face's own way: [Count.ELAPSED_WITH_LENGTH] for the `1:23 / 3:45` faces,
     *   [Count.ELAPSED] for those that write the position alone, [Count.REMAINING] for a drawing
     *   that counts down. [Count.DESIGN] there means the same as [Count.ELAPSED].
     */
    fun readout(
            chosen: Count,
            positionMs: Long,
            durationMs: Long,
            drawn: Count,
            locale: Locale = Locale.getDefault()
    ): String {
        val shown = if (chosen == Count.DESIGN) drawn else chosen
        val known = durationMs > 0L
        return when {
            shown.withLength && (known || chosen == Count.DESIGN) ->
                format(positionMs, locale) + BEFORE_LENGTH + format(durationMs, locale)
            shown.countsUp == false && known ->
                (if (shown.signed) MINUS else "") +
                        format((durationMs - positionMs).coerceAtLeast(0L), locale)
            else -> format(positionMs, locale)
        }
    }

    private const val BEFORE_LENGTH = " / "

    /** [readout] without the length after it, for a place too narrow for both. */
    fun withoutLength(readout: String): String = readout.substringBefore(BEFORE_LENGTH)
}
