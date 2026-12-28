package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.TrackButtonJump

/** What a session says about the item it is playing, and what kind of app it belongs to. */
data class ContentSigns(
        val packageName: String,
        /** The app declares itself a video app in its manifest. */
        val videoApp: Boolean = false,
        /** The kind of item as Media3 publishes it in the metadata ([ContentKind.TYPE_KEY]), or 0. */
        val declaredType: Long = 0L,
        val mediaId: String = "",
        val mediaUri: String = "",
        val genre: String = "",
        /** What the player told Android the sound is. */
        val sound: Sound = Sound.UNKNOWN,
        val offersTracks: Boolean = true,
        val offersJumps: Boolean = false,
        /** The buttons that move by seconds in the player's own controls, when it draws both. */
        val jumpButtons: JumpButtons? = null,
        /** 0 when the player does not say. */
        val durationMs: Long = 0L,
        val live: Boolean = false
) {
    enum class Sound { SPEECH, FILM, UNKNOWN }
}

/** What kind of thing is playing, as far as the previous and next buttons are concerned. */
enum class ContentKind(val jump: TrackButtonJump?) {
    /** Songs: the buttons change tracks. */
    MUSIC(null),

    /**
     * Somebody talking for a long time: a podcast, an audiobook. Forward is the longer jump, as in
     * most podcast players: back is for a sentence that was missed, forward for an advertisement.
     */
    SPEECH(TrackButtonJump(backSeconds = 10, forwardSeconds = 30)),

    /** A long video. */
    VIDEO(TrackButtonJump(backSeconds = 10, forwardSeconds = 10));

    companion object {
        /** `androidx.media3.session.EXTRAS_KEY_MEDIA_TYPE_COMPAT`: the `MediaMetadata.MEDIA_TYPE_*`
         *  of an item, as a Media3 player passes it on to everybody who reads its session. */
        const val TYPE_KEY = "androidx.media3.session.EXTRAS_KEY_MEDIA_TYPE_COMPAT"

        /** Shorter videos are mostly music clips, where the next one is what people want. */
        const val LONG_VIDEO_MS = 10 * 60_000L

        /**
         * The kind of what [signs] describes, from the clearest evidence to the weakest.
         *
         * Whatever is unknown counts as music. Missing a podcast costs what it costs today, while a
         * song whose next button jumps thirty seconds is a broken button.
         */
        fun of(signs: ContentSigns): ContentKind {
            if (isSpeechApp(signs.packageName)) return SPEECH
            when (signs.declaredType) {
                TYPE_MUSIC -> return MUSIC
                TYPE_AUDIOBOOK_CHAPTER, TYPE_PODCAST_EPISODE, TYPE_NEWS -> return SPEECH
                in VIDEO_TYPES -> return videoOf(signs)
            }
            if (SPEECH_ADDRESS.containsMatchIn(signs.mediaId) ||
                    SPEECH_ADDRESS.containsMatchIn(signs.mediaUri) ||
                    signs.genre.trim().lowercase() in SPEECH_GENRES ||
                    signs.sound == ContentSigns.Sound.SPEECH) {
                return SPEECH
            }
            return when {
                signs.videoApp || signs.sound == ContentSigns.Sound.FILM -> videoOf(signs)
                // It offers to move inside what plays and not to leave it, which is how a player of
                // long things describes itself.
                signs.offersJumps && !signs.offersTracks -> SPEECH
                else -> MUSIC
            }
        }

        /** Whether [packageName] plays nothing but podcasts and audiobooks. */
        fun isSpeechApp(packageName: String): Boolean = packageName in SPEECH_APPS

        private fun videoOf(signs: ContentSigns): ContentKind =
                if (signs.live || signs.durationMs >= LONG_VIDEO_MS) VIDEO else MUSIC

        private const val TYPE_MUSIC = 1L
        private const val TYPE_AUDIOBOOK_CHAPTER = 2L
        private const val TYPE_PODCAST_EPISODE = 3L
        private const val TYPE_NEWS = 5L

        /** A video, a trailer, a film and an episode of a series. */
        internal val VIDEO_TYPES = 6L..9L

        /**
         * An address that says what it is: `spotify:episode:…`, `…/podcast/…`, or a file in the
         * Podcasts and Audiobooks folders Android sets aside. Only a whole step of the address
         * counts, so a song called "The Podcast" does not.
         */
        private val SPEECH_ADDRESS = Regex(
                "(^|[:/])(episodes?|podcasts?|audiobooks?)([:/?]|$)", RegexOption.IGNORE_CASE)

        private val SPEECH_GENRES = setOf(
                "podcast", "podcasts", "audiobook", "audiobooks", "speech", "spoken word")

        /**
         * Players of nothing but podcasts and audiobooks. Most of them publish a title and an
         * artist and not a word about what they are. Checked on Google Play on 2026-12-23.
         */
        private val SPEECH_APPS = setOf(
                "au.com.shiftyjelly.pocketcasts",
                "de.danoeh.antennapod",
                "fm.castbox.audiobook.radio.podcast",
                "com.bambuna.podcastaddict",
                "fm.player",
                "com.podbean.app.podcast",
                "com.itunestoppodcastplayer.app",
                "ait.podka",
                "com.ivoox.app",
                "com.audible.application",
                "com.google.android.apps.books",
                "ak.alizandro.smartaudiobookplayer",
                "de.ph1b.audiobook",
                "com.acmeandroid.listen",
                "app.librivox.android",
                "com.audiobookshelf.app",
                "com.overdrive.mobile.android.libby",
                "grit.storytel.app",
                "com.scribd.app.reader0",
                "com.kobobooks.android",
                "com.blinkslabs.blinkist.android")
    }
}
