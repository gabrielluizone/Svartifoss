package com.svartifoss.snfell.view.notifications

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.os.ConfigurationCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.databinding.ActivityNotificationsBinding
import com.svartifoss.snfell.databinding.ItemAnnouncementBinding
import com.svartifoss.snfell.notifications.Announcement
import com.svartifoss.snfell.notifications.AnnouncementImages
import com.svartifoss.snfell.notifications.AnnouncementMessagingService
import com.svartifoss.snfell.notifications.AnnouncementNotifications
import com.svartifoss.snfell.notifications.AnnouncementStore
import com.svartifoss.snfell.setup.SetupCheckActivity
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.mainactivity.MainActivity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * The window behind the toolbar's bell. First what the app needs from the user - the notification
 * access, which used to be a card fixed over every tab - and then the developer's announcements,
 * every one this phone has received ([AnnouncementStore]).
 *
 * Looking is reading: the announcements are read once this window has been in front, and the dots
 * stay until it is left, so it is still clear which ones were new.
 */
class NotificationsActivity : SvtfsActivity() {

    private lateinit var binding: ActivityNotificationsBinding
    private var accent = 0

    /** The accent as text and small marks on a card. */
    private var accentInk = 0

    /** Unread when the window opened, or arrived since. Kept over a rotation. */
    private val fresh = mutableSetOf<String>()

    /** The announcements on the page, so that it is only built again when there is another one. */
    private var shown: List<String>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        SystemBars.runBehind(this, binding.notificationsScroll)
        savedInstanceState?.getStringArray(STATE_FRESH)?.let(fresh::addAll)

        accent = SvtfsAccent.resolve(this)
        accentInk = SvtfsAccent.contrastSafe(accent, getColor(R.color.svtfs_surface))
        binding.buttonBack.setOnClickListener { leave() }
        if (isTaskRoot) {
            onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = leave()
            })
        }
        binding.emptyBadge.backgroundTintList = ColorStateList.valueOf(wash())
        binding.emptyIcon.imageTintList = ColorStateList.valueOf(SvtfsAccent.contrastSafe(this, accent))
        paintFilled(binding.emptyAction)
        binding.emptyAction.setOnClickListener { turnAnnouncementsOn() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                AnnouncementStore.history(this@NotificationsActivity).collect { history ->
                    fresh += history.filter { !it.read }.map { it.id }
                    // Having been read changes nothing on this page until it is left.
                    if (history.map { it.id } != shown) render(history)
                    AnnouncementStore.markAllRead(this@NotificationsActivity)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        inFront = true
        AnnouncementMessagingService.clearShown(this)
        // The access is granted on a screen of the system, and nothing says so but coming back.
        renderNeeds()
    }

    override fun onPause() {
        inFront = false
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArray(STATE_FRESH, fresh.toTypedArray())
    }

    /** Opened from a system notification, there may be no screen of the app to go back to. */
    private fun leave() {
        if (isTaskRoot) startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun render(history: List<Announcement>) {
        shown = history.map { it.id }
        renderNeeds(history)
        binding.notificationsList.removeAllViews()
        history.forEach { binding.notificationsList.addView(rowOf(it, binding.notificationsList)) }
        binding.notificationsHeader.isVisible = history.isNotEmpty()

        val enabled = AnnouncementNotifications.isEnabled(this)
        binding.notificationsEmpty.isVisible = history.isEmpty()
        binding.emptyTitle.setText(
                if (enabled) R.string.notifications_empty_title else R.string.announcements_off)
        binding.emptyText.setText(
                if (enabled) R.string.notifications_empty_text else R.string.announcements_off_text)
        binding.emptyAction.isVisible = !enabled
    }

    /** The cards over the list: what stands between the user and a working app, or the next news. */
    private fun renderNeeds(history: List<Announcement> = AnnouncementStore.history(this).value) {
        val needs = binding.notificationsNeeds
        needs.removeAllViews()
        if (!NotificationService.isEnabled(this)) {
            needs.addView(cardOf(needs, R.drawable.ic_settings,
                    R.string.error_service_not_enabled, R.string.notification_access_banner_summary,
                    R.string.action_open_settings, ::openAccessSettings).apply {
                // "Tap to grant it", says the text, so the whole card is a way there.
                setOnClickListener { openAccessSettings() }
                // Explains the access, and what to do when Android calls it restricted.
                findViewById<MaterialButton>(R.id.step_second_action).apply {
                    setText(R.string.setup_check)
                    setTextColor(accentInk)
                    setOnClickListener {
                        startActivity(Intent(this@NotificationsActivity, SetupCheckActivity::class.java))
                    }
                }
            })
        }
        // With nothing in the list the empty page says it.
        if (history.isNotEmpty() && !AnnouncementNotifications.isEnabled(this)) {
            needs.addView(cardOf(needs, R.drawable.ic_notifications,
                    R.string.announcements_off, R.string.announcements_off_text,
                    R.string.announcements_turn_on, ::turnAnnouncementsOn).apply {
                findViewById<View>(R.id.step_second_action).isVisible = false
            })
        }
    }

    private fun cardOf(parent: ViewGroup, icon: Int, title: Int, text: Int, action: Int,
                       run: () -> Unit): View {
        val card = LayoutInflater.from(this).inflate(R.layout.item_setup_step, parent, false)
        card.findViewById<View>(R.id.step_badge).backgroundTintList = ColorStateList.valueOf(wash())
        card.findViewById<ImageView>(R.id.step_icon).apply {
            setImageResource(icon)
            imageTintList = ColorStateList.valueOf(accentInk)
        }
        card.findViewById<TextView>(R.id.step_title).setText(title)
        card.findViewById<TextView>(R.id.step_text).setText(text)
        card.findViewById<MaterialButton>(R.id.step_action).apply {
            setText(action)
            paintFilled(this)
            setOnClickListener { run() }
        }
        return card
    }

    private fun rowOf(announcement: Announcement, parent: ViewGroup): View {
        val row = ItemAnnouncementBinding.inflate(layoutInflater, parent, false)
        row.announcementTitle.text = announcement.title
        row.announcementUnread.isVisible = announcement.id in fresh
        row.announcementUnread.backgroundTintList = ColorStateList.valueOf(accentInk)
        row.announcementBody.isVisible = announcement.body.isNotEmpty()
        row.announcementBody.setLinkTextColor(accentInk)
        row.announcementBody.text = announcement.body
        row.announcementDate.text = dateOf(announcement.sentAt)
        row.announcementLink.isVisible = announcement.url != null
        row.announcementLink.setTextColor(accentInk)
        announcement.url?.let { url ->
            row.announcementLink.setOnClickListener { openAnnouncementLink(this, url) }
        }
        announcement.imageUrl?.let { url ->
            lifecycleScope.launch {
                val picture = AnnouncementImages.load(this@NotificationsActivity, url) ?: return@launch
                row.announcementImage.setImageBitmap(picture)
                row.announcementImage.isVisible = true
            }
        }
        return row.root
    }

    /** In the language of the app, which may not be the phone's, and the phone's 12 or 24 hours. */
    private fun dateOf(time: Long): String {
        val day = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(ConfigurationCompat.getLocales(resources.configuration)[0] ?: Locale.getDefault())
                .format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()))
        return "$day · ${DateFormat.getTimeFormat(this).format(Date(time))}"
    }

    private fun turnAnnouncementsOn() {
        AnnouncementNotifications.enable(this)
        render(AnnouncementStore.history(this).value)
    }

    private fun openAccessSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            Notice.error(this, R.string.setting_notification_access_unavailable)
        } catch (_: SecurityException) {
            Notice.error(this, R.string.setting_notification_access_unavailable)
        }
    }

    /** The soft circle of the accent that the app puts behind a glyph. */
    private fun wash(): Int = (accent and 0x00FFFFFF) or (0x24 shl 24)

    private fun paintFilled(button: MaterialButton) {
        button.backgroundTintList = ColorStateList.valueOf(accent)
        button.setTextColor(SvtfsAccent.foregroundFor(accent))
    }

    companion object {
        private const val STATE_FRESH = "fresh"

        /** Whether the user is looking at this window now, so news need not be announced over it. */
        @Volatile
        var inFront = false
            private set

        fun intent(context: Context) = Intent(context, NotificationsActivity::class.java)

        /**
         * Carries on from a tap on a notification that Firebase drew itself. Such a tap only opens
         * the app, naming the message in [launch]. Opens the link the announcement carries, as a tap
         * does when the app draws the notification, or else this window.
         */
        fun openTapped(context: Context, launch: Intent) {
            // Coming back from the recent apps repeats the intent of the first time.
            if (launch.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
            val id = launch.getStringExtra(EXTRA_FIREBASE_MESSAGE_ID) ?: return
            val announcement = AnnouncementStore.find(context, id) ?: return
            context.startActivity(intent(context))
            announcement.url?.let { openAnnouncementLink(context, it) }
        }

        /** Set by Firebase on the intent of every notification it draws. */
        private const val EXTRA_FIREBASE_MESSAGE_ID = "google.message_id"
    }
}

/** Opens the page an announcement leads to. The history lets through only web and Play addresses. */
internal fun openAnnouncementLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        Notice.error(context, R.string.playlist_shortcut_open_failed)
    }
}
