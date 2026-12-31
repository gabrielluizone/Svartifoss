package com.svartifoss.snfell.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Pins what the toolbar's bell, the window behind it and the announcement history depend on across
 * files. The first group is the important one: an announcement the app did not see arrive leaves no
 * trace of the failure, only a history with a hole in it.
 */
class NotificationCenterContractTest {

    private fun repoFile(path: String): File {
        listOf(File(path), File("../$path")).forEach { if (it.exists()) return it }
        fail("Not found from either module dir or repo root: $path")
        error("unreachable")
    }

    private val res get() = repoFile("mobile/src/main/res")
    private val manifest get() = repoFile("mobile/src/main/AndroidManifest.xml").readText()

    private fun source(path: String) = repoFile("mobile/src/main/java/com/svartifoss/snfell/$path").readText()

    private fun strings(file: File): Map<String, String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                .getElementsByTagName("string")
        return (0 until nodes.length).associate {
            val node = nodes.item(it)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }

    private fun metaData(name: String): String? =
            Regex("<meta-data\\s+android:name=\"$name\"\\s+android:value=\"([^\"]*)\"").find(manifest)?.groupValues?.get(1)

    /** Firebase calls onMessageReceived only with the app on screen; see AnnouncementMessagingService. */
    @Test
    fun announcementsAreRecordedWhereEveryMessagePasses() {
        val service = source("notifications/AnnouncementMessagingService.kt")
        val body = service.substringAfter("override fun handleIntent").substringBefore("override fun onMessageReceived")
        val record = body.indexOf("AnnouncementStore.record(")
        assertTrue("handleIntent no longer keeps the announcement", record >= 0)
        assertTrue("it has to be kept before Firebase shows it, or a quick tap finds nothing",
                record < body.lastIndexOf("super.handleIntent(intent)"))
    }

    @Test
    fun playServicesDoesNotDrawAnnouncementsInTheAppsPlace() {
        assertEquals("false", metaData("firebase_messaging_notification_delegation_enabled"))
        assertTrue("an existing install reads the manifest's choice only once and has to be told",
                source("notifications/AnnouncementNotifications.kt").contains("setNotificationDelegationEnabled(false)"))
    }

    @Test
    fun inAppMessagesFollowTheAnnouncementSwitch() {
        assertEquals("false", metaData("firebase_inapp_messaging_auto_data_collection_enabled"))
        assertTrue(source("notifications/AnnouncementNotifications.kt").contains("InAppMessages.follow(enabled)"))
    }

    /** The other half of the library draws the messages in Google's look, and would win. */
    @Test
    fun inAppMessagesAreDrawnByTheApp() {
        val build = repoFile("mobile/build.gradle").readText()
        assertTrue(build.contains("implementation libs.google.firebase.inappmessaging\n"))
        assertFalse(repoFile("libs.toml").readText().contains("firebase-inappmessaging-display"))
    }

    /** In-App Messaging starts with the process and throws on a key that does not look like one. */
    @Test
    fun aBuildWithThePlaceholderSettingsStillOpens() {
        val key = Regex("\"current_key\":\\s*\"([^\"]*)\"")
                .find(repoFile(".github/ci/google-services.placeholder.json").readText())!!.groupValues[1]
        assertTrue("$key would crash every CI build of the app on opening", Regex("A[\\w-]{38}").matches(key))
    }

    /** They hold what the developer wrote and what was read, which belong on this phone. */
    @Test
    fun theHistoryStaysOnThePhone() {
        val store = source("notifications/AnnouncementStore.kt")
        assertTrue("must use a file of its own", store.contains("getSharedPreferences(PREFS"))
        assertFalse("the default preferences are mirrored to the watch", store.contains("getDefaultSharedPreferences"))
        assertTrue("a backup would carry it to another phone", manifest.contains("android:allowBackup=\"false\""))
    }

    @Test
    fun theBellStandsWithTheOtherActions() {
        val menu = File(res, "menu/toolbar_main.xml").readText()
        val places = listOf("menu_search_settings", "menu_community_themes", "menu_notifications", "menu_help")
                .map { menu.indexOf("@+id/$it\"") }
        assertTrue("an action is missing from the toolbar: $places", places.none { it < 0 })
        assertEquals("search, store, bell, help", places.sorted(), places)
        assertTrue(menu.contains("@drawable/ic_notifications\""))
    }

    /** It followed the user through every tab, which is what the bell replaced. */
    @Test
    fun nothingIsFixedOverTheTabs() {
        val bar = File(res, "layout/activity_main.xml").readText()
                .substringAfter("<com.google.android.material.appbar.AppBarLayout")
                .substringBefore("</com.google.android.material.appbar.AppBarLayout>")
        assertFalse(bar.contains("error_service_not_enabled"))
        assertFalse(bar.contains("notification_access_banner"))
        assertTrue("the missing access has to be said somewhere",
                source("view/notifications/NotificationsActivity.kt").contains("R.string.error_service_not_enabled"))
    }

    @Test
    fun theWindowIsNotOpenToOtherApps() {
        val declaration = Regex("<activity[^>]*\\.view\\.notifications\\.NotificationsActivity[^>]*/>").find(manifest)
        assertTrue("NotificationsActivity must be declared in the main manifest", declaration != null)
        assertTrue(declaration!!.value.contains("android:exported=\"false\""))
    }

    /** Texts of notifications_strings.xml that are only in English for now, to be translated together. */
    private val pendingTranslation = emptySet<String>()

    @Test
    fun everyLocaleCarriesEveryText() {
        val base = strings(File(res, "values/notifications_strings.xml")) - pendingTranslation
        val folders = res.listFiles { f ->
            f.isDirectory && f.name.startsWith("values-") && File(f, "strings.xml").exists()
        }!!.sortedBy { it.name }
        assertTrue("found no translated locales; the test would pass vacuously", folders.size >= 40)
        folders.forEach { folder ->
            val file = File(folder, "notifications_strings.xml")
            assertTrue("${folder.name} has no notifications_strings.xml", file.exists())
            val translated = strings(file)
            assertEquals("${folder.name} must define exactly the base texts", base.keys, translated.keys - pendingTranslation)
            translated.forEach { (key, text) -> assertTrue("${folder.name}/$key is empty", text.isNotBlank()) }
        }
    }
}
