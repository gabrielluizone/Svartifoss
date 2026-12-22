package com.svartifoss.snfell.config

import com.svartifoss.snfell.music.StreamingService

/** One installed app that answers media buttons, as the package manager describes it. */
data class PlayerCandidate(
        val packageName: String,
        /** Shipped with the phone rather than installed by its owner. */
        val preinstalled: Boolean,
        /** Has an icon in the launcher, so its owner can open it. */
        val launchable: Boolean,
        val category: PlayerCategory,
        /** Publishes a media library or session service, as players do for Android Auto. */
        val publishesLibrary: Boolean
)

/** The category an app declares in its manifest, reduced to what matters here. */
enum class PlayerCategory { AUDIO, UNDECLARED, OTHER }

/**
 * Which of a phone's apps a new install offers as music players.
 *
 * Answering media buttons is not enough to be one: browsers, messengers and video apps all do. An
 * app counts when it is one of the services Svartifoss already knows by name, when it declares
 * itself an audio app, or when it publishes a media library without declaring to be something else
 * (messengers do publish one, for voice messages).
 *
 * What the owner installed comes before what the phone came with, because a preinstalled player is
 * often one nobody opens.
 */
object DefaultPlayers {

    /** Apps that pass every test above and still are not where somebody's music is. */
    private val NEVER_A_DEFAULT = setOf(
            "com.svartifoss.snfell",
            "com.google.android.googlequicksearchbox",
            "com.google.android.projection.gearhead",
            "com.google.android.youtube")

    private val KNOWN_SERVICES: List<String> = StreamingService.entries.mapNotNull { it.packageName }

    fun rank(candidates: Collection<PlayerCandidate>): List<PlayerCandidate> =
            candidates
                    .distinctBy { it.packageName }
                    .filter(::isPlayer)
                    .sortedWith(
                            compareBy(
                                    { if (it.packageName in KNOWN_SERVICES) 0 else 1 },
                                    { if (it.preinstalled) 1 else 0 },
                                    { KNOWN_SERVICES.indexOf(it.packageName) },
                                    { if (it.category == PlayerCategory.AUDIO) 0 else 1 },
                                    { it.packageName }))

    private fun isPlayer(app: PlayerCandidate): Boolean {
        if (!app.launchable || app.packageName in NEVER_A_DEFAULT) return false
        return app.packageName in KNOWN_SERVICES ||
                app.category == PlayerCategory.AUDIO ||
                (app.category == PlayerCategory.UNDECLARED && app.publishesLibrary)
    }
}
