package com.svartifoss.snfell.view.buttonconfig

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.WatchInfoProvider
import com.svartifoss.snfell.config.buttons.ButtonConfig
import com.svartifoss.snfell.config.buttons.CenterHold
import com.svartifoss.snfell.config.buttons.SharedControls
import com.svartifoss.snfell.di.LocalActivityConfig
import javax.inject.Inject
import javax.inject.Named

class ButtonConfigViewModel @Inject constructor(@Named(ARG_DISPLAY_PLAYBACK_ACTIONS) setsPlaybackActions: Boolean,
                                                val watchInfoProvider: WatchInfoProvider,
                                                @LocalActivityConfig val buttonConfigProvider: ActionConfig) : ViewModel() {

    val buttonConfig = MutableLiveData<ButtonConfig>()

    init {
        val config = if (setsPlaybackActions) {
            buttonConfigProvider.getPlayingConfig()
        } else {
            buttonConfigProvider.getStoppedConfig()
        }

        buttonConfig.value = config
    }

    fun commitConfig(context: Context) {
        buttonConfig.value?.let {
            it.commit()
            SharedControls(context, buttonConfigProvider).follow(it)
            CenterHold(context, buttonConfigProvider).tellOlderWatch()
        }
        refresh()
    }

    /** Draws the assignments again after something else changed them. */
    fun refresh() {
        buttonConfig.value = buttonConfig.value
    }

    companion object {
        const val ARG_DISPLAY_PLAYBACK_ACTIONS = "DisplayPlaybackActions"
    }
}
