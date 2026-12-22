package com.svartifoss.snfell.view.lookup

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.music.ShortcutArtworkFetcher

/**
 * The online lookups that ship switched off, each with the question that introduces it.
 *
 * Off is what the privacy policy promises, and off without a word looks like a fault: a saved
 * playlist keeps a drawn cover, the Metadata layout has no label and no release date, and nothing
 * says that either could be filled in. So each one is offered where its result would appear, says
 * what is sent and to whom, and asks for nothing until the person says yes.
 *
 * The switch itself stays an ordinary setting under Settings -> Apps; this only leads to it. An
 * offer is answered once: whichever way it goes, [answeredKey] keeps it from being asked again, so
 * somebody who wants the lookup off is not reminded of it every time.
 */
enum class OnlineLookup(
        /** The setting that allows the lookup. */
        val enabledKey: String,
        /** Phone-local: the offer was answered. Local app state in a backup, never synced. */
        val answeredKey: String,
        @StringRes val titleRes: Int,
        @StringRes val messageRes: Int
) {
    /** Names, covers and creators of saved streaming links, and the songs of a YouTube playlist. */
    SHORTCUT_DETAILS(
            ShortcutArtworkFetcher.ENABLED_KEY,
            "online_lookup_answered_shortcuts",
            R.string.online_lookup_shortcuts_title,
            R.string.online_lookup_shortcuts_message),

    /** What the player did not publish about a track, for the Metadata layout, from MusicBrainz. */
    TRACK_DETAILS(
            MiscPreferences.METADATA_LOOKUP_ENABLED.key,
            "online_lookup_answered_track_details",
            R.string.online_lookup_tracks_title,
            R.string.online_lookup_tracks_message);

    fun isOn(context: Context): Boolean = preferences(context).getBoolean(enabledKey, false)

    /** Whether the offer should still be shown where the lookup would help. */
    fun isOffered(context: Context): Boolean = preferences(context).let {
        shouldOffer(it.getBoolean(enabledKey, false), it.getBoolean(answeredKey, false))
    }

    /** Writes the setting. Setting it either way answers the offer too. */
    fun set(context: Context, on: Boolean) {
        preferences(context).edit()
                .putBoolean(enabledKey, on)
                .putBoolean(answeredKey, true)
                .apply()
    }

    /** "Not now": the setting is left alone and the offer does not come back. */
    fun decline(context: Context) {
        preferences(context).edit().putBoolean(answeredKey, true).apply()
    }

    private fun preferences(context: Context): SharedPreferences =
            PreferenceManager.getDefaultSharedPreferences(context)

    companion object {
        /** [on] is the setting, [answered] whether the person has already said yes or no. */
        fun shouldOffer(on: Boolean, answered: Boolean): Boolean = !on && !answered
    }
}
