package com.svartifoss.snfell.config

import com.svartifoss.snfell.music.StreamingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which apps a new install offers as music players, and in which order. */
class DefaultPlayersTest {

    private fun app(
            packageName: String,
            preinstalled: Boolean = false,
            launchable: Boolean = true,
            category: PlayerCategory = PlayerCategory.UNDECLARED,
            library: Boolean = false
    ) = PlayerCandidate(packageName, preinstalled, launchable, category, library)

    private fun ranked(vararg apps: PlayerCandidate) =
            DefaultPlayers.rank(apps.toList()).map { it.packageName }

    private val spotify = StreamingService.SPOTIFY.packageName!!
    private val youTubeMusic = StreamingService.YOUTUBE_MUSIC.packageName!!

    @Test
    fun `what the owner installed comes before what the phone came with`() {
        assertEquals(
                listOf(spotify, youTubeMusic),
                ranked(app(youTubeMusic, preinstalled = true), app(spotify)))
    }

    @Test
    fun `services known by name come before other players`() {
        assertEquals(
                listOf(youTubeMusic, "org.example.player"),
                ranked(
                        app("org.example.player", category = PlayerCategory.AUDIO, library = true),
                        app(youTubeMusic, preinstalled = true)))
    }

    /** Known by name, so neither a category nor a library is needed to count. */
    @Test
    fun `every streaming service the app knows is a player`() {
        StreamingService.entries.mapNotNull { it.packageName }.forEach {
            assertEquals(listOf(it), ranked(app(it)))
        }
    }

    @Test
    fun `an app that only answers media buttons is not a player`() {
        assertTrue(ranked(app("com.example.browser"), app("com.example.camera")).isEmpty())
    }

    /** Messengers publish a media library for their voice messages. */
    @Test
    fun `an app that declares another category is not a player, library or not`() {
        assertTrue(ranked(app("com.example.messenger", category = PlayerCategory.OTHER, library = true))
                .isEmpty())
    }

    @Test
    fun `an audio app needs no library and a library needs no category`() {
        assertEquals(
                listOf("a.audio", "b.library"),
                ranked(
                        app("b.library", library = true),
                        app("a.audio", category = PlayerCategory.AUDIO)))
    }

    @Test
    fun `an app with no icon is never offered`() {
        assertTrue(ranked(app(spotify, launchable = false)).isEmpty())
    }

    @Test
    fun `the app itself, the assistant, Android Auto and YouTube are never offered`() {
        assertTrue(ranked(
                app("com.svartifoss.snfell", category = PlayerCategory.AUDIO, library = true),
                app("com.google.android.googlequicksearchbox", library = true),
                app("com.google.android.projection.gearhead", library = true),
                app("com.google.android.youtube", library = true)).isEmpty())
    }

    @Test
    fun `an app with several media button receivers is one player`() {
        assertEquals(listOf(spotify), ranked(app(spotify), app(spotify)))
    }

    @Test
    fun `the order does not depend on the order the phone lists them in`() {
        val apps = listOf(
                app("z.player", library = true), app(youTubeMusic, preinstalled = true), app(spotify),
                app("a.player", library = true), app("m.audio", category = PlayerCategory.AUDIO))
        val expected = listOf(spotify, youTubeMusic, "m.audio", "a.player", "z.player")
        assertEquals(expected, DefaultPlayers.rank(apps).map { it.packageName })
        assertEquals(expected, DefaultPlayers.rank(apps.reversed()).map { it.packageName })
    }
}
