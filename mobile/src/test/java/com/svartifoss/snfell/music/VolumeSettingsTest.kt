package com.svartifoss.snfell.music

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeSettingsTest {

    @Test
    fun theVolumeOfEveryStreamAndOutputCounts() {
        listOf("volume_music", "volume_music_speaker", "volume_music_bt_a2dp",
                "volume_music_headset", "volume_master", "VOLUME_MUSIC_USB", "mute_streams_affected",
                "volumelimit_on").forEach {
            assertTrue(it, VolumeSettings.concerns(it))
        }
    }

    @Test
    fun aChangeThatNamesNoSettingCounts() {
        assertTrue(VolumeSettings.concerns(null))
    }

    @Test
    fun theRestOfTheTableDoesNot() {
        listOf("screen_brightness", "screen_brightness_float", "screen_off_timeout",
                "accelerometer_rotation", "ringtone", "next_alarm_formatted", "font_scale",
                "haptic_feedback_enabled").forEach {
            assertFalse(it, VolumeSettings.concerns(it))
        }
    }
}
