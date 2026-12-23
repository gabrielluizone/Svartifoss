package com.svartifoss.snfell.actions

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.PersistableBundle
import androidx.appcompat.content.res.AppCompatResources
import com.svartifoss.snfell.R
import com.svartifoss.snfell.music.MusicService
import javax.inject.Inject

/**
 * Lists the players open on the phone, so the watch can control one that is not the one playing -
 * the paused podcast behind the music. See [com.svartifoss.snfell.music.PlayerChoice].
 */
class SwitchPlayerAction : SelectableAction {
    constructor(context: Context) : super(context)
    constructor(context: Context, bundle: PersistableBundle) : super(context, bundle)

    override fun retrieveTitle(): String = context.getString(R.string.action_switch_player)
    override val defaultIcon: Drawable
        get() = AppCompatResources.getDrawable(
                context, com.svartifoss.snfell.common.R.drawable.action_switch_player)!!

    class Handler @Inject constructor(private val service: MusicService) : ActionHandler<SwitchPlayerAction> {
        override suspend fun handleAction(action: SwitchPlayerAction) {
            service.sendOpenPlayersToWatch()
        }
    }
}
