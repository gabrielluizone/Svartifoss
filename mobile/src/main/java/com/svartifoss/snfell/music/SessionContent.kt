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

    fun signsOf(
            packageName: String,
            metadata: MediaMetadata?,
            state: PlaybackState?,
            info: MediaController.PlaybackInfo?,
            live: Boolean
    ): ContentSigns {
        val actions = state?.actions ?: 0L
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
                offersTracks = actions and TRACK_ACTIONS != 0L,
                offersJumps = actions and JUMP_ACTIONS != 0L,
                durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
                live = live)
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
