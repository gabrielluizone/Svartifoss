package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.SeekGlyphs
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.notifications.MediaActionSemantics
import com.svartifoss.snfell.notifications.inferMediaActionSemantic
import java.text.Normalizer
import java.util.Locale

/** The buttons that move by seconds in a player's own controls. */
data class JumpButtons(
        /** Null when the player draws the button and does not say how far it goes. */
        val backSeconds: Int?,
        val forwardSeconds: Int?,
        /** They stand where other players have previous and next, which this one does not draw. */
        val insteadOfTracks: Boolean
) {
    /** The same jumps on the watch, by an amount it can draw, and by [unless] where none is known. */
    fun onWatch(unless: TrackButtonJump) = TrackButtonJump(
            SeekGlyphs.nearest(backSeconds ?: unless.backSeconds),
            SeekGlyphs.nearest(forwardSeconds ?: unless.forwardSeconds))
}

/**
 * Reads what a player puts beside play in its own controls: a change of track or a jump of some
 * seconds.
 *
 * Android's media controls ask the same thing. A session that offers to change track gets previous
 * and next there, and the places are free for two buttons of its own when it does not, which is how
 * podcast players put "back 15 seconds" and "forward 15 seconds" there. A player from before that
 * says it with the buttons of its notification.
 */
object PlayerButtons {
    /** `androidx.media3.session.EXTRAS_KEY_COMMAND_BUTTON_ICON_COMPAT`: what a button of a Media3
     *  player draws, as one of its `CommandButton.ICON_*`. */
    const val MEDIA3_ICON = "androidx.media3.session.EXTRAS_KEY_COMMAND_BUTTON_ICON_COMPAT"

    enum class Role { PREVIOUS, NEXT, BACK, FORWARD, SECONDS, PLAY, PAUSE, OTHER }

    /** One button: what it does and, for a jump that says so, by how many seconds. */
    data class Button(val role: Role, val seconds: Int? = null)

    /**
     * What a button does, from its [label], its [id] and what Media3 says it draws. [Role.SECONDS]
     * is a jump that does not say in which direction, in a language that is not known here: its
     * place among the others tells ([jumps]).
     */
    fun read(label: String, id: String = "", media3Icon: Int = 0): Button {
        MEDIA3_JUMPS[media3Icon]?.let { return it }
        val words = (wordsOf(label) + wordsOf(id)).toSet()
        // A label shows a number to somebody. In an id it can be anything, so a word has to say.
        val seconds = secondsIn(label)
                ?: secondsIn(id)?.takeIf { words.any { it in MOVES || it in BACK || it in FORWARD } }
        return when {
            words.any { it in REWIND } -> Button(Role.BACK, seconds)
            words.any { it in FORWARD } -> Button(Role.FORWARD, seconds)
            words.any { it in BACK } && (seconds != null || words.any { it in INSIDE }) ->
                Button(Role.BACK, seconds)
            else -> when (inferMediaActionSemantic(label, id)) {
                MediaActionSemantics.PREVIOUS -> Button(Role.PREVIOUS)
                MediaActionSemantics.NEXT -> Button(Role.NEXT)
                MediaActionSemantics.PLAY -> Button(Role.PLAY)
                MediaActionSemantics.PAUSE -> Button(Role.PAUSE)
                MediaActionSemantics.UNKNOWN ->
                    Button(if (seconds != null) Role.SECONDS else Role.OTHER, seconds)
                else -> Button(Role.OTHER)
            }
        }
    }

    /**
     * The two jumps among [rows], each being the buttons one source shows, in order. Null unless
     * one of them has both: a single jump says nothing about the other side.
     */
    fun jumps(vararg rows: List<Button>): JumpButtons? {
        val found = rows.mapNotNull { row ->
            val placed = placed(row)
            val back = placed.firstOrNull { it.role == Role.BACK } ?: return@mapNotNull null
            val forward = placed.firstOrNull { it.role == Role.FORWARD } ?: return@mapNotNull null
            JumpButtons(back.seconds, forward.seconds,
                    insteadOfTracks = row.none { it.role == Role.PREVIOUS || it.role == Role.NEXT })
        }
        if (found.isEmpty()) return null
        return JumpButtons(
                found.firstNotNullOfOrNull { it.backSeconds },
                found.firstNotNullOfOrNull { it.forwardSeconds },
                found.any { it.insteadOfTracks })
    }

    /** The player supplies one current play/pause mark. All three assignments can mirror
     *  that mark while retaining their own media key. Track actions remain directional. */
    fun iconTargets(key: String): Set<String> =
            if (key in playKeys) playKeys else setOf(key)

    private val playKeys = setOf(StandardActions.ACTION_PLAY, StandardActions.ACTION_PAUSE,
            StandardActions.ACTION_PLAY_PAUSE)

    /** Match artwork only to the action the watch will actually run. A forced track change
     *  must never wear a seek arrow, nor a ten-second jump a thirty-second label. */
    fun iconActions(row: List<Button>, jump: TrackButtonJump?, playing: Boolean): List<String?> =
            placed(row).map { button ->
                when (button.role) {
                    Role.PLAY -> StandardActions.ACTION_PLAY.takeUnless { playing }
                    Role.PAUSE -> StandardActions.ACTION_PAUSE.takeIf { playing }
                    Role.PREVIOUS -> StandardActions.ACTION_SKIP_TO_PREV.takeIf { jump == null }
                    Role.NEXT -> StandardActions.ACTION_SKIP_TO_NEXT.takeIf { jump == null }
                    Role.BACK -> StandardActions.ACTION_SKIP_TO_PREV.takeIf {
                        jump != null && (button.seconds == null || button.seconds == jump.backSeconds)
                    }
                    Role.FORWARD -> StandardActions.ACTION_SKIP_TO_NEXT.takeIf {
                        jump != null && (button.seconds == null || button.seconds == jump.forwardSeconds)
                    }
                    else -> null
                }
            }

    /** Back is on the left of forward in every player, so two jumps without a direction have one. */
    private fun placed(row: List<Button>): List<Button> {
        val undecided = row.filter { it.role == Role.SECONDS }
        val hasBack = row.any { it.role == Role.BACK }
        val hasForward = row.any { it.role == Role.FORWARD }
        val roles = when {
            undecided.size == 2 && !hasBack && !hasForward -> listOf(Role.BACK, Role.FORWARD)
            undecided.size == 1 && hasBack != hasForward ->
                listOf(if (hasBack) Role.FORWARD else Role.BACK)
            else -> return row
        }
        val given = roles.iterator()
        return row.map { if (it.role == Role.SECONDS) it.copy(role = given.next()) else it }
    }

    /** "15" in "Voltar 15 segundos" and "SEEK_15_BACK". Not the 1.5x of a speed button or the
     *  30 min of a sleep timer. */
    private fun secondsIn(text: String): Int? = NUMBER.findAll(text)
            .map { match -> match.value.fold(0) { sum, digit -> sum * 10 + Character.digit(digit, 10) } }
            .firstOrNull { it in 5..90 }

    /** `jumpBack`, `SKIP_BACK` and "Skip back" are the same words. */
    private fun wordsOf(text: String): List<String> = Normalizer
            .normalize(text.replace(CAMEL_CASE, "$1 $2").lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(ACCENTS, "")
            .split(NOT_A_LETTER)
            .filter(String::isNotEmpty)

    private val CAMEL_CASE = Regex("(\\p{Ll})(\\p{Lu})")
    private val ACCENTS = Regex("\\p{M}+")
    private val NOT_A_LETTER = Regex("\\P{L}+")
    private val NUMBER = Regex("(?<![\\p{Nd}.,:])\\p{Nd}{1,2}(?![\\p{Nd}.,:%]|\\s?(?:[x×]|min))",
            RegexOption.IGNORE_CASE)

    /** Words for moving inside what plays, and "skip", which some players use for the track. */
    private val INSIDE = setOf("jump", "seek", "fast", "second", "seconds", "sec", "secs")
    private val MOVES = INSIDE + "skip"

    private val REWIND = setOf("rewind", "rew", "retroceder", "zuruckspulen")

    /** Without a number or one of the words above, these are as likely to mean the previous track,
     *  and a song whose previous button jumps ten seconds is a broken button. */
    private val BACK = setOf("back", "backward", "backwards", "replay", "voltar", "atras", "zuruck",
            "reculer", "indietro")

    /** Taken at their word: a jump ahead only counts beside a jump back. */
    private val FORWARD = setOf("forward", "forwards", "fwd", "ffwd", "ahead", "avancar", "adelantar",
            "avanzar", "vorspulen", "avancer")

    private val MEDIA3_JUMPS = mapOf(
            0xe042 to Button(Role.BACK),
            0xe05b to Button(Role.BACK, 5),
            0xe059 to Button(Role.BACK, 10),
            0xfe059 to Button(Role.BACK, 15),
            0xe05a to Button(Role.BACK, 30),
            0xe020 to Button(Role.BACK),
            0xf6f4 to Button(Role.FORWARD),
            0xe058 to Button(Role.FORWARD, 5),
            0xe056 to Button(Role.FORWARD, 10),
            0xfe056 to Button(Role.FORWARD, 15),
            0xe057 to Button(Role.FORWARD, 30),
            0xe01f to Button(Role.FORWARD))
}
