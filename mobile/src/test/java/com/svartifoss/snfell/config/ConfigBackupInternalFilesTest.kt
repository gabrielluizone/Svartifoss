package com.svartifoss.snfell.config

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigBackupInternalFilesTest {
    @Test
    fun libraryFilesStayOutOfTheBackup() {
        assertFalse(ConfigBackup.isBackedUpInternalPath("PersistedInstallation.W0RF+MTox.json"))
        assertFalse(ConfigBackup.isBackedUpInternalPath("datastore/FirebaseHeartBeatW0RF+MTox.preferences_pb"))
        assertFalse(ConfigBackup.isBackedUpInternalPath("datastore/firebaseSessions/sessionDataStore.data"))
        assertFalse(ConfigBackup.isBackedUpInternalPath("phenotype/shared/com.google.android.gms.measurement#app.pb"))
    }

    @Test
    fun theAppsOwnFilesAreCarried() {
        assertTrue(ConfigBackup.isBackedUpInternalPath("userFont/user_font.ttf"))
        assertTrue(ConfigBackup.isBackedUpInternalPath("action_config_own_playing"))
    }
}
