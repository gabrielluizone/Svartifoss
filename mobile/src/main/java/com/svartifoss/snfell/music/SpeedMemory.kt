package com.svartifoss.snfell.music

/**
 * The speed chosen from the watch for long things, app by app, put back when the app starts the next
 * one at normal speed.
 *
 * Players differ in what they keep. A podcast player has a speed for each show and is left to it. A
 * plain player goes back to normal speed with the next video, or when it is closed, and choosing the
 * speed again is several presses on a watch.
 *
 * Songs are never touched, and neither is something that was already well under way: opening the
 * watch app must not change what somebody is listening to. Going back to normal speed in the app
 * itself ends it too, the way choosing normal speed on the watch does. Pure, pinned by
 * `SpeedMemoryTest`.
 */
internal class SpeedMemory(
        initial: Map<String, Float>,
        private val save: (Map<String, Float>) -> Unit
) {
    private var speeds: Map<String, Float> = initial

    /** The last item a decision was made for, so that each is decided once. */
    private var decidedFor: String? = null

    /** The speed that item last played at. */
    private var lastSpeed = NORMAL

    /** [speed] was chosen on the watch while [packageName] played something of this [kind]. */
    fun chosen(packageName: String, kind: ContentKind, speed: Float) {
        if (!isKeptFor(packageName, kind)) return
        change(if (speed == NORMAL) speeds - packageName else speeds + (packageName to speed))
    }

    /** The speed to set for what [packageName] is playing now, or null to leave it as it is. */
    fun speedFor(packageName: String, kind: ContentKind, playback: PlaybackReading): Float? {
        // Until it plays, the speed it is going to play at is not known. A live stream has none.
        if (!playback.playing || playback.speed <= 0f || playback.live) return null
        val before = lastSpeed
        lastSpeed = playback.speed
        val item = "$packageName|${playback.trackKey}"
        val justStarted = playback.positionMs <= JUST_STARTED_MS
        if (item == decidedFor) {
            // At the very start it is the player going back to normal speed for a next item that
            // it has not named yet.
            if (before != NORMAL && playback.speed == NORMAL && !justStarted) {
                change(speeds - packageName)
            }
            return null
        }
        decidedFor = item
        if (!isKeptFor(packageName, kind) || !justStarted || playback.speed != NORMAL) return null
        return speeds[packageName]
    }

    private fun change(updated: Map<String, Float>) {
        if (updated == speeds) return
        speeds = updated
        save(updated)
    }

    companion object {
        const val NORMAL = 1f
        const val JUST_STARTED_MS = 30_000L

        fun isKeptFor(packageName: String, kind: ContentKind): Boolean =
                kind != ContentKind.MUSIC && !ContentKind.isSpeechApp(packageName)

        fun encode(speeds: Map<String, Float>): Set<String> =
                speeds.map { (app, speed) -> "$app=$speed" }.toSet()

        fun decode(stored: Set<String>?): Map<String, Float> = stored.orEmpty().mapNotNull { entry ->
            val speed = entry.substringAfter('=', "").toFloatOrNull()?.takeIf { it in 0.1f..8f }
            speed?.let { entry.substringBefore('=') to it }
        }.toMap()
    }
}
