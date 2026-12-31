package com.svartifoss.snfell.notifications

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.view.LayoutInflater
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.firebase.inappmessaging.FirebaseInAppMessaging
import com.google.firebase.inappmessaging.FirebaseInAppMessagingDisplay
import com.google.firebase.inappmessaging.FirebaseInAppMessagingDisplayCallbacks
import com.google.firebase.inappmessaging.FirebaseInAppMessagingDisplayCallbacks.InAppMessagingDismissType
import com.google.firebase.inappmessaging.FirebaseInAppMessagingDisplayCallbacks.InAppMessagingErrorReason
import com.google.firebase.inappmessaging.model.Action
import com.google.firebase.inappmessaging.model.BannerMessage
import com.google.firebase.inappmessaging.model.CardMessage
import com.google.firebase.inappmessaging.model.ImageOnlyMessage
import com.google.firebase.inappmessaging.model.InAppMessage
import com.google.firebase.inappmessaging.model.ModalMessage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.databinding.SheetInAppMessageBinding
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsSheet
import com.svartifoss.snfell.view.notifications.openAnnouncementLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Shows the campaigns of the console's *In-App Messaging* page, the ones that appear over the app
 * and not in the shade.
 *
 * Only Firebase's part without a screen is in the build (`firebase-inappmessaging`, not
 * `-display`): it asks for the campaigns, decides when one is due and hands it over here to be
 * drawn. So a message wears the app's own sheet, type and accent, whatever colours it was written
 * with, and lands in the announcement history like a push does.
 *
 * It waits for the main screen to be in front with nothing over it. Firebase decides when the app
 * comes to the foreground, which can be in the middle of the opening animation or of the welcome.
 */
object InAppMessages : FirebaseInAppMessagingDisplay {
    /** Time to see the screen before something covers it, like the other prompts give it. */
    private const val SETTLE_MS = 1_500L
    private const val BUSY_CHECK_MS = 500L

    private class Pending(
            val note: InAppNote,
            val actions: List<Action>,
            val callbacks: FirebaseInAppMessagingDisplayCallbacks)

    private val pending = MutableStateFlow<Pending?>(null)

    fun install() = FirebaseInAppMessaging.getInstance().setMessageDisplayComponent(this)

    /**
     * Follows the announcement switch. The manifest starts it off, so Firebase asks for nothing
     * before the choice has been read, and off it neither asks nor reports.
     */
    fun follow(enabled: Boolean) {
        val messaging = FirebaseInAppMessaging.getInstance()
        if (messaging.isAutomaticDataCollectionEnabled != enabled) {
            messaging.setAutomaticDataCollectionEnabled(enabled)
        }
        messaging.setMessagesSuppressed(!enabled)
        if (!enabled) pending.value = null
    }

    /** Called by Firebase, on the main thread. */
    override fun displayMessage(
            inAppMessage: InAppMessage, callbacks: FirebaseInAppMessagingDisplayCallbacks) {
        val received = read(inAppMessage, callbacks)
        if (received == null) {
            callbacks.displayErrorEncountered(InAppMessagingErrorReason.UNSPECIFIED_RENDER_ERROR)
            return
        }
        pending.value = received
    }

    private fun read(message: InAppMessage, callbacks: FirebaseInAppMessagingDisplayCallbacks): Pending? {
        var title: String? = null
        var body: String? = null
        val picture: String?
        val actions: List<Action>
        when (message) {
            is CardMessage -> {
                title = message.title.text
                body = message.body?.text
                picture = (message.portraitImageData ?: message.landscapeImageData)?.imageUrl
                actions = listOfNotNull(message.primaryAction, message.secondaryAction)
            }
            is ModalMessage -> {
                title = message.title.text
                body = message.body?.text
                picture = message.imageData?.imageUrl
                actions = listOfNotNull(message.action)
            }
            is BannerMessage -> {
                title = message.title.text
                body = message.body?.text
                picture = message.imageData?.imageUrl
                actions = listOfNotNull(message.action)
            }
            is ImageOnlyMessage -> {
                picture = message.imageData.imageUrl
                actions = listOfNotNull(message.action)
            }
            else -> return null
        }
        val note = InAppNote.of(
                id = message.campaignMetadata?.campaignId.orEmpty(),
                title = title,
                body = body,
                imageUrl = picture,
                actions = actions.map { it.button?.text?.text to it.actionUrl },
                passing = message is BannerMessage) ?: return null
        return Pending(note, actions, callbacks)
    }

    /** Lets messages appear over [activity] for as long as it lives. Call once, from `onCreate`. */
    fun attach(activity: AppCompatActivity) {
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                pending.collectLatest { message -> if (message != null) present(activity, message) }
            }
        }
    }

    private suspend fun present(activity: AppCompatActivity, message: Pending) {
        delay(SETTLE_MS)
        val picture = message.note.imageUrl?.let { AnnouncementImages.load(activity, it) }
        if (picture == null && message.note.title.isEmpty() && message.note.body.isEmpty()) {
            message.callbacks.displayErrorEncountered(InAppMessagingErrorReason.IMAGE_FETCH_ERROR)
            done(message)
            return
        }
        // A dialog, a sheet or the shade over the screen has its focus. This also waits out this
        // very message, when the app was left and opened again with it still on the screen.
        while (!activity.hasWindowFocus()) delay(BUSY_CHECK_MS)

        if (message.note.passing) passBy(activity, message) else openSheet(activity, message, picture)
        message.callbacks.impressionDetected()
        val appContext = activity.applicationContext
        activity.lifecycleScope.launch(Dispatchers.IO) {
            message.note.asAnnouncement(System.currentTimeMillis(),
                    appContext.getString(R.string.announcement_notification_fallback_title))
                    ?.let { AnnouncementStore.record(appContext, it) }
        }
        if (message.note.passing) done(message)
    }

    private fun done(message: Pending) = pending.compareAndSet(message, null)

    private fun press(screen: Activity, message: Pending, link: InAppNote.Link) {
        message.callbacks.messageClicked(message.actions[link.action])
        link.url?.let { openAnnouncementLink(screen, it) }
    }

    private fun passBy(activity: AppCompatActivity, message: Pending) {
        val note = message.note
        val action = (note.buttons + listOfNotNull(note.pictureLink)).firstOrNull { it.url != null }?.let { link ->
            Notice.Action(R.string.announcement_view) { screen -> press(screen, message, link) }
        }
        Notice.info(activity, note.title.ifEmpty { note.body },
                detail = note.body.takeIf { note.title.isNotEmpty() }, action = action)
    }

    private fun openSheet(activity: AppCompatActivity, message: Pending, picture: Bitmap?) {
        val note = message.note
        val dialog = BottomSheetDialog(activity)
        val sheet = SheetInAppMessageBinding.inflate(LayoutInflater.from(activity))
        val accent = SvtfsAccent.resolve(activity)

        sheet.messageImage.isVisible = picture != null
        sheet.messageImage.setImageBitmap(picture)
        if (note.title.isEmpty() && note.body.isEmpty()) {
            sheet.messageImage.contentDescription =
                    activity.getString(R.string.announcement_notification_channel)
        }
        sheet.messageTitle.isVisible = note.title.isNotEmpty()
        sheet.messageTitle.text = note.title
        sheet.messageBody.isVisible = note.body.isNotEmpty()
        sheet.messageBody.text = note.body

        // Set when the message was answered, so that closing the sheet does not count a second time.
        var answered = false
        fun answer(link: InAppNote.Link) {
            answered = true
            dialog.dismiss()
            press(activity, message, link)
        }
        fun bind(button: MaterialButton, link: InAppNote.Link?) {
            button.isVisible = link != null
            if (link == null) return
            button.text = link.label
            button.setOnClickListener { answer(link) }
        }
        note.pictureLink?.let { link -> sheet.messageImage.setOnClickListener { answer(link) } }

        bind(sheet.messagePrimary, note.buttons.firstOrNull())
        bind(sheet.messageSecondary, note.buttons.getOrNull(1))
        if (note.buttons.isEmpty()) {
            // Always a way out that can be seen, and not only the pull down.
            sheet.messagePrimary.isVisible = true
            sheet.messagePrimary.setText(android.R.string.ok)
            sheet.messagePrimary.setOnClickListener { dialog.dismiss() }
        }
        sheet.messagePrimary.backgroundTintList = ColorStateList.valueOf(accent)
        sheet.messagePrimary.setTextColor(SvtfsAccent.foregroundFor(accent))
        sheet.messageSecondary.setTextColor(
                SvtfsAccent.contrastSafe(accent, activity.getColor(R.color.svtfs_surface)))

        dialog.setContentView(sheet.root)
        val keeper = closeWith(activity, dialog)
        dialog.setOnDismissListener {
            activity.lifecycle.removeObserver(keeper)
            if (!answered) message.callbacks.messageDismissed(InAppMessagingDismissType.CLICK)
            done(message)
        }
        SvtfsSheet.show(dialog)
    }

    /**
     * Takes [dialog] down with its screen, without counting it as an answer: after a rotation the
     * message is still pending, and the new screen shows it again.
     */
    private fun closeWith(activity: AppCompatActivity, dialog: Dialog): DefaultLifecycleObserver {
        val observer = object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
        activity.lifecycle.addObserver(observer)
        return observer
    }
}
