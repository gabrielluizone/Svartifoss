package com.svartifoss.snfell.view.credits

import com.svartifoss.snfell.quickstart.WelcomeSlideshow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CreditsTest {

    @Test
    fun eachPhotographerHasOnePortraitAndOneCredit() {
        val people = WelcomeSlideshow.photos.map { it.photographer }.distinct()
        assertEquals(5, people.size)
        assertEquals(people.size, people.map { it.portrait }.distinct().size)
    }

    @Test
    fun onlyPortraitsStartAtTheTopOfTheTitle() {
        for (row in listOf("pref_item", "pref_item_avatar")) {
            val xml = File("src/main/res/layout/$row.xml").readText()
            assertTrue(row, xml.contains("<com.svartifoss.snfell.view.IconRowLayout"))
            assertTrue(row, xml.contains("@android:id/icon"))
            assertTrue(row, xml.contains("@android:id/title"))
            assertEquals(row, row == "pref_item_avatar", xml.contains("app:alignIconToTitleTop=\"true\""))
        }
    }

    @Test
    fun bundledPicturesAreSmallAndInTheApp() {
        // The screen works offline and contacts no one: its pictures ship in the app, kept small.
        val profiles = WelcomeSlideshow.photos.map { "credit_" + it.photographer.name.lowercase() }.distinct()
        val pictures = (profiles + listOf("credit_matejdro", "credit_music_center")).map {
            File("src/main/res/drawable-nodpi/$it.webp")
        } + File("src/main/res/drawable-nodpi/credit_lrclib.png")
        pictures.forEach { picture ->
            assertTrue("${picture.name} is missing", picture.isFile)
            assertTrue("${picture.name} should stay under 20 KB", picture.length() < 20 * 1024)
        }
        val source = File("src/main/java/com/svartifoss/snfell/view/credits/CreditsActivity.kt").readText()
        assertTrue("Credits should not load pictures from the network",
                listOf("openConnection", "Glide", "Picasso", "coil", "URL(").none(source::contains))
    }
}
