package com.svartifoss.snfell.common

import androidx.annotation.DrawableRes
import com.svartifoss.snfell.common.actions.StandardActions

/**
 * The five drawings the play and pause marks can be set in (`icons/icons_4/PLAY-A..E.svg` and
 * `PAUSE-A..E.svg`). A letter names the same *style* for both marks - A filled and rounded, B and
 * E rounded outlines (E the heavier), C a sharp outline, D filled and sharp - but the two marks are
 * chosen separately ([MiscPreferences.WEAR_PLAY_ICON], [MiscPreferences.WEAR_PAUSE_ICON]), so a
 * pair is just the same letter twice and a mixed one is allowed.
 */
enum class TransportGlyph(val preferenceValue: String) {
    A("a"),
    B("b"),
    C("c"),
    D("d"),
    E("e")
}

/** Which of the two marks is being decided. */
enum class TransportMark { PLAY, PAUSE }

/**
 * The one place that decides which glyph a face draws for play and for pause, and the drawable that
 * draws it - shared by the watch's faces and the phone's miniature of them, so the two cannot
 * disagree about what a stored value looks like.
 *
 * `"follow"` (the default, and what every unknown or missing value resolves to) means *the pair this
 * face was designed with*. It is always one style for both marks, because each turns into the other
 * under the finger ([TransportMorph]): Expressive used to put an outlined pause beside a filled play,
 * and the change between them looked like a mistake.
 *
 * The awake faces use this, and so does the icon that answers a tap in the middle of the screen
 * ([CenterTapFeedback]), which is what gives a face with no mark of its own something to choose. AOD
 * draws its own outline glyphs and is styled by `WEAR_AOD_*`.
 */
object TransportGlyphs {

    const val FOLLOW = "follow"

    /** The picker's values, in picker order: the face's own first, then each style. */
    val CHOICES: List<String> = listOf(FOLLOW) + TransportGlyph.entries.map { it.preferenceValue }

    /** The style of both marks on [face] when nothing has been chosen: outlined, but for the two
     *  layouts that were designed with a filled pair. */
    fun designed(face: String): TransportGlyph = when (face) {
        "now_playing" -> TransportGlyph.A
        "kitkat" -> TransportGlyph.D
        else -> TransportGlyph.C
    }

    /** The glyph [face] draws for [mark] given the stored [choice]. */
    fun resolve(mark: TransportMark, choice: String?, face: String): TransportGlyph =
            TransportGlyph.entries.firstOrNull { it.preferenceValue == choice }
                    ?: designed(face)

    @DrawableRes
    fun drawable(mark: TransportMark, glyph: TransportGlyph): Int = when (mark) {
        TransportMark.PLAY -> when (glyph) {
            TransportGlyph.A -> R.drawable.glyph_play_a
            TransportGlyph.B -> R.drawable.glyph_play_b
            TransportGlyph.C -> R.drawable.glyph_play_c
            TransportGlyph.D -> R.drawable.glyph_play_d
            TransportGlyph.E -> R.drawable.glyph_play_e
        }
        TransportMark.PAUSE -> when (glyph) {
            TransportGlyph.A -> R.drawable.glyph_pause_a
            TransportGlyph.B -> R.drawable.glyph_pause_b
            TransportGlyph.C -> R.drawable.glyph_pause_c
            TransportGlyph.D -> R.drawable.glyph_pause_d
            TransportGlyph.E -> R.drawable.glyph_pause_e
        }
    }

    /** [resolve] and [drawable] in one step, for the callers that only want the picture. */
    @DrawableRes
    fun drawableFor(mark: TransportMark, choice: String?, face: String): Int =
            drawable(mark, resolve(mark, choice, face))
}

/** A paired skip style applies only to real track actions, even if the user swaps sides. */
object SkipGlyphs {
    val faces = TransportRow.faces + setOf("expressive", "material")
    val choices = listOf("follow", "a", "b", "c", "d")

    @DrawableRes
    fun drawable(choice: String, next: Boolean): Int = when (choice) {
        "a" -> if (next) R.drawable.glyph_next_a else R.drawable.glyph_prev_a
        "b" -> if (next) R.drawable.glyph_next_b else R.drawable.glyph_prev_b
        "c" -> if (next) R.drawable.glyph_next_c else R.drawable.glyph_prev_c
        "d" -> if (next) R.drawable.glyph_next_d else R.drawable.glyph_prev_d
        else -> if (next) R.drawable.action_skip_next else R.drawable.action_skip_prev
    }

    fun overrideFor(choice: String, key: String?, next: Boolean): Int? {
        if (choice == TransportGlyphs.FOLLOW || choice !in choices) return null
        return when (key) {
            StandardActions.ACTION_SKIP_TO_NEXT -> drawable(choice, true)
            StandardActions.ACTION_SKIP_TO_PREV -> drawable(choice, false)
            null -> drawable(choice, next)
            else -> null
        }
    }
}
