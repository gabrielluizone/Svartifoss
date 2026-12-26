package com.svartifoss.snfell.view.buttonconfig

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.MediatorLiveData
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.config.buttons.PlayerControls
import com.svartifoss.snfell.music.ActiveMediaSessionProvider
import com.svartifoss.snfell.music.ContentKind
import com.svartifoss.snfell.music.PlayerButtons
import com.svartifoss.snfell.music.TrackButtonChoices
import com.svartifoss.snfell.notifications.MediaNotificationActions

/** The two pages preview different playback states even while the phone plays a single track.
 *  Keep the complementary play/pause drawing only while the same session supplies its other half. */
internal class PreviewPlayerIcons<T : Any> private constructor(
        private val session: Any,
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

    companion object {
        fun <T : Any> from(
                session: Any,
                row: List<PlayerButtons.Button>,
                jump: TrackButtonJump?,
                previous: PreviewPlayerIcons<T>?,
                image: (Int) -> T?
        ): PreviewPlayerIcons<T> {
            val icons = mutableMapOf<String, T>()
            for (playing in listOf(true, false)) {
                PlayerButtons.iconActions(row, jump, playing).forEachIndexed { index, key ->
                    if (key != null && key !in icons) image(index)?.let { icons[key] = it }
                }
            }
            if (previous?.session == session) {
                val play = StandardActions.ACTION_PLAY
                val pause = StandardActions.ACTION_PAUSE
                if (play in icons && pause !in icons) previous.icons[pause]?.let { icons[pause] = it }
                if (pause in icons && play !in icons) previous.icons[play]?.let { icons[play] = it }
            }
            return PreviewPlayerIcons(session, icons, jump)
        }
    }
}

/** One subscription to the already available notification row for both pages and the picker. */
internal class PreviewIconSource(
        private val sessions: ActiveMediaSessionProvider,
        private val prefs: SharedPreferences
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
        val buttons = MediaNotificationActions.playerButtonsForSession(controller.packageName,
                controller.sessionToken, sessions.isOnlySessionOfPackage(controller.packageName))
        val row = buttons.map { PlayerButtons.read(it.label) }
        val mode = TrackButtonChoices.read(prefs.getStringSet(
                TrackButtonChoices.PREFERENCE_KEY, null).orEmpty())[controller.packageName]
        val jump = TrackButtonChoices.resolve(mode, seekable = true, ContentKind.MUSIC, PlayerButtons.jumps(row))
        value = PreviewPlayerIcons.from(controller.sessionToken, row, jump, value) {
            SampledBitmaps.decode(buttons[it].iconPng, 96)
        }
    }
}
