package com.svartifoss.snfell.watch.view

import android.app.Application
import android.graphics.Bitmap
import android.os.SystemClock
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PlaybackPositionEstimate
import com.svartifoss.snfell.common.PlaybackSpeeds
import com.svartifoss.snfell.common.PlayerIconBitmaps
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.SleepTimerPolicy
import com.svartifoss.snfell.common.TransportRefusal
import com.svartifoss.snfell.common.VolumeLevels
import com.svartifoss.snfell.watch.communication.SleepTimerReading
import com.svartifoss.snfell.common.logging.logSummary
import com.svartifoss.snfell.watch.view.lyrics.LyricsFeed
import com.svartifoss.snfell.watch.view.metadata.MetadataFeed
import com.svartifoss.snfell.watch.view.lyrics.LyricsUiState
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.buttonconfig.SpecialButtonCodes
import com.svartifoss.snfell.proto.LikeState
import com.svartifoss.snfell.watch.config.LikeButtonIcon
import com.svartifoss.snfell.watch.config.LikeLook
import com.svartifoss.snfell.watch.config.LikeStatus
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.proto.ShortcutPlayMode
import com.svartifoss.snfell.proto.TrackMetadata
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.communication.ShortcutPlayRequest
import com.svartifoss.snfell.watch.communication.WatchInfoSender
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.config.WatchActionConfigProvider
import com.svartifoss.snfell.watch.config.WatchActionMenuProvider
import com.svartifoss.snfell.watch.config.playerIconsWhile
import com.svartifoss.snfell.watch.model.Notification
import com.svartifoss.snfell.watch.util.launchWithErrorHandling
import com.svartifoss.snfell.watch.view.shortcut.ShortcutDetailUi
import com.svartifoss.snfell.watch.view.shortcut.ShortcutScreenPolicy
import com.svartifoss.snfell.watch.view.shortcut.toShortcutDetail
import com.matejdro.wearutils.lifecycle.Resource
import com.matejdro.wearutils.lifecycle.SingleLiveEvent
import com.matejdro.wearutils.preferences.definition.Preferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Where playback is, for whoever draws the progress and the time.
 *
 * [live] is a stream with no length: there is no progress to draw and no total to write, and the
 * time line says so instead of going blank (see `LiveStreamTracker` on the phone for how it is
 * decided).
 */
data class PlaybackPosition(
        val positionMs: Long,
        val durationMs: Long,
        val seekable: Boolean,
        val live: Boolean = false)

private const val POSITION_TICK_INTERVAL_MS = 500L

/** See [MusicViewModel.expirePrediction]. */
private const val PREDICTION_MAX_MS = 5_000L

private val NOTHING_TO_LIKE: MusicState = MusicState.newBuilder()
        .setPlaying(false)
        .setLikeState(LikeState.LIKE_UNAVAILABLE)
        .build()

/** How long the app may sit on the idle "Nothing playing" screen before it closes itself
 *  (when [MiscPreferences.WEAR_CLOSE_ON_IDLE] is on). */
private const val IDLE_CLOSE_SECONDS = 60

@HiltViewModel
class MusicViewModel @Inject constructor(
        private val application: Application,
        private val phoneConnection: PhoneConnection
) : ViewModel() {

    private val playbackConfig = WatchActionConfigProvider(application, viewModelScope, phoneConnection.rawPlaybackConfig)
    private val stoppedConfig = WatchActionConfigProvider(application, viewModelScope, phoneConnection.rawStoppedConfig)

    private val handler = Handler(Looper.getMainLooper())
    private var closeDeadline = Long.MAX_VALUE

    val currentButtonConfig = MediatorLiveData<WatchActionConfigProvider>()
    // The two configs finish loading independently, even when only one is on screen.
    data class MiniButtonCounts(val playing: Int, val paused: Int)

    val miniButtonCounts: LiveData<MiniButtonCounts> = MediatorLiveData<MiniButtonCounts>().apply {
        fun count(config: WatchActionConfigProvider) = ScreenButtons.ALL_SLOTS.count { slot ->
            config.isActionActive(ButtonInfo(false, slot, GESTURE_SINGLE_TAP)) ||
                    config.isActionActive(ButtonInfo(false, slot, GESTURE_LONG_TAP))
        }
        fun refresh() {
            val counts = MiniButtonCounts(count(playbackConfig), count(stoppedConfig))
            if (counts != value) value = counts
        }
        addSource(playbackConfig.updateListener) { refresh() }
        addSource(stoppedConfig.updateListener) { refresh() }
    }
    val musicState = MediatorLiveData<Resource<MusicState>>()
    // A second LiveData would keep the entire queue of bitmaps after the connection evicts it.
    val customList: LiveData<CustomListWithBitmaps?> = phoneConnection.customList
    /** The lists that open the menu when they arrive. */
    val menuList: LiveData<CustomListWithBitmaps?> = phoneConnection.menuList
    val actionsMenuConfig = WatchActionMenuProvider(application, viewModelScope, phoneConnection.rawActionMenuConfig)
    val preferences = PreferencesBus as LiveData<SharedPreferences>

    /**
     * Phone notifications to pop up, once each, for *this* Activity.
     *
     * Owned here rather than by [PhoneConnection] because the ViewModel dies with the screen while
     * that connection does not - see the note on `PhoneConnection.notification`. Replays are
     * dropped by [Notification.time], so an Activity recreated after one arrived does not show it
     * a second time, which is the guarantee SingleLiveEvent used to provide.
     */
    val notification = SingleLiveEvent<Notification>()

    private var lastForwardedNotificationTime: Long? = null
    private val notificationRelay = Observer<Notification?> { incoming ->
        if (incoming != null && incoming.time != lastForwardedNotificationTime) {
            lastForwardedNotificationTime = incoming.time
            notification.value = incoming
        }
    }

    /**
     * A skip or seek the playing app refused, for this screen to say so once - see
     * [TransportRefusal]. Relayed like [notification], and for the same reason.
     */
    val actionRefused = SingleLiveEvent<TransportRefusal>()
    private var lastRefusalAt = 0L
    private val refusalRelay = Observer<PhoneConnection.RefusedAction?> { incoming ->
        if (incoming == null || incoming.atRealtimeMs == lastRefusalAt) return@Observer
        lastRefusalAt = incoming.atRealtimeMs
        // A refused skip is the case the transition hold was guessing about: what it holds is the
        // truth now, so it is shown at once instead of when the hold's ceiling runs out.
        if (incoming.refusal == TransportRefusal.SKIP_NEXT ||
                incoming.refusal == TransportRefusal.SKIP_PREVIOUS) endTrackChangeHold(applyHeld = true)
        if (incoming.refusal == TransportRefusal.LIKE) {
            likeStatus.refused()
            publishLike.run()
        }
        actionRefused.value = incoming.refusal
    }

    val volume get() = phoneConnection.volume
    val volumeLevels get() = phoneConnection.volumeLevels
    val playbackPosition = MutableLiveData<PlaybackPosition>()
    private var latestMusicState: MusicState? = null
    private var continuousTickingEnabled = true
    private val positionTickRunnable = Runnable { tickPlaybackPosition() }

    /**
     * In ambient mode the screen should repaint as little as possible, so the 500ms ticker is
     * paused entirely.
     *
     * It was written for this and then never called, so the ticker kept running with the wrist
     * down: 120 position updates a minute, each one pushing new face state and recomposing the
     * ambient face, on a panel the system physically redraws about **once** in that minute. All of
     * it invisible, all of it billed to the battery.
     *
     * The original note said the position "isn't even shown there", which was true when only the
     * classic AOD existed. It is not any more - ambient progress, the ambient track time and the
     * Verse face's ambient lyric line all read it - so the position is refreshed once per ambient
     * update instead (see [refreshPositionOnce]), which is the platform's own cadence and costs no
     * extra wakeups.
     */
    fun setContinuousPositionTicking(enabled: Boolean) {
        if (continuousTickingEnabled == enabled) return
        continuousTickingEnabled = enabled
        if (!enabled) {
            handler.removeCallbacks(positionTickRunnable)
        } else if (latestMusicState?.playing == true) {
            tickPlaybackPosition()
        }
    }

    val popupVolumeBar = SingleLiveEvent<Unit>()
    val closeActionsMenu = SingleLiveEvent<Unit>()
    val openActionsMenu = SingleLiveEvent<Unit>()
    val openQuickActionsPanel = SingleLiveEvent<Unit>()
    val openPlaybackQueueScreen = SingleLiveEvent<Unit>()
    val openStreamingShortcutsMenu = SingleLiveEvent<Unit>()
    /** Opens the menu on the players open on the phone; the menu asks the phone for them. */
    val openPlayersMenu = SingleLiveEvent<Unit>()
    /** A streaming shortcut picked from the quick panel's rows, to open on its own screen - see
     *  [executeActionFromMenu]. */
    val openShortcutScreen = SingleLiveEvent<ShortcutDetailUi>()
    val openVoiceSearch = SingleLiveEvent<Unit>()

    /** Opens the synced-lyrics screen. Purely local - nothing is asked of the phone until that
     *  screen itself requests the lyric text. */
    val openLyricsScreen = SingleLiveEvent<Unit>()

    /** Opens the dedicated volume/progress screens - fully local, like [openLyricsScreen]: both
     *  read what they need from the MusicState PhoneConnection already holds. */
    val openVolumeScreen = SingleLiveEvent<Unit>()
    val openProgressScreen = SingleLiveEvent<Unit>()
    val openFacePicker = SingleLiveEvent<Unit>()

    /** Opens the phone's audio-output switcher on the phone - see `communication.PhoneAudioOutput`. */
    val openPhoneAudioOutput = SingleLiveEvent<Unit>()

    /**
     * Lyrics for the current track, for the Verse face.
     *
     * Off until [setLyricsEnabled] turns it on, which the host does only while that face is the
     * selected one: the lookup is a network call on the phone, and nobody who has not chosen a
     * lyrics surface should be paying for one on every track change.
     */
    private val lyricsFeed = LyricsFeed(phoneConnection, viewModelScope)
    val lyricsState: LiveData<LyricsUiState> = lyricsFeed.state

    fun setLyricsEnabled(enabled: Boolean) = lyricsFeed.setEnabled(enabled)

    /**
     * The playing track's full metadata, for the Metadata face.
     *
     * Off until [setMetadataEnabled] turns it on, which the host does only while that face is
     * selected - answering it costs the phone a file read, and an online lookup on top when the
     * user has switched that on. Same gating, and same reasoning, as [lyricsFeed].
     */
    private val metadataFeed = MetadataFeed(phoneConnection, viewModelScope)
    val trackMetadata: LiveData<TrackMetadata?> = metadataFeed.state

    fun setMetadataEnabled(enabled: Boolean) = metadataFeed.setEnabled(enabled)
    val closeApp = SingleLiveEvent<Unit>()

    /**
     * The cover for the now-playing screen: the phone's, except while a predicted track advance is
     * standing in for one that has not crossed Bluetooth yet (see [tryPredictNextTrack]).
     *
     * A mediator rather than the plain passthrough this used to be, because the prediction needs
     * somewhere to put a stand-in cover that the phone's own delivery then overrides. Deliberately
     * scoped to this ViewModel and no further: [PhoneConnection.albumArt] stays the untouched
     * phone truth, so the proxy `WatchMediaSession`, the queue, the lyrics screen and the face
     * picker keep reading it directly and never see a guess. The prediction is a latency device for
     * one screen, not a new source of truth.
     *
     * Sourcing it here preserves the connection lifecycle exactly as the passthrough did: a
     * MediatorLiveData subscribes to its sources only while it is itself active, so observing this
     * still holds [PhoneConnection] open through its `ListenableLiveData`.
     */
    private val _albumArt = MediatorLiveData<Bitmap?>()
    val albumArt: LiveData<Bitmap?> = _albumArt

    val sourceIcon
        get() = phoneConnection.sourceIcon

    /** Media-action icons by key - see [PhoneConnection.actionIcons]. */
    val actionIcons
        get() = phoneConnection.actionIcons

    /**
     * The picture the phone resolved for a non-local artwork source, when there is one.
     *
     * A plain passthrough, unlike [albumArt]: there is nothing to predict here. It is published
     * beside the cover rather than in place of it because the substitution is the *host's*
     * decision - [MainActivity] feeds whichever of the two the selected source calls for into the
     * one artwork pipeline, so the background styles, filters, shading and the album-accent palette
     * all operate on the picture actually on screen. A face never has to ask which it is looking at.
     */
    val backdropArt
        get() = phoneConnection.backdropArt

    /**
     * One position update, with no follow-up scheduled.
     *
     * Relies on [setContinuousPositionTicking] having been turned off first: the tick reschedules
     * itself only while continuous ticking is enabled, so with it disabled this is a genuine
     * one-shot. Called from the ambient update callback so whatever reads the position - the
     * ambient progress, the track time, the Verse face's lyric line - is correct at the moment the
     * panel actually redraws, rather than showing a value frozen when the wrist went down.
     */
    fun refreshPositionOnce() = tickPlaybackPosition()

    /** Tells the connection whether this screen is on display - it pauses the position checks and
     *  the neighbouring-cover decoding while no screen showing the position is. */
    fun setShowingPosition(showing: Boolean) {
        phoneConnection.setPositionViewer(this, showing)
        // Verse, Metadata and the panel's lyric block ask the phone about every track, which is
        // work for nobody while the player is off.
        lyricsFeed.setVisible(showing)
        metadataFeed.setVisible(showing)
    }

    /**
     * Tells the connection whether the position this screen shows is moving ([live]) or is the
     * always-on display's once-a-minute redraw, for which it stops checking the position against
     * the phone - see `PositionViewers`.
     */
    fun setPositionLive(live: Boolean) = phoneConnection.setPositionViewerLive(this, live)

    fun updateTimers() {
        if (closeDeadline < System.currentTimeMillis()) {
            closeApp.call()
        }
    }

    fun executeActionFromMenu(index: Int) {
        val action = actionsMenuConfig.config.value?.get(index) ?: return

        closeActionsMenu.postValue(Unit)

        if (action.key == StandardActions.ACTION_LIKE) {
            pressLike()
            return
        }

        // A playlist picked from a list opens its own screen first, wherever the list is. The menu
        // shows that screen inside itself and never hands such an entry back here while the
        // setting is on, so what reaches this is the quick panel's rows - the same entries, laid
        // out over the player.
        val remoteUri = action.remoteUri
        if (remoteUri != null && ShortcutScreenPolicy.opensForMenuAction(
                        shortcutScreenEnabled(), remoteUri, action.shortcutSubtitle,
                        action.shortcutShuffleable)) {
            openShortcutScreen.value = action.toShortcutDetail(remoteUri)
            return
        }

        action.remoteUri?.takeIf(String::isNotBlank)?.let {
            // Registered, not opened. The phone reports back once its silent routes have
            // had their turn; opening here would foreground the app before they even ran.
            ShortcutPlayRequest.start(
                    application, it, ShortcutPlayMode.AS_SAVED, action.title)
            return
        }

        if (action.key == StandardActions.ACTION_OPEN_STREAMING_SHORTCUTS) {
            // Render the dedicated DataItem cache immediately. The phone command only refreshes
            // its contents; it is no longer on the critical path to opening the screen.
            openStreamingShortcutsMenu.call()
            viewModelScope.launchWithErrorHandling(application, musicState) {
                phoneConnection.executeMenuAction(index)
            }
            return
        }

        if (executeActionOnWatch(action, 1f)) {
            return
        }

        applyOptimisticFeedback(action)
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.executeMenuAction(index)
        }
    }

    fun executeItemFromCustomMenu(
            listId: String,
            itemId: String,
            /** Play or Shuffle, when the pick came from a shortcut's own screen. */
            playMode: ShortcutPlayMode = ShortcutPlayMode.AS_SAVED
    ) {
        closeActionsMenu.postValue(Unit)

        if (listId == CustomLists.PLAYLIST_SHORTCUTS) {
            // Registered, not opened. The phone reports back once its silent routes have
            // had their turn; opening here would foreground the app before they even ran.
            ShortcutPlayRequest.start(
                    application, itemId, playMode)
            return
        }

        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.executeCustomMenuAction(listId, itemId)
        }
    }

    /** [MiscPreferences.WEAR_SHORTCUT_DETAILS], read at the moment of the pick. */
    private fun shortcutScreenEnabled(): Boolean = preferences.value?.let {
        Preferences.getBoolean(it, MiscPreferences.WEAR_SHORTCUT_DETAILS)
    } ?: MiscPreferences.WEAR_SHORTCUT_DETAILS.defaultValue

    fun executeAction(buttonInfo: ButtonInfo): Boolean {
        val action = currentButtonConfig.value?.getAction(buttonInfo) ?: return false

        action.jumpSeconds?.let {
            skipBy(it * 1000L)
            return true
        }

        if (action.key == StandardActions.ACTION_LIKE) {
            pressLike()
            return true
        }

        action.remoteUri?.takeIf(String::isNotBlank)?.let {
            // Registered, not opened. The phone reports back once its silent routes have
            // had their turn; opening here would foreground the app before they even ran.
            ShortcutPlayRequest.start(
                    application, it, ShortcutPlayMode.AS_SAVED, action.title)
            return true
        }

        if (action.key == StandardActions.ACTION_OPEN_STREAMING_SHORTCUTS) {
            openStreamingShortcutsMenu.call()
            viewModelScope.launchWithErrorHandling(application, musicState) {
                phoneConnection.executeButtonAction(buttonInfo)
            }
            return true
        }

        val rotary = buttonInfo.buttonCode == SpecialButtonCodes.TURN_ROTARY_CW ||
                buttonInfo.buttonCode == SpecialButtonCodes.TURN_ROTARY_CCW
        if (rotary && (action.key == StandardActions.ACTION_VOLUME_UP ||
                        action.key == StandardActions.ACTION_VOLUME_DOWN) &&
                volumeLevels > 0 &&
                Preferences.getBoolean(preferences.value!!, MiscPreferences.WEAR_NATIVE_VOLUME_STEPS)) {
            val step = if (action.key == StandardActions.ACTION_VOLUME_UP) 1 else -1
            updateVolume(VolumeLevels.stepped(volume.value ?: 0f, step, volumeLevels))
            popupVolumeBar.call()
            return true
        }

        val multiplier = if (rotary) {
            Preferences.getInt(preferences.value!!, MiscPreferences.ROTATING_CROWN_SENSITIVITY) / 100f
        } else {
            1f
        }

        if (!executeActionOnWatch(action, multiplier)) {
            applyOptimisticFeedback(action)
            viewModelScope.launchWithErrorHandling(application, musicState) {
                phoneConnection.executeButtonAction(buttonInfo)
            }
        }

        return true
    }

    private fun executeActionOnWatch(action: ButtonAction, multiplier: Float): Boolean {
        return when (action.key) {
            StandardActions.ACTION_VOLUME_UP -> {
                changeVolumeBy(currentButtonConfig.value?.volumeStep ?: 0.1f, multiplier)
                popupVolumeBar.call()
                true
            }
            StandardActions.ACTION_VOLUME_DOWN -> {
                changeVolumeBy(-(currentButtonConfig.value?.volumeStep ?: 0.1f), multiplier)
                popupVolumeBar.call()
                true
            }
            StandardActions.ACTION_OPEN_MENU -> {
                openActionsMenu.call()
                true
            }
            StandardActions.ACTION_OPEN_QUICK_ACTIONS_PANEL -> {
                openQuickActionsPanel.call()
                true
            }
            StandardActions.ACTION_SEARCH -> {
                openVoiceSearch.call()
                true
            }
            StandardActions.ACTION_OPEN_LYRICS -> {
                // Fully watch-local, unlike the queue below: there is no state for the phone to
                // publish up front, so nothing is sent here at all. LyricsActivity asks for the
                // text itself once it knows which track it is showing.
                openLyricsScreen.call()
                true
            }
            StandardActions.ACTION_OPEN_PLAYLIST_MENU -> {
                // Opens the screen locally instead of only reacting to whatever list shows up.
                // The screen asks the phone for a fresh queue itself as it opens, so this no longer
                // asks as well - that made every open publish the whole queue twice.
                openPlaybackQueueScreen.call()
                true
            }
            StandardActions.ACTION_OPEN_VOLUME_SCREEN -> {
                openVolumeScreen.call()
                true
            }
            StandardActions.ACTION_OPEN_PROGRESS_SCREEN -> {
                openProgressScreen.call()
                true
            }
            StandardActions.ACTION_OPEN_FACE_PICKER -> {
                openFacePicker.call()
                true
            }
            StandardActions.ACTION_SWITCH_PLAYER -> {
                openPlayersMenu.call()
                true
            }
            StandardActions.ACTION_CLOSE_WATCH_APP -> {
                closeApp.call()
                true
            }
            StandardActions.ACTION_OPEN_PHONE_AUDIO_OUTPUT -> {
                // Opened from here rather than on the phone: a phone app in the background cannot
                // put a screen up, while the companion app this goes through can.
                openPhoneAudioOutput.call()
                true
            }
            else -> false
        }
    }

    fun playFromSearch(query: String) {
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendPlayFromSearch(query)
        }
    }

    fun updateVolume(newVolume: Float) = phoneConnection.changeVolume(newVolume)

    /** For a button that changes the volume by [change], which is one level at least. */
    fun changeVolumeBy(change: Float) = phoneConnection.changeVolumeBy(change)

    /** The crown turned by percentage asks for a part of a step, which then adds up. */
    private fun changeVolumeBy(change: Float, multiplier: Float) =
            if (multiplier == 1f) changeVolumeBy(change)
            else updateVolume((volume.value ?: 0f) + change * multiplier)

    /**
     * Skips playback by [deltaMs] (negative goes back) from a control that the phone does not know
     * as one: the quick panel's seek chips, and the previous and next buttons while they move
     * inside what plays. Drawn on the press and then sent, in the order every other relative seek
     * here uses; see [applyOptimisticSeek].
     */
    fun skipBy(deltaMs: Long) {
        applyOptimisticSeek(deltaMs)
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendSeekRelative(deltaMs)
        }
    }

    private val speedTaps = PlaybackSpeeds.TapMemory { SystemClock.elapsedRealtime() }

    /**
     * Steps the playback speed to the next rung of [PlaybackSpeeds] and returns it, so the control
     * that asked can show the new speed before the phone has confirmed it.
     */
    fun cycleSpeed(): Float {
        val next = speedTaps.next(latestMusicState?.playbackSpeed ?: 1f)
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendPlaybackSpeed(next)
        }
        return next
    }

    /** The phone's sleep timer, as this watch draws it - see [SleepTimerReading]. */
    val sleepTimer: LiveData<SleepTimerReading> = phoneConnection.sleepTimer

    /**
     * Steps the sleep timer to its next preset ([SleepTimerPolicy]) and shows it at once. The
     * phone's reply follows within a moment and is what the chip then settles on.
     */
    fun cycleSleepTimer() {
        val minutes = SleepTimerPolicy.nextMinutes(
                phoneConnection.sleepTimerRemainingMs(),
                atTrackEnd = phoneConnection.sleepTimer.value?.atTrackEnd == true)
        phoneConnection.showSleepTimerLocally(minutes)
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendSleepTimer(minutes)
        }
    }

    /**
     * Asks the phone whether a timer is running, so a panel opened after this app restarted shows
     * the truth. Silent on failure: it is a refresh, and a phone that cannot answer is already
     * reported by everything else on screen.
     */
    fun requestSleepTimer() {
        viewModelScope.launch {
            try {
                phoneConnection.requestSleepTimer()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.d(e, "Could not ask the phone about the sleep timer")
            }
        }
    }

    /** The output the sound comes out of, as the phone last named it. */
    val audioOutput: LiveData<CustomListItemWithIcon?> = phoneConnection.audioOutput

    /** Asks the phone for [audioOutput]. Silent on failure, like [requestSleepTimer]. */
    fun requestAudioOutput() {
        audioOutputRequest?.cancel()
        audioOutputRequest = viewModelScope.launch {
            try {
                phoneConnection.requestAudioOutput()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.d(e, "Could not ask the phone for the audio output")
            }
        }
    }

    private var audioOutputRequest: Job? = null

    /** Seeks to [fraction] (0f..1f) of the current track's duration. No-op if not seekable. */
    fun seekTo(fraction: Float) {
        val state = latestMusicState ?: return
        if (!state.seekable || state.durationMs <= 0) {
            return
        }

        val positionMs = (fraction * state.durationMs).toLong()

        // Update our local snapshot too (not just the LiveData), otherwise the next scheduled
        // tick - still running every POSITION_TICK_INTERVAL_MS off the pre-seek snapshot - would
        // immediately overwrite this optimistic value with a position extrapolated from stale
        // data, making the seek look like it "snaps back" until the phone confirms the real one.
        latestMusicState = state.toBuilder()
                .setPositionMs(positionMs)
                .setPositionUpdateTime(System.currentTimeMillis())
                .setPositionAgeMs(0L)
                .build()
        anchorPositionNow(positionMs, state.playing)

        playbackPosition.value = PlaybackPosition(positionMs, state.durationMs, state.seekable, state.live)
        phoneConnection.sendSeek(positionMs)
    }

    /**
     * Marks the one state about to be pushed through [musicStateListener] from here rather than
     * from the phone.
     *
     * Only [resolvePrediction] still reads it: a locally built state must not be mistaken for the
     * phone confirming a guess, since it is this device answering itself.
     */
    private var nextStateIsLocallyAnchored = false

    /**
     * Records a position worked out here, this instant, and asks the phone to verify it shortly.
     *
     * Both halves matter. The local anchor is what makes a seek or an optimistic pause show
     * immediately instead of after a round trip; the verification is what stops that optimism from
     * becoming a lie when the command did not take effect the way this device assumed - the phone
     * is the only thing that knows whether the player actually did it.
     */
    private fun anchorPositionNow(positionMs: Long, playing: Boolean) {
        phoneConnection.playbackClock.anchorLocally(positionMs, playing)
        phoneConnection.requestPlaybackResync()
    }

    /** For the developer overlay ([MiscPreferences.WEAR_DEV_SHOW_PLAYER_INFO]) - see
     *  [com.svartifoss.snfell.watch.communication.PlaybackSyncDiagnostics]. */
    fun playbackSyncDiagnostics() = phoneConnection.playbackClock.diagnostics()

    private fun tickPlaybackPosition() {
        // Focus, ambient transitions and explicit refreshes can race the scheduled tick. There
        // must only ever be one pending callback, even if two of them request a reading now.
        handler.removeCallbacks(positionTickRunnable)
        val state = latestMusicState
        if (state != null) {
            // From the shared clock, not from a local anchor: it is the one that gets verified
            // against the phone, so the progress ring, the track time and the Verse face's lyric
            // line all move on the same corrected position instead of three drifting copies.
            val interpolatedPosition = phoneConnection.playbackClock.positionNowMs()

            playbackPosition.value = PlaybackPosition(interpolatedPosition, state.durationMs, state.seekable, state.live)

            expirePrediction()
            // After the position has been published, not before: the prediction replaces
            // latestMusicState, and this tick's job is to report where the track that is ending
            // actually got to.
            //
            // Returning when it fires is not optional. A prediction is applied through
            // musicStateListener, which re-runs this function for the new state and schedules the
            // next tick itself - falling through to the scheduling below as well would leave two
            // ticker chains posting for the rest of the session.
            if (tryPredictNextTrack(state, interpolatedPosition)) {
                return
            }
        }

        if (state?.playing == true && continuousTickingEnabled) {
            handler.postDelayed(positionTickRunnable, POSITION_TICK_INTERVAL_MS)
        }
    }

    /**
     * Title of the track this device has moved to on its own, ahead of the phone confirming it, or
     * null when no prediction is outstanding.
     *
     * Doubles as the "one at a time" guard: a prediction stands until a state arrives from the
     * phone, so a track whose successor is never confirmed cannot keep predicting its way down the
     * queue.
     */
    private var predictedTitle: String? = null

    /** Set while [_albumArt] is showing a queue thumbnail in place of the phone's cover. */
    private var predictedArt: Bitmap? = null

    /** When the outstanding prediction was made, on this device's monotonic clock. Bounds both
     *  halves of it - see [expirePrediction]. */
    private var predictedAtRealtimeMs = 0L

    /**
     * Moves the screen to the next queue entry the moment the current track runs out, instead of
     * waiting to be told.
     *
     * The phone remains the authority - see [resolvePrediction], which applies whatever it says the
     * moment it says it. What this buys is the gap in between, which at a track boundary is the
     * worst one there is: the player has to publish new metadata, `ActiveMediaSessionProvider` has
     * to be listening at that moment, the state has to cross Bluetooth, and the cover has to follow
     * it as a Data Layer asset.
     *
     * Only the fields that follow from "this track ended and the queue says what is next" are
     * touched:
     *
     *  - **title/artist** come from the queue row, which is the phone's own data, round-tripped.
     *  - **position** goes to zero, anchored to now - the certain part, and the one the user
     *    notices, since the old behaviour kept extrapolating the finished track's clock against the
     *    new track's length.
     *  - **liked** is cleared, because it belongs to the track that just ended and a stale heart
     *    reads as a statement about the new one.
     *  - **duration** is deliberately *kept*. The queue carries none, and showing `0:00 / 0:00`
     *    with a dead ring for the moment before the phone answers is a worse lie than a ring that
     *    restarts against a length that is about to be corrected. This is the same trade
     *    [applyOptimisticTrackChange] already makes for a manual skip.
     *  - **mediaActions** are kept: they describe the playing app's notification buttons, not the
     *    track, so dropping them would flicker the quick panel for no gain.
     */
    private fun tryPredictNextTrack(state: MusicState, positionMs: Long): Boolean {
        if (predictedTitle != null) {
            return false
        }
        if (!PredictedTrackAdvance.canPredict(
                        playing = state.playing,
                        positionMs = positionMs,
                        durationMs = state.durationMs,
                        shuffleEnabled = state.shuffleEnabled,
                        repeatMode = state.repeatMode)) {
            return false
        }

        val queue = playbackQueue() ?: return false
        val items = queue.second
        val nextIndex = PredictedTrackAdvance.nextIndex(
                entryIds = items.map { it.listItem.entryId },
                titles = items.map { it.listItem.entryTitle },
                activeEntryId = queue.first,
                currentTitle = state.title)
        val next = items.getOrNull(nextIndex) ?: return false
        if (next.listItem.entryTitle.isBlank()) {
            return false
        }

        // A boundary the player reaches on its own produces the same transitional states a press
        // does - it is the same source swap - so it gets the same cover. canPredict has already
        // established that playback was running.
        beginTrackChangeHold(state.title)
        applyPredictedTrack(state, next)
        return true
    }

    /**
     * The live playback queue, paired with the phone's idea of which row is playing, or null when
     * what the watch is holding cannot answer "what comes next".
     *
     * History is backward-looking - it is what the watch falls back to when the player exposes no
     * queue at all - so it cannot say what follows. Search results and shortcut lists share the
     * same DataItem and are not a play order either.
     */
    private fun playbackQueue(): Pair<String?, List<CustomListItemWithIcon>>? {
        val queue = customList.value ?: return null
        if (queue.listId != CustomLists.PLAYLIST) {
            return null
        }
        val items = queue.items.filter { it.listItem.entryId != CustomLists.SPECIAL_ITEM_ERROR }
        if (items.isEmpty()) {
            return null
        }
        // Refusing is the safe side here as everywhere in the prediction: with no title match and no
        // entry to trust, nothing is predicted until the phone's new queue lands, a moment later.
        val activeEntryId = queue.activeEntryId.takeUnless {
            phoneConnection.queueMissedTrackChange(queue)
        }
        return activeEntryId to items
    }

    /** See [PhoneConnection.queueMissedTrackChange]. */
    fun queueMissedTrackChange(queue: CustomListWithBitmaps): Boolean =
            phoneConnection.queueMissedTrackChange(queue)

    /**
     * Puts [entry] on screen as the track now playing, ahead of the phone saying so.
     *
     * Shared by the two moments the watch can answer that question on its own - a track that has
     * run out ([tryPredictNextTrack]) and a skip the user just pressed
     * ([applyOptimisticTrackChange]) - because what is known in either case is identical: the
     * queue row, which is the phone's own data round-tripped, and that playback restarts at zero.
     *
     * [MusicState.getPlaying] is carried over rather than forced: skipping while paused changes
     * the track and leaves it paused on nearly every player, so claiming otherwise would be a
     * guess about the one field this device has no business guessing.
     */
    private fun applyPredictedTrack(state: MusicState, entry: CustomListItemWithIcon) {
        val title = entry.listItem.entryTitle
        Timber.d("Predicting the track change to %s from the queue", title)
        // Before anything is drawn: this is where the user has arrived, so it is no longer
        // somewhere they have been, and a paused state naming it is the phone answering about the
        // screen rather than echoing a track nobody is looking at. See the method's own comment.
        TrackChangeHold.forgetArrivedTrack(titlesLeftBehind, title)
        predictedTitle = title
        predictedAtRealtimeMs = SystemClock.elapsedRealtime()

        predictedCoverFor(title, entry)?.let { cover ->
            predictedArt = cover
            _albumArt.value = cover
        }

        val predicted = state.toBuilder()
                .setTitle(title)
                .setArtist(entry.listItem.entrySubtitle.orEmpty())
                .setPositionMs(0L)
                .setPositionUpdateTime(System.currentTimeMillis())
                // Worked out here, right now, so it is not stale at all.
                .setPositionAgeMs(0L)
                .setLiked(false)
                // The player offered it a moment ago, and says about this track only later.
                .setLikeState(if (LikeStatus.stateOf(state) == LikeState.LIKE_UNAVAILABLE) {
                    LikeState.LIKE_UNAVAILABLE
                } else {
                    LikeState.LIKE_UNKNOWN
                })
                .clearLikeButton()
                .build()

        anchorPositionNow(0L, state.playing)
        // Through the regular listener, exactly as the optimistic play/pause and skip paths do, so
        // every side effect (config swap, close timeout, position anchoring) behaves the same way
        // it will when the phone confirms.
        nextStateIsLocallyAnchored = true
        musicStateListener.onChanged(Resource.success(predicted))
    }

    /**
     * The best picture this device holds for the track it is about to show.
     *
     * Two sources, and the order matters. The phone sends the neighbouring tracks' covers ahead of
     * time at full display resolution (`CommPaths.DATA_ADJACENT_ALBUM_ART`), so when the press
     * lands on one of them, the prediction draws the same picture the phone was going to send
     * anyway - no wait and nothing to re-draw sharper afterwards. Failing that, the queue's own
     * thumbnail: 96px, which reads soft full-screen, but a soft copy of the right cover beats the
     * previous track's cover for the length of an asset transfer, which is the alternative.
     *
     * The match is by title, the same comparison `PredictedTrackAdvance.isSameTrack` makes for the
     * phone's confirmation, and for the same reason - a prefetch that crossed a queue change in
     * flight describes a track nobody is about to see. A *present* announcement carrying no cover
     * is an answer ("there is none"), and falling through to the thumbnail is the right response to
     * it, so it is not distinguished here.
     */
    private fun predictedCoverFor(title: String, entry: CustomListItemWithIcon): Bitmap? {
        val prefetched = phoneConnection.prefetchedNeighbourArtwork.firstOrNull {
            it.cover != null && PredictedTrackAdvance.isSameTrack(it.title, title)
        }
        if (prefetched?.cover != null) {
            Timber.d("Predicted cover for '%s': the phone's own, sent ahead", title)
            return prefetched.cover
        }
        // One line answering "why did the cover lag behind the title", which is otherwise three
        // separate silent possibilities: no prefetch arrived, it named a different track, or the
        // queue row itself carries no thumbnail.
        Timber.d("Predicted cover for '%s': %s (%d prefetched, %s)",
                title,
                if (entry.icon != null) "the queue thumbnail" else "NONE",
                phoneConnection.prefetchedNeighbourArtwork.size,
                phoneConnection.prefetchedNeighbourArtwork.joinToString { it.title })
        return entry.icon
    }

    /**
     * Settles an outstanding prediction against what the phone actually says.
     *
     * Called for every state that did *not* originate here. The phone's state is applied either
     * way - this only decides what happens to the stand-in cover, since the stand-in is the one
     * piece the incoming state does not itself replace.
     */
    private fun resolvePrediction(confirmed: MusicState?) {
        val predicted = predictedTitle ?: return
        predictedTitle = null

        if (!PredictedTrackAdvance.isSameTrack(predicted, confirmed?.title)) {
            // The guess was wrong (or the phone went to the idle/paused state instead). Drop the
            // stand-in at once rather than leaving a cover belonging to a track that is not
            // playing; the phone's own cover is whatever is currently decoded.
            clearPredictedArt()
        }
        // Right guess: keep the stand-in. The confirmation arrives over MESSAGE_MUSIC_STATE, which
        // carries no assets by design, so the real cover is still in flight at this point -
        // clearing here would flip the screen back to the previous track's cover for the length of
        // the asset transfer. The phone's delivery clears it instead (see the mediator source in
        // init), with expirePrediction as the backstop.
    }

    /**
     * Drops a prediction the phone has not answered, and a stand-in cover it has not replaced.
     *
     * Both halves need a bound, for different reasons.
     *
     * The **cover** has one specific case that nothing else would ever resolve:
     * `PhoneConnection.deliverAlbumArt` skips delivery outright when the incoming asset id matches
     * what is already decoded, so a next track from the *same album* produces no emission at all.
     * The stand-in is then a copy of the correct cover at queue-thumbnail resolution
     * (`OpenPlaylistAction` sends 96 px, or 320 px for the Cover queue style), which on a
     * full-screen face reads as soft. That is the price, and it is worth paying: the alternative
     * everywhere else is showing the *previous* track's cover for the length of the asset transfer,
     * and a soft copy of the right artwork beats a sharp copy of the wrong artwork.
     *
     * The **prediction itself** needs one because [resolvePrediction] runs only when a state
     * arrives from the phone, and a phone that has gone out of range sends nothing. Without this,
     * one unanswered guess would leave [predictedTitle] set for the rest of the session and block
     * every later track boundary from predicting - degrading silently to the old behaviour, which
     * is exactly the kind of failure that never gets reported.
     */
    private fun expirePrediction() {
        if (predictedTitle == null && predictedArt == null) {
            return
        }
        if (SystemClock.elapsedRealtime() - predictedAtRealtimeMs < PREDICTION_MAX_MS) {
            return
        }
        predictedTitle = null
        clearPredictedArt()
    }

    private fun clearPredictedArt() {
        if (predictedArt == null) {
            return
        }
        predictedArt = null
        _albumArt.value = phoneConnection.albumArt.value
    }

    /**
     * When the window opened by the last skip made here closes, on this device's monotonic clock.
     *
     * See [TrackChangeHold]: for as long as it is open, a phone state that reports the inside of
     * the transition rather than its outcome is kept off the screen.
     */
    private var trackChangeHoldUntilRealtimeMs = 0L

    /** When the window currently open was first opened - the base [TrackChangeHold.MAX_HOLD_MS]
     *  is measured from, so extending it cannot run on forever. */
    private var trackChangeHoldStartedRealtimeMs = 0L

    /** The tracks the skips in the current window moved away from - see [TrackChangeHold.decide]. */
    private val titlesLeftBehind = LinkedHashSet<String>()

    /** The last state the window held back, kept so closing the window can still report it. */
    private var heldMusicState: Resource<MusicState>? = null

    /**
     * Whether the covers now arriving from the phone belong to a state the window is holding back.
     *
     * The artwork is a Data Layer asset decoded after the state it travelled with, so by the time
     * it reaches the mediator below the decision that was made about its state is gone. This
     * carries it across - see [TrackChangeHold.decideArtwork].
     */
    private var artworkFollowsHeldState = false

    private val trackChangeHoldRunnable = Runnable { endTrackChangeHold(applyHeld = true) }

    private fun isTrackChangeHoldActive(): Boolean =
            trackChangeHoldUntilRealtimeMs > SystemClock.elapsedRealtime()

    /**
     * Opens (or re-opens) the window, recording the track being left behind.
     *
     * Re-opening rather than extending is what lets a burst of skips work: each press restarts the
     * clock, and every title passed through stays recognisable, so the paused echo of the third
     * track back is still known for what it is when it finally lands.
     */
    private fun beginTrackChangeHold(leftBehind: String?) {
        if (!isTrackChangeHoldActive()) {
            trackChangeHoldStartedRealtimeMs = SystemClock.elapsedRealtime()
        }
        if (!leftBehind.isNullOrBlank()) {
            titlesLeftBehind.add(leftBehind)
            while (titlesLeftBehind.size > TrackChangeHold.MAX_TITLES_LEFT_BEHIND) {
                titlesLeftBehind.remove(titlesLeftBehind.first())
            }
        }
        extendTrackChangeHold()
    }

    /**
     * Pushes the window out from *now*, up to [TrackChangeHold.MAX_HOLD_MS] from when it opened.
     *
     * Called for every transitional state the phone sends, which is what makes the window measure
     * the transition rather than guess its length in advance. A source swap is a sequence - pause,
     * new metadata still paused, resume - and how long it runs is the player's business (a
     * streaming client buffering the next track takes as long as it takes). Timed from the press
     * alone the window regularly expired inside that sequence and published the pause it was
     * holding, which is the flicker it exists to remove. A *real* pause extends nothing, because
     * nothing follows it.
     */
    private fun extendTrackChangeHold() {
        val now = SystemClock.elapsedRealtime()
        val ceiling = trackChangeHoldStartedRealtimeMs + TrackChangeHold.MAX_HOLD_MS
        val until = minOf(now + TrackChangeHold.HOLD_MS, ceiling)
        if (until <= trackChangeHoldUntilRealtimeMs) {
            // Already scheduled at least that far out, or the ceiling is reached: leave the
            // expiry where it is rather than bringing it forward.
            return
        }
        trackChangeHoldUntilRealtimeMs = until
        handler.removeCallbacks(trackChangeHoldRunnable)
        handler.postDelayed(trackChangeHoldRunnable, until - now)
    }

    /**
     * Closes the window.
     *
     * [applyHeld] is true only when it closed by running out - nothing arrived to say the skip
     * took effect, so whatever was held back is the most recent thing the phone has actually said
     * and is now reported as-is. Every other caller closes it *because* something better has
     * arrived (or because the user has asked for something else), and applying a stale transitional
     * state on the way out would undo exactly that.
     */
    private fun endTrackChangeHold(applyHeld: Boolean) {
        handler.removeCallbacks(trackChangeHoldRunnable)
        trackChangeHoldUntilRealtimeMs = 0L
        trackChangeHoldStartedRealtimeMs = 0L
        titlesLeftBehind.clear()
        artworkFollowsHeldState = false
        val held = heldMusicState
        heldMusicState = null
        if (applyHeld && held != null) {
            Timber.d("The skip window closed without an answer; reporting the held state")
            applyMusicState(held)
            // Its cover was kept off screen while it was being held, and no further one is coming:
            // the phone has already said everything it is going to about this track. Drop the
            // stand-in so what shows is the artwork the phone actually delivered for it, rather
            // than the queue thumbnail of a track the skip never reached.
            clearPredictedArt()
        }
    }

    fun sendManualCloseMessage() {
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendManualCloseMessage()
        }
    }

    fun openPlaybackQueue() {
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.openPlaybackQueue()
        }
    }

    /** Ambient Up Next is optional decoration. A disconnected phone must not replace otherwise
     * valid playback metadata with an error merely because this background refresh failed. */
    fun refreshPlaybackQueueSilently() {
        viewModelScope.launch {
            try {
                phoneConnection.openPlaybackQueue()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not refresh ambient Up Next preview")
            }
        }
    }

    /** Toggles play/pause directly, independent of however the four quadrants are configured. */
    fun togglePlayPause() {
        latestMusicState?.let { applyOptimisticPlayingState(!it.playing) }
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.togglePlayPause()
        }
    }

    /**
     * Immediately reflects a play/pause-type command in the local UI instead of waiting for the
     * phone to execute it and transmit the resulting state back - that full Bluetooth round trip
     * plus the player app's own reaction time is what made the button feel laggy. The phone's
     * real state overwrites this within a moment; if the command didn't take, the UI snaps back.
     */
    private fun applyOptimisticFeedback(action: ButtonAction) {
        action.seekOffsetMs?.let { offsetMs ->
            applyOptimisticSeek(offsetMs)
            return
        }
        when (action.key) {
            StandardActions.ACTION_PLAY_PAUSE ->
                latestMusicState?.let { applyOptimisticPlayingState(!it.playing) }
            StandardActions.ACTION_PLAY -> applyOptimisticPlayingState(true)
            StandardActions.ACTION_PAUSE, StandardActions.ACTION_STOP ->
                applyOptimisticPlayingState(false)
            StandardActions.ACTION_SKIP_TO_NEXT -> applyOptimisticTrackChange(SkipDirection.NEXT)
            StandardActions.ACTION_SKIP_TO_PREV -> applyOptimisticTrackChange(SkipDirection.PREVIOUS)
            StandardActions.ACTION_RESTART -> applyOptimisticTrackChange(SkipDirection.RESTART)
            // Move the position by an amount this device cannot know: the player's own fast
            // forward and rewind, a seek to a percentage, and a skip-by-seconds from a phone build
            // that does not send its offset yet. Nothing to draw, but checked a moment after the
            // command instead of whenever the backed-off cadence next comes round.
            StandardActions.ACTION_SKIP_30_SECONDS, StandardActions.ACTION_REVERSE_30_SECONDS,
            StandardActions.ACTION_SEEK_TO_PERCENT, StandardActions.ACTION_FAST_FORWARD,
            StandardActions.ACTION_REWIND -> phoneConnection.requestPlaybackResync()
        }
    }

    /**
     * Draws a relative seek the user just asked for - the skip/reverse-by-seconds actions - on the
     * press, the way [seekTo] already draws a seek on the ring and the progress screen draws its
     * own skip buttons.
     *
     * Before this the press was sent and nothing moved until the phone had run it and the player
     * had published where it went - which some players only do on a cadence of their own, so the
     * clock and the ring carried on through the part of the song the user had just skipped back
     * over, for seconds, before jumping. The target comes from the same function the phone uses,
     * applied to the position on screen, so the two land the press in the same place; the check
     * [anchorPositionNow] schedules corrects whatever the player did differently (a seek it
     * clamped, or ignored).
     *
     * Only for a session that advertises seeking, as the ring's own seek already is. What is
     * withheld otherwise is the drawing alone - the press still goes to the phone, which issues the
     * seek regardless of the bit - because a session that does not claim to seek is the one most
     * likely to ignore it, and the phone does not stand in for the player's answer for those
     * sessions either (`MusicService.issueSeek`): a drawn seek would then sit at a position the
     * player never moved to until a later check. Such a press is verified a moment later instead,
     * like the other position changes this device cannot draw.
     */
    private fun applyOptimisticSeek(offsetMs: Long) {
        val state = latestMusicState ?: return
        if (state.error) {
            return
        }
        if (!state.seekable) {
            phoneConnection.requestPlaybackResync()
            return
        }

        val target = PlaybackPositionEstimate.relativeSeekTargetMs(
                phoneConnection.playbackClock.positionNowMs(), offsetMs, state.durationMs)

        // The local snapshot as well as the clock, for the reason seekTo() gives.
        latestMusicState = state.toBuilder()
                .setPositionMs(target)
                .setPositionUpdateTime(System.currentTimeMillis())
                .setPositionAgeMs(0L)
                .build()
        anchorPositionNow(target, state.playing)

        playbackPosition.value = PlaybackPosition(target, state.durationMs, state.seekable, state.live)
    }

    /** Which way a track change the user just asked for is going - see [applyOptimisticTrackChange]. */
    private enum class SkipDirection { NEXT, PREVIOUS, RESTART }

    /**
     * Whether the last track change the user asked for was a step *backwards*, and when.
     *
     * Read by `MainActivity` when a cover lands, so the new artwork travels the way the user just
     * moved - see [com.svartifoss.snfell.common.AlbumArtMotion.directionFor], which owns how long
     * a press keeps owning the direction and what to do when there has not been one.
     *
     * Plain properties rather than a `LiveData`: this is not state anything renders, it is a fact
     * about a press that is asked for once, at the moment an unrelated update (the artwork)
     * arrives. An observable would replay it and invite a second consumer to treat it as the
     * current direction of travel, which it is not - it expires.
     */
    var lastSkipWasBackward: Boolean = false
        private set

    /** The watch's own monotonic clock, never the phone's - see [lastSkipWasBackward]. */
    var lastSkipRealtimeMs: Long = 0L
        private set

    /**
     * Answers a track change the user just asked for, here, instead of waiting to be told.
     *
     * Three things are known the instant the press lands, and each is drawn without a round trip:
     *
     *  - **the position is zero.** Asking for another track and then asking the phone where
     *    playback is answers a question whose answer is already known. Until the phone's state came
     *    back the watch kept extrapolating the *previous* track's position, so the clock carried on
     *    climbing through the track the user had just left - and against the new track's length it
     *    kept climbing rather than stopping at the old one's end.
     *  - **which track it is**, whenever the watch is holding the live queue: the row after (or
     *    before) the playing one, with its title, artist and thumbnail. This is the part that used
     *    to be impossible - the old comment here said the next track's name was "genuinely not
     *    known", which was true of the media session and never true of the queue the phone has
     *    already sent. [PredictedTrackAdvance] owns every reason to refuse.
     *  - **that the transition is not a pause.** The player will drop out of the playing state
     *    while it swaps source, and the phone will report that faithfully; [TrackChangeHold] keeps
     *    it off the screen for the moment it lasts.
     *
     * The hold is armed only when playback was actually running. Skipping while paused has no
     * transition to cover - the player is already stopped and the screen already says so - and
     * assuming otherwise would turn a paused session into a playing one for two and a half seconds.
     *
     * "Restart" moves only the position: it stays on this track by definition, so there is nothing
     * to predict, and the same holds for a "previous" pressed late enough that the player will
     * treat it as a restart ([PredictedTrackAdvance.previousRestartsTrack]).
     */
    private fun applyOptimisticTrackChange(direction: SkipDirection) {
        // Recorded before the early return: a press made while no state has arrived yet is still
        // the direction the user asked for, and the cover it eventually produces should honour it.
        lastSkipWasBackward = direction == SkipDirection.PREVIOUS
        lastSkipRealtimeMs = SystemClock.elapsedRealtime()

        val state = latestMusicState ?: return

        if (state.playing) {
            beginTrackChangeHold(state.title)
        }

        predictedSkipTarget(state, direction)?.let { target ->
            applyPredictedTrack(state, target)
            return
        }

        val optimisticState = state.toBuilder()
                .setPositionMs(0L)
                .setPositionUpdateTime(System.currentTimeMillis())
                // Worked out here, right now, so it is not stale at all.
                .setPositionAgeMs(0L)
                .build()

        anchorPositionNow(0L, state.playing)
        nextStateIsLocallyAnchored = true
        musicStateListener.onChanged(Resource.success(optimisticState))
    }

    /**
     * The queue row a skip is about to land on, or null when this device cannot know.
     *
     * Deliberately *not* gated on an outstanding prediction, unlike [tryPredictNextTrack]: that
     * guard stops an unanswered guess from walking down the queue on its own, and here every step
     * is a press. A burst of skips has to be able to keep up, or the second press of a double
     * would move the position and leave the first press's track on screen.
     */
    private fun predictedSkipTarget(state: MusicState, direction: SkipDirection): CustomListItemWithIcon? {
        if (direction == SkipDirection.RESTART) {
            return null
        }
        if (!PredictedTrackAdvance.canPredictManualSkip(state.shuffleEnabled)) {
            return null
        }
        if (direction == SkipDirection.PREVIOUS &&
                PredictedTrackAdvance.previousRestartsTrack(phoneConnection.playbackClock.positionNowMs())) {
            return null
        }

        val queue = playbackQueue() ?: return null
        val items = queue.second
        val entryIds = items.map { it.listItem.entryId }
        val titles = items.map { it.listItem.entryTitle }
        val index = if (direction == SkipDirection.NEXT) {
            PredictedTrackAdvance.nextIndex(entryIds, titles, queue.first, state.title)
        } else {
            PredictedTrackAdvance.previousIndex(entryIds, titles, queue.first, state.title)
        }
        return items.getOrNull(index)?.takeIf { it.listItem.entryTitle.isNotBlank() }
    }

    private fun applyOptimisticPlayingState(nowPlaying: Boolean) {
        val state = latestMusicState ?: return

        // A deliberate play/pause outranks a skip that is still settling: whatever the window was
        // holding back describes a track change the user has already moved on from, and drawing it
        // now would fight the press that just happened.
        //
        // Before the "nothing to draw" return below, not after it. The press is a decision about
        // playback whether or not the screen already shows its outcome, and a window left open by
        // it goes on reading the phone's answer to *this* press as the inside of the earlier
        // transition - so the pause the user asked for arrived up to TrackChangeHold.MAX_HOLD_MS
        // later, together with everything the phone had said in between.
        endTrackChangeHold(applyHeld = false)

        if (state.playing == nowPlaying) {
            return
        }

        // Where playback has actually reached, taken before the anchor moves: pausing must freeze
        // the display where the song is, not where its last sample was, and resuming must carry on
        // from there rather than from a stale base. Same trick seekTo() uses.
        val position = phoneConnection.playbackClock.positionNowMs()

        val optimisticState = state.toBuilder()
                .setPlaying(nowPlaying)
                .setPositionMs(position)
                .setPositionUpdateTime(System.currentTimeMillis())
                // Worked out here, right now, so it is not stale at all.
                .setPositionAgeMs(0L)
                .build()

        anchorPositionNow(position, nowPlaying)
        // Route through the regular listener so every side effect (config swap, position
        // ticker, close timeout) behaves exactly as it will when the phone confirms. The flag
        // tells it this state was built here, so resolvePrediction does not read it as the phone
        // confirming a guess.
        nextStateIsLocallyAnchored = true
        musicStateListener.onChanged(Resource.success(optimisticState))
    }

    /** Skips to the next track directly, independent of the quadrant/button config - used by
     *  the expressive face's transport buttons, over the same Data Layer path
     *  WatchMediaSession's transport controls use. */
    fun skipNext() {
        currentButtonConfig.value?.trackButtonJump?.let { return skipBy(it.forwardSeconds * 1000L) }
        applyOptimisticTrackChange(SkipDirection.NEXT)
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendSkipNext()
        }
    }

    /** Skips to the previous track directly - see [skipNext]. */
    fun skipPrevious() {
        currentButtonConfig.value?.trackButtonJump?.let { return skipBy(-it.backSeconds * 1000L) }
        applyOptimisticTrackChange(SkipDirection.PREVIOUS)
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendSkipPrevious()
        }
    }

    /** Goes back to the start of the track, for a gesture with no action of the phone's behind it. */
    fun restartTrack() {
        applyOptimisticTrackChange(SkipDirection.RESTART)
        phoneConnection.sendSeek(0L)
    }

    private val likeStatus = LikeStatus()
    private val likeButtonIcon = LikeButtonIcon(application)

    /** How every like button on the watch is drawn. */
    internal val like = MutableLiveData(LikeLook(LikeState.LIKE_UNAVAILABLE))

    private val publishLike = Runnable {
        val look = LikeLook(
                likeStatus.shown(SystemClock.elapsedRealtime()),
                latestMusicState?.let {
                    likeButtonIcon.of(it, phoneConnection.actionIcons.value.orEmpty())
                })
        if (look != like.value) {
            like.value = look
            playbackConfig.like = look
            stoppedConfig.like = look
        }
    }

    // Retain decoded images only for this state, so that a late icon from a previous app cannot
    // replace the current player's controls.
    // Only play is optically centred, even when another action uses the very same PNG.
    private val decodedPlayerIcons = mutableMapOf<Pair<String, String>, Bitmap>()

    /** Both drawings must be available together while Compose fades out the previous one. */
    internal var playerTransport: Pair<Bitmap, Bitmap>? = null
        private set

    private fun publishPlayerIcons() {
        val keys = latestMusicState?.playerIconKeysMap.orEmpty()
        decodedPlayerIcons.keys.removeAll { (action, key) -> keys[action] != key }
        val icons = buildMap {
            for ((action, key) in keys) {
                val cacheKey = action to key
                val bitmap = decodedPlayerIcons[cacheKey] ?: run {
                    val png = actionIcons.value?.get(key) ?: return@run null
                    PlayerIconBitmaps.decode(action, png, SampledBitmaps.screenPx(application.resources))
                            ?.also { decodedPlayerIcons[cacheKey] = it }
                } ?: continue
                put(action, bitmap)
            }
        }
        val play = icons[StandardActions.ACTION_PLAY]
        val pause = icons[StandardActions.ACTION_PAUSE]
        playerTransport = if (play != null && pause != null) play to pause else null
        // Each set of buttons has the drawings of its own state from the start, so a pause only
        // changes the set and never waits for an icon.
        playbackConfig.playerIcons = playerIconsWhile(playing = true, icons)
        stoppedConfig.playerIcons = playerIconsWhile(playing = false, icons)
    }

    private val actionIconListener = Observer<Map<String, ByteArray>> {
        publishLike.run()
        publishPlayerIcons()
    }

    /** Likes the track that is playing, or takes the like back. */
    fun pressLike() {
        likeStatus.press(SystemClock.elapsedRealtime())
        publishLike.run()
        handler.removeCallbacks(publishLike)
        handler.postDelayed(publishLike, LikeStatus.ANSWER_MS)
        sendQuickAction("like")
    }

    /** Triggers like/shuffle/repeat directly from the quick-actions panel, regardless of how
     *  (or whether) the four quadrants are configured. [name] is "like", "shuffle" or "repeat". */
    fun sendQuickAction(name: String) {
        viewModelScope.launchWithErrorHandling(application, musicState) {
            phoneConnection.sendQuickAction(name)
        }
    }

    private val configChangeListener = Observer<WatchActionConfigProvider?> {
        currentButtonConfig.value = it
    }

    private val musicStateListener = Observer<Resource<MusicState>?> { incoming ->
        if (nextStateIsLocallyAnchored) {
            applyMusicState(incoming)
        } else {
            applyPhoneMusicState(incoming)
        }
    }

    /**
     * Runs every state the phone sends past [TrackChangeHold] before it is allowed on screen.
     *
     * Only states the phone sent: one built here is this device answering itself, and holding it
     * back would hold back the very thing the hold exists to show.
     */
    private fun applyPhoneMusicState(incoming: Resource<MusicState>?) {
        val state = incoming?.takeIf { it.status == Resource.Status.SUCCESS }?.data
        if (state == null) {
            // An error (including the phone reporting that it could not carry the command out at
            // all) and a loading state are never held. Both are answers about the connection
            // rather than about the transition, and the second is what ends an optimistic skip
            // that is not going to happen.
            artworkFollowsHeldState = false
            endTrackChangeHold(applyHeld = false)
            applyMusicState(incoming)
            return
        }

        when (TrackChangeHold.decide(
                holdActive = isTrackChangeHoldActive(),
                incomingTitle = state.title,
                incomingPlaying = state.playing,
                incomingPositionMs = state.positionMs,
                titlesLeftBehind = titlesLeftBehind)) {
            TrackChangeHold.Decision.APPLY -> {
                artworkFollowsHeldState = false
                endTrackChangeHold(applyHeld = false)
                applyMusicState(incoming)
            }
            TrackChangeHold.Decision.DEFER -> {
                Timber.d("Holding a transitional state back: '%s'", state.title)
                // Its cover is on the way behind it and describes the same held track.
                artworkFollowsHeldState = true
                heldMusicState = incoming
                extendTrackChangeHold()
            }
            TrackChangeHold.Decision.ASSUME_PLAYING -> {
                Timber.d("Drawing '%s' as playing while the skip settles", state.title)
                // The track is the one on screen, so its cover is wanted as soon as it lands -
                // only the play/pause control is being covered up here, not the artwork.
                artworkFollowsHeldState = false
                heldMusicState = incoming
                extendTrackChangeHold()
                // The clock recorded this sample as stopped as it arrived, so without re-anchoring
                // the progress ring would stand still behind a control that says it is playing.
                val position = phoneConnection.playbackClock.positionNowMs()
                anchorPositionNow(position, playing = true)
                applyMusicState(Resource.success(state.toBuilder().setPlaying(true).build()))
            }
        }
    }

    private fun applyMusicState(it: Resource<MusicState>?) {
        Timber.d("Received MusicState %s", it?.data.logSummary())

        // A state that was not built here came from the phone, which is the authority: it settles
        // whatever the heuristic guessed before it is applied below. Read the flag rather than
        // consuming it - it is cleared further down, after every consumer has had it.
        if (!nextStateIsLocallyAnchored) {
            resolvePrediction(it?.data)
        }

        val playing = it?.data?.playing == true

        closeDeadline = Long.MAX_VALUE
        handler.removeCallbacks(closeRunnable)
        if (!playing) {
            val prefs = preferences.value!!
            val configuredTimeout = Preferences.getInt(prefs, MiscPreferences.CLOSE_TIMEOUT)
            // Truly idle = nothing playing at all (the "Nothing playing" screen), as opposed to a
            // paused track that still has metadata. Idle auto-closes on its own short timer so the
            // app never lingers there; the paused case stays governed by the user's Close timeout.
            val idle = it?.data == null ||
                    (it.data?.playing != true && it.data?.title.isNullOrBlank() == true)
            val idleTimeout = if (idle &&
                    Preferences.getBoolean(prefs, MiscPreferences.WEAR_CLOSE_ON_IDLE)) {
                IDLE_CLOSE_SECONDS
            } else {
                0
            }
            // Fire on whichever applicable timeout is sooner.
            val effectiveSeconds = listOf(configuredTimeout, idleTimeout)
                    .filter { seconds -> seconds > 0 }
                    .minOrNull() ?: 0
            if (effectiveSeconds > 0) {
                val timeoutMs = effectiveSeconds * 1000L
                closeDeadline = System.currentTimeMillis() + timeoutMs
                handler.postDelayed(closeRunnable, timeoutMs)
            }
        }

        val newMusicState = it?.data
        if (newMusicState != null) {
            val jump = TrackButtonJump.of(
                    newMusicState.trackBackSeconds, newMusicState.trackForwardSeconds)
            playbackConfig.trackButtonJump = jump
            stoppedConfig.trackButtonJump = jump
        }

        val newConfig = if (playing) playbackConfig else stoppedConfig
        swapConfig(newConfig)

        // The mediator is declared non-null and PhoneConnection only ever posts a loading, error or
        // success Resource, so a null never arrives; it is left unpublished rather than passed on to
        // observers written against the non-null type. Everything else here already reads `it?.`.
        if (it != null) {
            musicState.value = it
        }

        latestMusicState = newMusicState
        publishPlayerIcons()
        likeStatus.onState(newMusicState ?: NOTHING_TO_LIKE)
        publishLike.run()
        // The anchor itself is no longer kept here. A state from the phone was recorded into
        // PhoneConnection.playbackClock as it arrived (before this observer ran), and a state built
        // here anchored the clock at the point it was built - so by now it is already correct
        // either way. The flag survives only to tell resolvePrediction which of those happened.
        nextStateIsLocallyAnchored = false
        if (newMusicState != null) tickPlaybackPosition() else handler.removeCallbacks(positionTickRunnable)
    }

    private fun swapConfig(newConfig: WatchActionConfigProvider) {
        if (newConfig === currentButtonConfig.value) {
            return
        }


        currentButtonConfig.value?.updateListener?.let { currentButtonConfig.removeSource(it) }
        currentButtonConfig.addSource(newConfig.updateListener, configChangeListener)
    }

    init {
        viewModelScope.launchWithErrorHandling(application, musicState) {
            WatchInfoSender(application, true).sendWatchInfoToPhone()
        }

        // observeForever, not addSource: the relay must feed the SingleLiveEvent above, and it is
        // removed in onCleared so it dies with this ViewModel rather than with the connection.
        phoneConnection.notification.observeForever(notificationRelay)
        phoneConnection.actionRefused.observeForever(refusalRelay)
        phoneConnection.actionIcons.observeForever(actionIconListener)

        musicState.addSource(phoneConnection.musicState, musicStateListener)

        // The phone's cover always wins, and its arrival is exactly the moment a predicted
        // stand-in has done its job.
        _albumArt.addSource(phoneConnection.albumArt) { art ->
            // Except while a skip is settling, where two kinds of cover are not about the track on
            // screen: an absent one, which is the gap between the phone's two puts, and one
            // belonging to a state the window is holding back. TrackChangeHold.decideArtwork owns
            // both, so the artwork and the text cannot disagree about the same transition.
            if (TrackChangeHold.decideArtwork(
                            holdActive = isTrackChangeHoldActive(),
                            predictionOutstanding = predictedTitle != null,
                            haveStandIn = predictedArt != null,
                            artworkFollowsHeldState = artworkFollowsHeldState,
                            incomingIsNull = art == null) == TrackChangeHold.ArtworkDecision.KEEP) {
                return@addSource
            }
            predictedArt = null
            _albumArt.value = art
        }

        swapConfig(stoppedConfig)
    }

    private val closeRunnable = Runnable {
        closeApp.call()
    }

    override fun onCleared() {
        phoneConnection.notification.removeObserver(notificationRelay)
        phoneConnection.actionRefused.removeObserver(refusalRelay)
        phoneConnection.actionIcons.removeObserver(actionIconListener)
        // Both feeds, not just the one: each holds observeForever hooks on PhoneConnection's
        // musicState, and that LiveData is one of the ones whose activity decides whether the
        // connection is open. The lyrics feed was left behind when the app closed on the Verse
        // face, which kept the connection alive for the rest of the process - the phone was never
        // told the watch had closed, so its service stayed in the foreground doing per-track work
        // (and looking lyrics up online) for a screen that no longer existed.
        lyricsFeed.release()
        metadataFeed.release()
        phoneConnection.setPositionViewer(this, false)
        super.onCleared()
        handler.removeCallbacks(positionTickRunnable)
        handler.removeCallbacks(trackChangeHoldRunnable)
        handler.removeCallbacks(publishLike)
        // Posted with the close timeout, which can be minutes; left in the queue it would keep
        // this cleared ViewModel reachable until it fired into a SingleLiveEvent nobody observes.
        handler.removeCallbacks(closeRunnable)
        // Detach the observeForever hooks these providers hold on PhoneConnection's (@Singleton)
        // LiveData, otherwise each recreated MusicViewModel leaks its three config providers.
        playbackConfig.destroy()
        stoppedConfig.destroy()
        actionsMenuConfig.destroy()
    }
}
