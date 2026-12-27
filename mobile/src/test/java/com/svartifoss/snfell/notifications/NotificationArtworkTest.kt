package com.svartifoss.snfell.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationArtworkTest {
    @Test
    fun acceptsTheCurrentTrackEvenWhenThePlayerOmitsTheArtist() {
        assertTrue(matchesNotificationTrack("The Loneliest Star", "Thirteen Senses",
                " The Loneliest Star ", "Thirteen Senses"))
        assertTrue(matchesNotificationTrack("Title", "Artist", "title", null))
    }

    @Test
    fun rejectsAnOldNotificationOrAnotherArtistsRecording() {
        assertFalse(matchesNotificationTrack("Next", "Artist", "Previous", "Artist"))
        assertFalse(matchesNotificationTrack("Title", "Artist", "Title", "Someone else"))
        assertFalse(matchesNotificationTrack("", "Artist", "", "Artist"))
    }
}
