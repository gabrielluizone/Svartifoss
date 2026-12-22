package com.svartifoss.snfell.view.lookup

import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.config.ConfigBackup
import com.svartifoss.snfell.config.ConfigBackupSection
import com.svartifoss.snfell.config.DefaultConfigExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The lookups that ship switched off are only acceptable if something says they exist. These tests
 * keep both halves: an offer is made once and only while the lookup is off, and its words say what
 * leaves the phone and who receives it.
 */
class OnlineLookupTest {

    @Test
    fun anOfferIsMadeWhileTheLookupIsOffAndNobodyHasAnswered() {
        assertTrue(OnlineLookup.shouldOffer(on = false, answered = false))
        assertFalse(OnlineLookup.shouldOffer(on = true, answered = false))
        assertFalse(OnlineLookup.shouldOffer(on = false, answered = true))
        assertFalse(OnlineLookup.shouldOffer(on = true, answered = true))
    }

    /** An answer describes this phone's own history: it may travel in a backup as such, but must
     *  never reach a new install through the shipped defaults, or the question is never asked. */
    @Test
    fun answersAreLocalStateAndNeverShipAsDefaults() {
        for (lookup in OnlineLookup.entries) {
            assertEquals(
                    ConfigBackupSection.LOCAL_APP_STATE,
                    ConfigBackup.sectionForPreference(lookup.answeredKey))
            assertFalse(
                    "${lookup.name} must not be synced to the watch",
                    MiscPreferences.EXPORTABLE.any { it.key == lookup.answeredKey })
            assertFalse(DefaultConfigExport.shipsPreference(lookup.enabledKey))
        }
        assertFalse(ConfigBackupSection.LOCAL_APP_STATE in DefaultConfigExport.INCLUDED_SECTIONS)
    }

    @Test
    fun everyOfferSaysWhatIsSentAndWhereToChangeIt() {
        val strings = File("src/main/res/values/strings.xml").readText()
        fun text(name: String) = Regex("<string name=\"$name\">(.*?)</string>")
                .find(strings)?.groupValues?.get(1)
                ?: error("$name is missing from values/strings.xml")

        for (message in listOf("online_lookup_shortcuts_message", "online_lookup_tracks_message")) {
            assertTrue("$message does not say what is sent", "sent" in text(message))
            assertTrue("$message does not say where to change it", "Settings" in text(message))
        }
        for (service in listOf("Spotify", "YouTube", "SoundCloud", "Deezer")) {
            assertTrue(service, service in text("online_lookup_shortcuts_message"))
        }
        assertTrue("MusicBrainz" in text("online_lookup_tracks_message"))
        assertTrue("MusicBrainz" in text("online_lookup_tracks_row"))
    }
}
