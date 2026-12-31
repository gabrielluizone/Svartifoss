package com.svartifoss.snfell.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InAppNoteTest {
    private val page = "https://example.com/page"
    private val picture = "https://example.com/a.png"

    private fun note(
            title: String? = "Svartifoss 5",
            body: String? = "It is here.",
            image: String? = null,
            actions: List<Pair<String?, String?>> = emptyList(),
            passing: Boolean = false
    ) = InAppNote.of("42", title, body, image, actions, passing)

    @Test
    fun `a campaign with nothing to show is refused`() {
        assertNull(note(title = null, body = null))
        assertNull(note(title = " ", body = "", image = "http://example.com/insecure.png"))
        assertNotNull(note(title = null, body = null, image = picture))
    }

    @Test
    fun `buttons keep the place Firebase knows them by`() {
        val note = note(actions = listOf(null to null, "See" to page, "Later" to null))!!
        assertEquals(listOf(
                InAppNote.Link("See", page, action = 1),
                InAppNote.Link("Later", null, action = 2)), note.buttons)
        assertNull(note.pictureLink)
    }

    @Test
    fun `there are never more than two buttons`() {
        assertEquals(listOf("a", "b"),
                note(actions = listOf("a" to page, "b" to page, "c" to page))!!.buttons.map { it.label })
    }

    @Test
    fun `an address without a label belongs to the picture`() {
        val note = note(title = null, body = null, image = picture, actions = listOf(null to page))!!
        assertTrue(note.buttons.isEmpty())
        assertEquals(InAppNote.Link("", page, action = 0), note.pictureLink)
        assertEquals(page, note.url)
    }

    @Test
    fun `a button never opens anything but the web and the store`() {
        val note = note(actions = listOf("Open" to "intent://x#Intent;end"))!!
        assertEquals(listOf(InAppNote.Link("Open", null, action = 0)), note.buttons)
        assertNull(note.url)
    }

    @Test
    fun `a banner that is only a picture is shown in full`() {
        assertTrue(note(passing = true)!!.passing)
        assertFalse(note(title = null, body = null, image = picture, passing = true)!!.passing)
    }

    /** It was on the screen, so it goes to the history without marking the bell. */
    @Test
    fun `it is kept in the history as already read`() {
        val kept = note(image = picture, actions = listOf("Later" to null, "See" to page))!!
                .asAnnouncement(now = 100L, appName = "Svartifoss")
        assertEquals(Announcement("in-app:42", "Svartifoss 5", "It is here.", page, picture, 100L, read = true), kept)
    }
}
