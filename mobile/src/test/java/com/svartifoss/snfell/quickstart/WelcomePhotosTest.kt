package com.svartifoss.snfell.quickstart

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The welcome screen's photos, their files and their credits are kept in three places that nothing
 * else ties together: [WelcomeSlideshow.photos], `res/drawable-nodpi/welcome_photo_*.webp` and
 * `licenses/unsplash/README.md`. A photo without a file is never shown, a file without an entry is
 * dead weight in the APK, and a photo without its row is used without its credit on record.
 */
class WelcomePhotosTest {

    private val files = File("src/main/res/drawable-nodpi")
            .listFiles { file -> file.name.startsWith("welcome_photo_") }
            .orEmpty()

    @Test
    fun `every photo has its file and every file its photo`() {
        val keys = WelcomeSlideshow.photos.map { it.key }.toSet()
        val onDisk = files.map { it.name.removePrefix("welcome_photo_").substringBefore('.') }.toSet()
        assertEquals(keys, onDisk)
        assertTrue("Ship the photos as WebP", files.all { it.extension == "webp" })
    }

    @Test
    fun `the photos stay light`() {
        // Six photos came to under 600 KB; a photo of over 250 KB was saved at the wrong size.
        files.forEach { assertTrue("${it.name} is ${it.length()} bytes", it.length() < 250_000) }
    }

    @Test
    fun `every photo is credited in the licences`() {
        val credits = resolve("licenses/unsplash/README.md").readText()
        WelcomeSlideshow.photos.forEach { photo ->
            val row = credits.lines().firstOrNull { it.startsWith("| ${photo.key} |") }
            assertTrue("${photo.key} has no row in licenses/unsplash/README.md", row != null)
            assertTrue("${photo.key}: credit to ${photo.photographer}", photo.photographer.displayName in row!!)
            assertTrue("${photo.key}: photo ${photo.unsplashId}", photo.unsplashId in row)
        }
    }

    private fun resolve(relative: String): File =
            listOf(File(relative), File("../$relative")).firstOrNull(File::exists) ?: File(relative)
}
