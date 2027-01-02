package com.svartifoss.snfell.common

import org.junit.Assert.*
import org.junit.Test

class CrownVolumePreferenceTest {
    @Test fun deviceStepsAreOnByDefaultAndIncludedInBackups() {
        val setting = MiscPreferences.WEAR_NATIVE_VOLUME_STEPS
        assertTrue(setting.defaultValue)
        assertEquals("wear_native_volume_steps", setting.key)
        assertEquals(1, MiscPreferences.EXPORTABLE.count { it.key == setting.key })
    }
}
