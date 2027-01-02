package com.svartifoss.snfell.config.buttons

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.actions.NullAction
import com.svartifoss.snfell.actions.OpenFacePickerAction
import com.svartifoss.snfell.actions.OpenPlaylistAction
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.playback.LikeAction
import com.svartifoss.snfell.actions.playback.RestartTrackAction
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.actionKeyOf

/**
 * What holding the centre of the player does.
 *
 * It is an assignment of each playback state, like every other gesture. It used to be one setting
 * with five values, and controls that were never given an action still do what that setting says, so
 * nobody finds the gesture changed.
 */
class CenterHold(private val context: Context, private val config: ActionConfig) {

    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)

    /** The stored setting, null where there is none. See [CenterLongPressAction]. */
    var setting: String?
        get() = preferences.getString(KEY, null)
        set(value) = preferences.edit { if (value == null) remove(KEY) else putString(KEY, value) }

    /** What [controls] do. "No action" is an action here too. */
    fun of(controls: ButtonConfig): PhoneAction =
            controls.getScreenAction(CenterButton.hold()) ?: unassigned()

    fun unassigned(): PhoneAction = when (CenterLongPressAction.resolve(setting)) {
        CenterLongPressAction.FACES -> OpenFacePickerAction(context)
        CenterLongPressAction.QUEUE -> OpenPlaylistAction(context)
        CenterLongPressAction.RESTART -> RestartTrackAction(context)
        CenterLongPressAction.LIKE -> LikeAction(context)
        CenterLongPressAction.NONE -> NullAction(context)
    }

    /** Gives [action] to both playback states, for a place that does not tell them apart. */
    fun assign(action: PhoneAction) {
        for (controls in listOf(config.getPlayingConfig(), config.getStoppedConfig())) {
            controls.saveButtonAction(CenterButton.hold(), action)
            controls.commit()
        }
        tellOlderWatch()
    }

    /** After an edit of the controls: a watch app from before this reads only the setting. */
    fun tellOlderWatch() {
        val said = CenterLongPressAction.settingFor(
                actionKeyOf(of(config.getPlayingConfig())), actionKeyOf(of(config.getStoppedConfig())))
                ?: return
        if (CenterLongPressAction.resolve(said) != CenterLongPressAction.resolve(setting)) setting = said
    }

    private companion object {
        val KEY = MiscPreferences.WEAR_CENTER_LONG_PRESS.key
    }
}
