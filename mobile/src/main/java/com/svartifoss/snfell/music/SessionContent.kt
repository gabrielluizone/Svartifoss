package com.svartifoss.snfell.music

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Build

/** Reads the signs [ContentKind] decides on from an open session. Main thread only. */
class SessionContent(private val context: Context) {
    /** Asked of the package manager once per app. */
    private val videoApps = HashMap<String, Boolean>()

    /** [notificationButtons] are the labels on the player's media notification, in order. */
    fun signsOf(
            packageName: String,
            metadata: MediaMetadata?,
            state: PlaybackState?,
            info: MediaController.PlaybackInfo?,
            live: Boolean,
            notificationButtons: List<String> = emptyList()
    ): ContentSigns {
        val actions = state?.actions ?: 0L
        val inNotification = notificationButtons.map { PlayerButtons.read(it) }
        val jumpButtons = PlayerButtons.jumps(buttonsOf(state), inNotification)
        return ContentSigns(
                packageName = packageName,
                videoApp = videoApps.getOrPut(packageName) { isVideoApp(packageName) },
                declaredType = metadata?.getLong(ContentKind.TYPE_KEY) ?: 0L,
                mediaId = metadata?.getString(MediaMetadata.METADATA_KEY_MEDIA_ID).orEmpty(),
                mediaUri = metadata?.getString(MediaMetadata.METADATA_KEY_MEDIA_URI).orEmpty(),
                genre = metadata?.getString(MediaMetadata.METADATA_KEY_GENRE).orEmpty(),
                sound = when (info?.audioAttributes?.contentType) {
                    AudioAttributes.CONTENT_TYPE_SPEECH -> ContentSigns.Sound.SPEECH
                    AudioAttributes.CONTENT_TYPE_MOVIE -> ContentSigns.Sound.FILM
                    else -> ContentSigns.Sound.UNKNOWN
                },
                offersTracks = actions and TRACK_ACTIONS != 0L || inNotification.any {
                    it.role == PlayerButtons.Role.PREVIOUS || it.role == PlayerButtons.Role.NEXT
                },
                offersJumps = actions and JUMP_ACTIONS != 0L || jumpButtons != null,
                jumpButtons = jumpButtons,
                durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
                live = live)
    }

    /** The buttons Android's own media controls would show for this session beside play. */
    private fun buttonsOf(state: PlaybackState?): List<PlayerButtons.Button> = buildList {
        if (state == null) return@buildList
        if (state.actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) {
            add(PlayerButtons.Button(PlayerButtons.Role.PREVIOUS))
        }
        state.customActions.orEmpty().mapTo(this, ::buttonOf)
        if (state.actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) {
            add(PlayerButtons.Button(PlayerButtons.Role.NEXT))
        }
    }

    fun buttonOf(action: PlaybackState.CustomAction): PlayerButtons.Button =
            PlayerButtons.read(action.name?.toString().orEmpty(), action.action.orEmpty(), media3IconOf(action))

    private fun media3IconOf(action: PlaybackState.CustomAction): Int = try {
        action.extras?.getInt(PlayerButtons.MEDIA3_ICON) ?: 0
    } catch (_: RuntimeException) {
        // The extras are the player's, and can hold a class that only exists in its app.
        0
    }

    private fun isVideoApp(packageName: String): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && try {
                context.packageManager.getApplicationInfo(packageName, 0).category ==
                        ApplicationInfo.CATEGORY_VIDEO
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }

    private companion object {
        const val TRACK_ACTIONS =
                PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        const val JUMP_ACTIONS = PlaybackState.ACTION_FAST_FORWARD or PlaybackState.ACTION_REWIND
    }
}
