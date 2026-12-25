package com.svartifoss.snfell.watch.input

import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.proto.WatchActions

/** The action a gesture has in one of the two playback states, as the phone sent it. */
internal data class PinchAssignment(
        val actionKey: String,
        val remoteUri: String?,
        val title: String?,
        val volumeStep: Float,
        /** See `ButtonAction.followsPlayer`. */
        val followsPlayer: Boolean = true
) {
    /**
     * Whether pinching on runs it again. Only for what people do several times in a row: a stray
     * movement after "play or pause" must not undo it.
     */
    val repeatable: Boolean
        get() = remoteUri == null && actionKey in REPEATABLE

    /** The seconds this moves by instead of changing track, for what plays now. */
    fun jumpSeconds(trackButtons: TrackButtonJump?): Int? =
            if (followsPlayer) trackButtons?.secondsFor(actionKey) else null

    companion object {
        /** "None" on the phone. It is stored like any other action, and there is nothing to run. */
        private const val NONE = "com.svartifoss.snfell.actions.NullAction"

        private val REPEATABLE = setOf(
                StandardActions.ACTION_SKIP_TO_NEXT,
                StandardActions.ACTION_SKIP_TO_PREV,
                StandardActions.ACTION_SKIP_30_SECONDS,
                StandardActions.ACTION_REVERSE_30_SECONDS,
                StandardActions.ACTION_VOLUME_UP,
                StandardActions.ACTION_VOLUME_DOWN)

        fun from(config: WatchActions, button: ButtonInfo): PinchAssignment? {
            val entry = config.actionsList
                    .firstOrNull { ButtonInfo(it) == button } ?: return null
            if (entry.actionKey.isBlank() || entry.actionKey == NONE) return null
            return PinchAssignment(
                    entry.actionKey,
                    entry.remoteUri.takeIf(String::isNotBlank),
                    entry.actionTitle.takeIf(String::isNotBlank),
                    config.volumeStep,
                    entry.followsPlayer)
        }
    }
}

/**
 * What a pinch does when the player is not in front to run it.
 *
 * The player runs an action through its view model, which also draws the result and opens the
 * screens. Here there may be no screen of the app at all, and Android does not let an app open
 * one over whatever the wearer is looking at.
 */
internal sealed interface PinchCommand {
    /** The phone runs it from its own configuration, like any other control. */
    data object AskPhone : PinchCommand

    /** The phone has nothing to run for these two; the watch sends the new level itself. */
    data class ChangeVolume(val by: Float) : PinchCommand

    /** Previous or next while they move inside what plays. The phone would change the track. */
    data class Jump(val seconds: Int) : PinchCommand

    data class PlayShortcut(val uri: String, val title: String?) : PinchCommand

    data object OpenPhoneAudioOutput : PinchCommand

    /** It opens or closes a screen on the watch. */
    data object OnlyInPlayer : PinchCommand

    companion object {
        fun of(assignment: PinchAssignment, trackButtons: TrackButtonJump? = null): PinchCommand {
            if (assignment.remoteUri != null) {
                return PlayShortcut(assignment.remoteUri, assignment.title)
            }
            assignment.jumpSeconds(trackButtons)?.let { return Jump(it) }
            return when (assignment.actionKey) {
                StandardActions.ACTION_VOLUME_UP -> ChangeVolume(assignment.volumeStep)
                StandardActions.ACTION_VOLUME_DOWN -> ChangeVolume(-assignment.volumeStep)
                StandardActions.ACTION_OPEN_PHONE_AUDIO_OUTPUT -> OpenPhoneAudioOutput
                StandardActions.ACTION_OPEN_MENU,
                StandardActions.ACTION_OPEN_QUICK_ACTIONS_PANEL,
                StandardActions.ACTION_SEARCH,
                StandardActions.ACTION_OPEN_LYRICS,
                StandardActions.ACTION_OPEN_PLAYLIST_MENU,
                StandardActions.ACTION_OPEN_STREAMING_SHORTCUTS,
                StandardActions.ACTION_OPEN_VOLUME_SCREEN,
                StandardActions.ACTION_OPEN_PROGRESS_SCREEN,
                StandardActions.ACTION_OPEN_FACE_PICKER,
                StandardActions.ACTION_SWITCH_PLAYER,
                StandardActions.ACTION_CLOSE_WATCH_APP -> OnlyInPlayer
                else -> AskPhone
            }
        }
    }
}
