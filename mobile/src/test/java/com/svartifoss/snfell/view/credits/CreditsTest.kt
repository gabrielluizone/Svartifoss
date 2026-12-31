package com.svartifoss.snfell.view.credits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CreditsTest {

    @Test
    fun initialsTakeTheFirstAndLastWord() {
        assertEquals("FK", CreditInitials.of("Filip Kvasnak"))
        assertEquals("SG", CreditInitials.of("  Sean   Gatz "))
        assertEquals("AF", CreditInitials.of("Alexander Middle Fastovets"))
        assertEquals("C", CreditInitials.of("chmyphotography"))
        assertEquals("L", CreditInitials.of("LRCLIB"))
        assertEquals("?", CreditInitials.of(" "))
    }

    @Test
    fun bundledPicturesAreSmallAndInTheApp() {
        // The screen works offline and contacts no one: its pictures ship in the app, kept small.
        val pictures = listOf("credit_matejdro", "credit_music_center").map {
            File("src/main/res/drawable-nodpi/$it.webp")
        }
        pictures.forEach { picture ->
            assertTrue("${picture.name} is missing", picture.isFile)
            assertTrue("${picture.name} should stay under 20 KB", picture.length() < 20 * 1024)
        }
        val source = File("src/main/java/com/svartifoss/snfell/view/credits/CreditsActivity.kt").readText()
        assertTrue("Credits should not load pictures from the network",
                listOf("openConnection", "Glide", "Picasso", "coil", "URL(").none(source::contains))
    }
}
