package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.TrackButtonJump

/** What previous and next do in one app when the user decided it. */
enum class TrackButtonMode(
        val value: String,
        /** What the choice says the app plays, if it says anything. */
        val kind: ContentKind?
) {
    TRACKS("tracks", null),
    SPEECH("speech", ContentKind.SPEECH),
    VIDEO("video", ContentKind.VIDEO);

    val jump: TrackButtonJump? get() = kind?.jump
}

/**
 * The choice made for each app, kept as `package=mode` entries of one setting. An app without an
 * entry is decided from what it is playing.
 */
object TrackButtonChoices {
    const val PREFERENCE_KEY = "track_buttons_by_app"

    fun read(stored: Set<String>): Map<String, TrackButtonMode> = stored.mapNotNull { entry ->
        val mode = TrackButtonMode.entries.firstOrNull { it.value == entry.substringAfter('=', "") }
        mode?.let { entry.substringBefore('=') to it }
    }.toMap()

    /** [stored] with [mode] for this app, or with none when it is null. */
    fun with(stored: Set<String>, packageName: String, mode: TrackButtonMode?): Set<String> {
        val others = stored.filterNot { it.substringBefore('=') == packageName }
        return (others + listOfNotNull(mode?.let { "$packageName=${it.value}" })).toSet()
    }

    /**
     * What the buttons do. A choice is followed whatever the player says about itself. Without
     * one, a player that does not offer to move inside what it plays keeps the buttons it has.
     *
     * The player's own [buttons] come next. Its jumps are done by its own amount, and one that has
     * jumps where others have previous and next gets them on the watch too, whatever it plays.
     */
    fun resolve(
            choice: TrackButtonMode?,
            seekable: Boolean,
            kind: ContentKind,
            buttons: JumpButtons? = null
    ): TrackButtonJump? {
        if (choice != null) return choice.jump
        if (!seekable) return null
        val usual = kind.jump
                ?: ContentKind.SPEECH.jump.takeIf { buttons?.insteadOfTracks == true }
                ?: return null
        return buttons?.onWatch(unless = usual) ?: usual
    }
}
