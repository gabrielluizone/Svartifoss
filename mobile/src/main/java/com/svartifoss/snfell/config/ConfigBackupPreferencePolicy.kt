package com.svartifoss.snfell.config

import com.svartifoss.snfell.common.MiscPreferences

/**
 * Keeps a config backup forward-compatible: every supported value in the app's default preference
 * file is preserved automatically. The user chooses whether even local consent, prompts and
 * one-shot migration/update state should travel with the backup on the selection screen.
 *
 * The one exception is a credential. A backup is a file people move between phones, send to
 * themselves and attach when they ask for help, so a key belonging to the user does not go into one
 * and is not taken from one either.
 */
internal object ConfigBackupPreferencePolicy {
    /**
     * The YouTube key the user may paste. The setting's own text and the privacy policy both say it
     * stays on this phone and never enters a backup.
     */
    private val NEVER_IN_A_BACKUP = setOf(MiscPreferences.YOUTUBE_DATA_API_KEY.key)

    fun shouldExport(key: String, value: Any?): Boolean =
            shouldRestore(key) && isSupportedValue(value)

    fun shouldRestore(key: String): Boolean = key !in NEVER_IN_A_BACKUP

    fun isSupportedValue(value: Any?): Boolean = when (value) {
        is Boolean, is String, is Int, is Long, is Float -> true
        is Set<*> -> value.all { it is String }
        else -> false
    }
}
