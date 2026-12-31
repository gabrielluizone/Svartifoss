package com.svartifoss.snfell.shots

import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.inappmessaging.FirebaseInAppMessagingDisplayCallbacks
import com.google.firebase.inappmessaging.FirebaseInAppMessagingDisplayCallbacks.InAppMessagingDismissType
import com.google.firebase.inappmessaging.FirebaseInAppMessagingDisplayCallbacks.InAppMessagingErrorReason
import com.google.firebase.inappmessaging.model.Action
import com.google.firebase.inappmessaging.model.BannerMessage
import com.google.firebase.inappmessaging.model.Button
import com.google.firebase.inappmessaging.model.CampaignMetadata
import com.google.firebase.inappmessaging.model.CardMessage
import com.google.firebase.inappmessaging.model.ImageData
import com.google.firebase.inappmessaging.model.InAppMessage
import com.google.firebase.inappmessaging.model.ModalMessage
import com.google.firebase.inappmessaging.model.Text
import com.svartifoss.snfell.notifications.InAppMessages
import com.svartifoss.snfell.view.mainactivity.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InAppMessagesTest {
    private val picture = "https://raw.githubusercontent.com/gabrielluizone/Svartifoss/master/docs/images/Svartifoss-4-Poster.jpg"
    private val said = mutableListOf<String>()

    private val callbacks = object : FirebaseInAppMessagingDisplayCallbacks {
        private fun say(what: String): Task<Void> { said += what; return Tasks.forResult(null) }
        override fun impressionDetected() = say("shown")
        override fun messageDismissed(dismissType: InAppMessagingDismissType) = say("dismissed")
        override fun messageClicked(action: Action) = say("clicked")
        override fun displayErrorEncountered(reason: InAppMessagingErrorReason) = say("error $reason")
    }

    private fun text(value: String): Text = Text.builder().setText(value).setHexColor("#000000").build()
    private fun action(label: String, url: String?): Action {
        val button: Button = Button.builder().setText(text(label)).setButtonHexColor("#1155CC").build()
        return Action.builder().setActionUrl(url).setButton(button).build()
    }

    private fun shell(command: String) = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(command).let { ParcelFileDescriptor.AutoCloseInputStream(it).use { s -> s.readBytes() } }

    private fun shoot(name: String) = shell("screencap -p /data/local/tmp/svtfs-inapp/$name.png")

    private fun show(message: InAppMessage) = InstrumentationRegistry.getInstrumentation()
            .runOnMainSync { InAppMessages.displayMessage(message, callbacks) }

    @Test
    fun messages() {
        shell("mkdir -p /data/local/tmp/svtfs-inapp")
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            SystemClock.sleep(6_000)
            val card = CardMessage.builder().setTitle(text("Svartifoss 5 chegou"))
                    .setBody(text("Uma grande atualização, com 21 layouts novos para o seu relógio e muito mais."))
                    .setPortraitImageData(ImageData.builder().setImageUrl(picture).build())
                    .setPrimaryAction(action("Ver as novidades", "https://github.com/gabrielluizone/Svartifoss"))
                    .setSecondaryAction(action("Agora não", null))
                    .setBackgroundHexColor("#FFFFFF").build(CampaignMetadata("card", "card", true), null)
            show(card)
            SystemClock.sleep(9_000)
            shoot("30_card")
            scenario.recreate()
            SystemClock.sleep(6_000)
            shoot("31_card_after_rotation")
            assertEquals(listOf("shown", "shown"), said)
            shell("input keyevent KEYCODE_BACK")
            SystemClock.sleep(2_000)
            shoot("32_card_closed")
            assertEquals("dismissed", said.last())
            said.clear()

            show(ModalMessage.builder().setTitle(text("Obrigado por usar o Svartifoss"))
                    .setBody(text("Conte o que achou da versão nova."))
                    .setBackgroundHexColor("#FFFFFF").build(CampaignMetadata("modal", "modal", true), null))
            SystemClock.sleep(4_000)
            shoot("33_modal")
            shell("input keyevent KEYCODE_BACK")
            SystemClock.sleep(2_000)

            show(BannerMessage.builder().setTitle(text("Temas novos na loja"))
                    .setBody(text("Dez temas feitos por outras pessoas."))
                    .setAction(Action.builder().setActionUrl("https://github.com/gabrielluizone/Svartifoss").build())
                    .setBackgroundHexColor("#FFFFFF").build(CampaignMetadata("banner", "banner", true), null))
            SystemClock.sleep(3_000)
            shoot("34_banner")
            SystemClock.sleep(6_000)
            shoot("35_bell_after")
        }
    }
}
