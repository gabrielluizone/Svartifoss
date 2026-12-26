package com.svartifoss.snfell.config

import android.content.ComponentName
import android.content.Context
import com.svartifoss.snfell.actions.OpenLyricsAction
import com.svartifoss.snfell.actions.OpenMenuAction
import com.svartifoss.snfell.actions.OpenPlaylistAction
import com.svartifoss.snfell.actions.OpenPlaylistShortcutsAction
import com.svartifoss.snfell.actions.OpenProgressScreenAction
import com.svartifoss.snfell.actions.OpenQuickActionsPanelAction
import com.svartifoss.snfell.actions.OpenVolumeScreenAction
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.PlayLikedSongsAction
import com.svartifoss.snfell.actions.SearchAction
import com.svartifoss.snfell.actions.SwitchPlayerAction
import com.svartifoss.snfell.actions.appplay.AppPlayAction
import com.svartifoss.snfell.actions.playback.PauseAction
import com.svartifoss.snfell.actions.playback.PlayAction
import com.svartifoss.snfell.actions.playback.RestartTrackAction
import com.svartifoss.snfell.actions.playback.ReverseThirtySecondsAction
import com.svartifoss.snfell.actions.playback.SkipThirtySecondsAction
import com.svartifoss.snfell.actions.playback.SkipToNextAction
import com.svartifoss.snfell.actions.playback.SkipToPrevAction
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.music.StreamingService
import com.svartifoss.snfell.proto.WatchInfo
import javax.inject.Inject

/**
 * Builds the controls and the actions menu a new install starts with, for this phone and this watch.
 *
 * The decisions are in [DefaultControls] (what each control does) and [DefaultPlayers] (which apps
 * count as music players). This is the half that needs Android: it asks the package manager what is
 * installed and creates the actions.
 */
class DefaultConfigGenerator @Inject constructor(private val context: Context) {

    /** Asked once per instance: it is three package manager queries, and nothing is installed
     *  between writing the row of buttons and writing the menu. */
    private val players: List<ComponentName> by lazy(LazyThreadSafetyMode.NONE) {
        InstalledPlayers.list(context)
    }

    /** Everything on the watch's screen, for one of the two playback states. */
    fun screenButtons(playing: Boolean): Map<ButtonInfo, PhoneAction> {
        val buttons = LinkedHashMap<ButtonInfo, PhoneAction>()
        DefaultControls.screen(playing).mapValuesTo(buttons) { create(it.value) }
        if (playing || players.isEmpty()) {
            DefaultControls.miniButtons().mapValuesTo(buttons) { create(it.value) }
        } else {
            // Filled in order, so the row stays centred when the phone has fewer than three.
            ScreenButtons.ALL_SLOTS.zip(players).forEach { (slot, player) ->
                buttons[ButtonInfo(false, slot, GESTURE_SINGLE_TAP)] = AppPlayAction(context, player)
            }
        }
        return buttons
    }

    /** The buttons [watch] says it has. Empty for a watch with none to spare. */
    fun hardwareButtons(playing: Boolean, watch: WatchInfo): Map<ButtonInfo, PhoneAction> =
            DefaultControls.hardware(
                    playing, watch.buttonsList.filter { it.hasCode() }.map { it.code })
                    .mapValues { create(it.value) }

    /** The watch's actions menu: the phone's players, then the ways to start something in them. */
    fun actionMenu(): List<PhoneAction> = buildList {
        players.take(MAX_MENU_PLAYERS).forEach { add(AppPlayAction(context, it)) }
        add(OpenPlaylistShortcutsAction(context))
        add(SearchAction(context))
        add(SwitchPlayerAction(context))
        if (players.any { it.packageName == StreamingService.YOUTUBE_MUSIC.packageName }) {
            add(PlayLikedSongsAction(context))
        }
    }

    private fun create(action: DefaultAction): PhoneAction = when (action) {
        DefaultAction.PREVIOUS_TRACK -> SkipToPrevAction(context)
        DefaultAction.NEXT_TRACK -> SkipToNextAction(context)
        DefaultAction.BACK_10_SECONDS ->
            ReverseThirtySecondsAction(context).apply { secondsToReverse = 10 }
        DefaultAction.FORWARD_10_SECONDS ->
            SkipThirtySecondsAction(context).apply { secondsToSkip = 10 }
        DefaultAction.PLAY -> PlayAction(context)
        DefaultAction.PAUSE -> PauseAction(context)
        DefaultAction.QUEUE -> OpenPlaylistAction(context)
        DefaultAction.LYRICS -> OpenLyricsAction(context)
        DefaultAction.QUICK_PANEL -> OpenQuickActionsPanelAction(context)
        DefaultAction.ACTIONS_MENU -> OpenMenuAction(context)
        DefaultAction.VOLUME_SCREEN -> OpenVolumeScreenAction(context)
        DefaultAction.PROGRESS_SCREEN -> OpenProgressScreenAction(context)
        DefaultAction.RESTART_TRACK -> RestartTrackAction(context)
    }

    private companion object {
        /** Enough for the players people use, short enough that search stays in reach. */
        const val MAX_MENU_PLAYERS = 4
    }
}
