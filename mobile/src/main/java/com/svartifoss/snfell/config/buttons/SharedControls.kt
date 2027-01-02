package com.svartifoss.snfell.config.buttons

import android.content.Context
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.playback.PlayPauseToggleAction
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.actionKeyOf
import java.io.File

/**
 * One set of controls for both playback states, for somebody who does not want to assign the same
 * action twice.
 *
 * Both configurations stay what everything else reads, and are simply kept equal. The one that was
 * replaced is set aside in a file, whose presence is also what says that the controls are shared, so
 * turning this off gives it back.
 */
class SharedControls(private val context: Context, private val config: ActionConfig) {

    /** Makes the controls of the other state the same as those of [fromPlaying]. */
    fun share(fromPlaying: Boolean) {
        if (isOn(context)) return
        val replaced = configOf(!fromPlaying)
        // The setting it may have left this to follows the shared controls from here on.
        if (replaced.getScreenAction(CenterButton.hold()) == null) {
            replaced.saveButtonAction(CenterButton.hold(), CenterHold(context, config).unassigned())
        }
        // Nothing is replaced unless it was set aside first.
        if (!storage(!fromPlaying).saveButtons(replaced.getAllActions())) return
        val kept = configOf(fromPlaying)
        val halves = kept.getAllActions().filter { coversOneState(actionKeyOf(it.value)) }
                .map { it.key to it.value }
        if (halves.isNotEmpty()) {
            halves.forEach { (button, action) -> kept.saveButtonAction(button, toggleLike(action)) }
            kept.commit()
        }
        replaced.replaceWith(kept)
    }

    private fun toggleLike(action: PhoneAction) = PlayPauseToggleAction(context).apply {
        customTitle = action.customTitle
        customIconUri = action.customIconUri
        iconInk = action.iconInk
        followsPlayer = action.followsPlayer
        usePlayerIcon = action.usePlayerIcon
    }

    /** Gives the replaced controls back. What was changed meanwhile stays on the other state. */
    fun separate() {
        for (playing in listOf(true, false)) {
            val aside = file(context, playing)
            if (!aside.exists()) continue
            val restored = Loaded()
            if (storage(playing).loadButtons(restored)) configOf(playing).replaceWith(restored)
            aside.delete()
        }
    }

    /** Carries an edit of [edited] over to the other state while the controls are shared. */
    fun follow(edited: ButtonConfig) {
        if (!isOn(context)) return
        val playing = config.getPlayingConfig()
        (if (edited === playing) config.getStoppedConfig() else playing).replaceWith(edited)
    }

    private fun configOf(playing: Boolean) =
            if (playing) config.getPlayingConfig() else config.getStoppedConfig()

    private fun storage(playing: Boolean) = DiskButtonConfigStorage(context, suffix(playing))

    /** What a file holds, before it takes the place of anything. */
    private class Loaded : ButtonConfig {
        private val actions = LinkedHashMap<ButtonInfo, PhoneAction>()

        override fun saveButtonAction(buttonInfo: ButtonInfo, action: PhoneAction?) {
            if (action != null) actions[buttonInfo] = action
        }

        override fun getScreenAction(buttonInfo: ButtonInfo) = actions[buttonInfo]

        override fun getAllActions() = actions.entries
        override fun commit() = Unit
        override fun retransmit() = Unit
    }

    companion object {
        /** A pause alone can never start the music again, so one set of controls needs both. */
        fun coversOneState(actionKey: String): Boolean =
                actionKey == StandardActions.ACTION_PLAY || actionKey == StandardActions.ACTION_PAUSE

        fun isOn(context: Context): Boolean =
                file(context, true).exists() || file(context, false).exists()

        /** Forgets what was set aside: other controls have just been imported over both. */
        fun forget(context: Context) {
            file(context, true).delete()
            file(context, false).delete()
        }

        private fun suffix(playing: Boolean) = if (playing) "_own_playing" else "_own_stopped"

        private fun file(context: Context, playing: Boolean) =
                File(context.filesDir, "action_config${suffix(playing)}")
    }
}

/** Takes over every assignment of [other], and nothing else stays. */
internal fun ButtonConfig.replaceWith(other: ButtonConfig) {
    val wanted = other.getAllActions().map { it.key to it.value }
    getAllActions().map { it.key }.forEach { saveButtonAction(it, null) }
    wanted.forEach { (button, action) -> saveButtonAction(button, action) }
    commit()
}
