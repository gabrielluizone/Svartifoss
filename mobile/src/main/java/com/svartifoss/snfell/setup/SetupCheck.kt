package com.svartifoss.snfell.setup

/** What the phone knows about the watch, from the nodes the Data Layer reports. */
internal enum class WatchLink {
    /** Not answered yet: a watch that was asleep takes a moment to show up. */
    LOOKING,
    NO_WATCH,

    /** A watch is connected and does not have the app. */
    NO_APP,

    /** The app is on a watch that is out of reach. */
    AWAY,
    READY;

    companion object {
        fun of(connectedNodes: Int, nodesWithApp: Int, reachableWithApp: Int): WatchLink = when {
            reachableWithApp > 0 -> READY
            // Before "away": the watch on the wrist now is the one that needs the app, whatever an
            // older one in a drawer has.
            connectedNodes > 0 -> NO_APP
            nodesWithApp > 0 -> AWAY
            else -> NO_WATCH
        }
    }
}

/**
 * The chain a new install has to complete before the watch shows any music, and where it stands:
 * the access without which the app sees no player, the app on the watch, and a song that is really
 * on the watch's screen. Every link used to fail in silence, on the other device.
 *
 * Pure, so the order and the wording of each state can be tested. [SetupCheckActivity] reads the
 * inputs and draws the answer.
 */
internal object SetupCheck {

    enum class Step { ACCESS, WATCH, NOTIFICATIONS, MUSIC }

    /** What a step says. Each one is a sentence of its own on the screen. */
    enum class Status(val done: Boolean = false) {
        ACCESS_MISSING,

        /** Asked once and still off, in a build Android may have restricted. */
        ACCESS_RESTRICTED,
        ACCESS_ON(done = true),
        WATCH_LOOKING,
        WATCH_NONE,
        WATCH_NO_APP,
        WATCH_AWAY,
        WATCH_READY(done = true),
        NOTIFICATIONS_OFF,
        NOTIFICATIONS_ON(done = true),

        /** An earlier step is missing, so asking for music now would only fail. */
        MUSIC_NOT_YET,
        MUSIC_NOTHING_PLAYING,
        MUSIC_PLAYING,
        MUSIC_ON_WATCH(done = true)
    }

    data class Input(
            val accessGranted: Boolean,
            /** The user has already been to the access screen from here. */
            val accessTried: Boolean,
            /** Sideloaded on Android 13 or later, where the access can be greyed out. */
            val mayBeRestricted: Boolean,
            val watch: WatchLink,
            /** Null where Android does not ask for it (before 13). */
            val notificationsAllowed: Boolean?,
            val playing: Boolean,
            /** The watch says that one of the app's screens is open on it. */
            val watchScreenOpen: Boolean
    )

    fun steps(input: Input): List<Pair<Step, Status>> = listOfNotNull(
            Step.ACCESS to when {
                input.accessGranted -> Status.ACCESS_ON
                input.accessTried && input.mayBeRestricted -> Status.ACCESS_RESTRICTED
                else -> Status.ACCESS_MISSING
            },
            Step.WATCH to when (input.watch) {
                WatchLink.LOOKING -> Status.WATCH_LOOKING
                WatchLink.NO_WATCH -> Status.WATCH_NONE
                WatchLink.NO_APP -> Status.WATCH_NO_APP
                WatchLink.AWAY -> Status.WATCH_AWAY
                WatchLink.READY -> Status.WATCH_READY
            },
            input.notificationsAllowed?.let {
                Step.NOTIFICATIONS to if (it) Status.NOTIFICATIONS_ON else Status.NOTIFICATIONS_OFF
            },
            Step.MUSIC to when {
                !input.accessGranted || input.watch != WatchLink.READY -> Status.MUSIC_NOT_YET
                !input.playing -> Status.MUSIC_NOTHING_PLAYING
                input.watchScreenOpen -> Status.MUSIC_ON_WATCH
                else -> Status.MUSIC_PLAYING
            }
    )

    /** Whether music reaches the watch. The notifications are optional and do not count. */
    fun complete(steps: List<Pair<Step, Status>>): Boolean =
            steps.all { (step, status) -> status.done || step == Step.NOTIFICATIONS }
}
