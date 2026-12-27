package com.svartifoss.snfell.notifications

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.StatusBarNotification
import com.svartifoss.snfell.NotificationService
import java.util.concurrent.CopyOnWriteArraySet

/** The session can announce the next title before its media notification catches up. */
internal fun matchesNotificationTrack(title: String?, artist: String?, shownTitle: String?, shownArtist: String?): Boolean =
        !title.isNullOrBlank() && title.trim().equals(shownTitle?.trim(), ignoreCase = true) &&
                (artist.isNullOrBlank() || shownArtist.isNullOrBlank() ||
                        artist.trim().equals(shownArtist.trim(), ignoreCase = true))

/** The large picture is the player's cover. Keep it separate from the small app glyph and
 * the action row, since a notification with no buttons can still carry the only cover. */
internal object NotificationArtwork {
    private data class Cover(
            val pkg: String, val token: MediaSession.Token?, val postedAt: Long,
            val title: String, val artist: String?, val bitmap: Bitmap
    )

    private val covers = mutableMapOf<String, Cover>()
    private val listeners = CopyOnWriteArraySet<(String?) -> Unit>()
    private val main = Handler(Looper.getMainLooper())
    val needed get() = listeners.isNotEmpty()

    fun subscribe(context: Context, listener: (String?) -> Unit) {
        if (listeners.add(listener) && listeners.size == 1) NotificationService.updateQuickActionsBinding(context)
    }

    fun unsubscribe(context: Context, listener: (String?) -> Unit) {
        if (listeners.remove(listener) && !needed) NotificationService.updateQuickActionsBinding(context)
    }

    private fun changed(pkg: String?) {
        main.post { listeners.forEach { it(pkg) } }
    }

    @Synchronized
    fun clear() {
        if (covers.isEmpty()) return
        covers.clear()
        changed(null)
    }

    @Synchronized
    fun remove(key: String) {
        covers.remove(key)?.let { changed(it.pkg) }
    }

    fun update(context: Context, sbn: StatusBarNotification, token: MediaSession.Token?) {
        val notification = sbn.notification
        val title = notification.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val bitmap = if (title.isNullOrBlank()) null else bitmapOf(context, notification)
        if (bitmap == null || title == null) return remove(sbn.key)
        val artist = notification.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val cover = Cover(sbn.packageName, token, sbn.postTime, title, artist, bitmap)
        val old = synchronized(this) { covers.put(sbn.key, cover) }
        if (old != null && old.token == token && old.title == title && old.artist == artist &&
                runCatching { old.bitmap.sameAs(bitmap) }.getOrDefault(false)) return
        changed(sbn.packageName)
    }

    // Only accept inline images. Never open a URI or substitute a launcher resource for a cover.
    @Suppress("DEPRECATION")
    private fun bitmapOf(context: Context, notification: Notification): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return notification.largeIcon
        val icon = notification.getLargeIcon() ?: return null
        if (icon.type != Icon.TYPE_BITMAP) return null
        return runCatching { (icon.loadDrawable(context) as? BitmapDrawable)?.bitmap }.getOrNull()
    }

    @Synchronized
    fun coverFor(controller: MediaController, metadata: MediaMetadata, onlySession: Boolean): Bitmap? {
        val cover = pickNotificationForSession(
                covers.values.filter { it.pkg == controller.packageName }, controller.sessionToken,
                onlySession, Cover::token, Cover::postedAt) ?: return null
        return cover.bitmap.takeIf {
            matchesNotificationTrack(metadata.getString(MediaMetadata.METADATA_KEY_TITLE),
                    metadata.getString(MediaMetadata.METADATA_KEY_ARTIST), cover.title, cover.artist)
        }
    }
}
