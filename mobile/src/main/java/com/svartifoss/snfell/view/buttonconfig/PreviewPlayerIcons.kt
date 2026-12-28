package com.svartifoss.snfell.view.buttonconfig

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.lifecycle.MediatorLiveData
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.common.PlayerIconBitmaps
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.config.buttons.PlayerControls
import com.svartifoss.snfell.music.ActiveMediaSessionProvider
import com.svartifoss.snfell.music.ContentKind
import com.svartifoss.snfell.music.PlayerButtons
import com.svartifoss.snfell.music.PlayerIconMemory
import com.svartifoss.snfell.music.PlayerIconStore
import com.svartifoss.snfell.music.TrackButtonChoices
import com.svartifoss.snfell.music.playingOrPaused
import com.svartifoss.snfell.notifications.MediaNotificationActions

/** The player's drawings for both pages, which show different playback states of a single player.
 *  [icons] are by action, as the watch gets them. */
internal class PreviewPlayerIcons<T : Any>(
        private val icons: Map<String, T>,
        private val jump: TrackButtonJump?
) {
    fun icon(key: String, playing: Boolean, followsPlayer: Boolean): T? {
        if (!followsPlayer && jump?.secondsFor(key) != null) return null
        val target = if (PlayerControls.isPlayAction(key)) {
            if (playing) StandardActions.ACTION_PAUSE else StandardActions.ACTION_PLAY
        } else key
        return icons[target]
    }
}

/** One subscription to the already available notification row for both pages and the picker. */
internal class PreviewIconSource(
        private val sessions: ActiveMediaSessionProvider,
        private val context: Context
) : MediatorLiveData<PreviewPlayerIcons<Bitmap>?>() {
    private val main = Handler(Looper.getMainLooper())
    private val refresh = Runnable { if (hasActiveObservers()) load() }
    private val rowChanged: () -> Unit = {
        main.removeCallbacks(refresh)
        main.post(refresh)
    }

    init {
        addSource(sessions) { rowChanged() }
    }

    override fun onActive() {
        super.onActive()
        MediaNotificationActions.addPlayerRowListener(rowChanged)
        rowChanged()
    }

    override fun onInactive() {
        MediaNotificationActions.removePlayerRowListener(rowChanged)
        main.removeCallbacks(refresh)
        super.onInactive()
    }

    private fun load() {
        val controller = sessions.value?.data
        if (controller == null) {
            value = null
            return
        }
        val packageName = controller.packageName
        val buttons = MediaNotificationActions.playerButtonsForSession(packageName,
                controller.sessionToken, sessions.isOnlySessionOfPackage(packageName))
        val row = buttons.map { PlayerButtons.read(it.label) }
        val mode = TrackButtonChoices.read(PreferenceManager.getDefaultSharedPreferences(context)
                .getStringSet(TrackButtonChoices.PREFERENCE_KEY, null).orEmpty())[packageName]
        val jump = TrackButtonChoices.resolve(mode, seekable = true, ContentKind.MUSIC, PlayerButtons.jumps(row))

        // The same memory the watch is served from, so both show one set of drawings.
        val icons = PlayerIconStore.of(context, packageName)
        val now = SystemClock.elapsedRealtime()
        if (icons.learn(row, controller.playbackState.playingOrPaused(), now) { buttons[it].iconPng }) {
            PlayerIconStore.save(context, packageName)
        }
        val drawn = icons.forActions(PlayerIconMemory.ALL_ACTIONS, jump).mapNotNull { (action, icon) ->
            PlayerIconBitmaps.decode(action, icon.png, 96)?.let { action to it }
        }
        value = PreviewPlayerIcons(drawn.toMap(), jump)
        icons.settlesInMs(now)?.let { main.postDelayed(refresh, it) }
    }
}
