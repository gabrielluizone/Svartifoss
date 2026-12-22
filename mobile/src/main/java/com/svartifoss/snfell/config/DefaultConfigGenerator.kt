package com.svartifoss.snfell.config

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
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
import com.svartifoss.snfell.actions.appplay.AppPlayAction
import com.svartifoss.snfell.actions.playback.PauseAction
import com.svartifoss.snfell.actions.playback.PlayAction
import com.svartifoss.snfell.actions.playback.ReverseThirtySecondsAction
import com.svartifoss.snfell.actions.playback.SkipThirtySecondsAction
import com.svartifoss.snfell.actions.playback.SkipToNextAction
import com.svartifoss.snfell.actions.playback.SkipToPrevAction
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.music.MediaBrowserSearch
import com.svartifoss.snfell.music.StreamingService
import com.svartifoss.snfell.proto.WatchInfo
import timber.log.Timber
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
    private val players: List<ComponentName> by lazy(LazyThreadSafetyMode.NONE, ::installedPlayers)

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
    }

    /** The media button receiver of each player on this phone, best first. */
    private fun installedPlayers(): List<ComponentName> = try {
        val packageManager = context.packageManager
        val receivers = packageManager
                .queryBroadcastReceivers(Intent(Intent.ACTION_MEDIA_BUTTON), 0)
                .map { it.activityInfo }
                .distinctBy { it.packageName }
        val launchable = packageManager
                .queryIntentActivities(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .mapTo(HashSet()) { it.activityInfo.packageName }
        val publishers = MediaBrowserSearch.browserServiceActions().flatMapTo(HashSet()) { action ->
            packageManager.queryIntentServices(Intent(action), 0).map { it.serviceInfo.packageName }
        }

        val receiverByPackage = receivers.associateBy { it.packageName }
        DefaultPlayers.rank(receivers.map { receiver ->
            PlayerCandidate(
                    packageName = receiver.packageName,
                    preinstalled = receiver.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                    launchable = receiver.packageName in launchable,
                    category = categoryOf(receiver.applicationInfo),
                    publishesLibrary = receiver.packageName in publishers)
        }).map { ComponentName(it.packageName, receiverByPackage.getValue(it.packageName).name) }
    } catch (e: RuntimeException) {
        // The package manager throws when a reply does not fit a binder transaction. A phone whose
        // players could not be read still gets every other default.
        Timber.w(e, "Could not list the music players for the default controls")
        emptyList()
    }

    private fun categoryOf(app: ApplicationInfo): PlayerCategory {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return PlayerCategory.UNDECLARED
        return when (app.category) {
            ApplicationInfo.CATEGORY_AUDIO -> PlayerCategory.AUDIO
            ApplicationInfo.CATEGORY_UNDEFINED -> PlayerCategory.UNDECLARED
            else -> PlayerCategory.OTHER
        }
    }

    private companion object {
        /** Enough for the players people use, short enough that search stays in reach. */
        const val MAX_MENU_PLAYERS = 4
    }
}
