package com.svartifoss.snfell.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.notifications.NotificationsActivity
import timber.log.Timber

/**
 * Receives developer announcement pushes composed as Firebase Console campaigns (see
 * [AnnouncementNotifications]), keeps each one in [AnnouncementStore] and shows it.
 *
 * Campaigns are *notification* messages, and Firebase treats those in two ways. With the app on
 * screen it calls [onMessageReceived] and leaves the rest to us. At any other time - in the
 * background or with the app closed, which is when most announcements arrive - it draws the system
 * notification itself and never calls [onMessageReceived]. A history written there would miss
 * nearly everything, so it is written in [handleIntent], which both ways go through.
 */
class AnnouncementMessagingService : FirebaseMessagingService() {
    companion object {
        private const val CHANNEL_ID = "announcements"
        private const val NOTIFICATION_ID = 4101

        /** What Firebase puts on a message that is only a measurement and has nothing to show. */
        private const val KEY_NO_UI = "gcm.n.noui"

        /** The id Firebase gives every notification it draws itself; it tells them apart by tag. */
        private const val FIREBASE_NOTIFICATION_ID = 0

        /** Takes the announcements out of the shade: they have just been read in the app. */
        fun clearShown(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(NOTIFICATION_ID)
            try {
                manager.activeNotifications
                        .filter { it.id == FIREBASE_NOTIFICATION_ID && it.tag != null }
                        .forEach { manager.cancel(it.tag, it.id) }
            } catch (e: RuntimeException) {
                // Some makers' versions of this call throw. The notifications then stay until swiped.
                Timber.w(e, "Could not read the notifications being shown")
            }
        }
    }

    /**
     * The one place every message passes, before Firebase decides who shows it. Public, though left
     * out of Firebase's documentation; an update that closed it would fail to compile here rather
     * than quietly lose the history.
     *
     * With announcements switched off nothing is kept or shown. The topic is only unsubscribed, which
     * takes a moment, and a campaign aimed at the whole app does not go by the topic at all. Firebase
     * still handles the message, since that is what tells Play services it arrived, but as one of its
     * own silent ones.
     */
    override fun handleIntent(intent: Intent) {
        val announcement = intent.extras?.let { announcementIn(RemoteMessage(Bundle(it))) }
        if (announcement == null) {
            super.handleIntent(intent)
            return
        }
        if (!AnnouncementNotifications.isEnabled(this)) {
            super.handleIntent(Intent(intent).putExtra(KEY_NO_UI, "1"))
            return
        }
        // Before Firebase shows it, so a tap on the notification always finds it.
        if (intent.getStringExtra(KEY_NO_UI) == null) AnnouncementStore.record(this, announcement)
        super.handleIntent(intent)
    }

    /** Only with the app on screen; see the class. The history already has it. */
    override fun onMessageReceived(message: RemoteMessage) {
        val announcement = announcementIn(message) ?: return
        if (!AnnouncementNotifications.isEnabled(this)) return
        // The window is open and the announcement has just appeared in it.
        if (NotificationsActivity.inFront) return

        showNotification(announcement)
        Notice.info(this, announcement.title, action = Notice.Action(R.string.announcement_view) {
            it.startActivity(NotificationsActivity.intent(it))
        })
    }

    override fun onNewToken(token: String) {
        // No backend to register the token with - delivery is entirely topic-based. But topic
        // subscriptions belong to the token, so a new one starts with none: re-apply the choice,
        // which AnnouncementNotifications otherwise only resends when it changes.
        AnnouncementNotifications.onTokenChanged(this)
    }

    private fun announcementIn(message: RemoteMessage): Announcement? {
        val notification = message.notification ?: return null
        return AnnouncementHistory.of(
                messageId = message.messageId,
                title = notification.title,
                body = notification.body,
                url = message.data["url"],
                imageUrl = notification.imageUrl?.toString(),
                sentAt = message.sentTime,
                now = System.currentTimeMillis(),
                appName = getString(R.string.announcement_notification_fallback_title))
    }

    private fun showNotification(announcement: Announcement) {
        val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.announcement_notification_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
            ))
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED) {
            return
        }

        // A url payload key opens that link directly; otherwise the window with the history.
        val contentIntent = if (announcement.url != null) {
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(announcement.url))
        } else {
            NotificationsActivity.intent(this)
        }

        val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                contentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_brand)
                .setContentTitle(announcement.title)
                .setContentText(announcement.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(announcement.body))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Timber.w(e, "Could not post announcement notification")
        }
    }
}
