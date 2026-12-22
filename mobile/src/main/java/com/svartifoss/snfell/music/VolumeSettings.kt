package com.svartifoss.snfell.music

/**
 * Which entries of `Settings.System` can be about the volume.
 *
 * Android has no broadcast or listener an ordinary app may use for the media volume, so
 * [MusicService] watches the table the volumes are saved in. That table also holds the screen
 * brightness, the ringtone, the rotation lock and whatever the phone's maker keeps there, and each
 * change used to ask the playing app for its volume.
 *
 * The keys cannot be listed: Android saves one per stream and output (`volume_music_speaker`,
 * `volume_music_bt_a2dp`), and makers add their own. So the test is on the word, and a change that
 * does not say which key it is about counts.
 */
internal object VolumeSettings {

    /** [key] is the setting's name, or null when the change named none. */
    fun concerns(key: String?): Boolean =
            key == null ||
                    key.contains("volume", ignoreCase = true) ||
                    key.contains("mute", ignoreCase = true)
}
