package com.svartifoss.snfell.music

/**
 * Whether any connected watch has one of this app's screens open, from what the watches report
 * (`CommPaths.MESSAGE_WATCH_VISIBILITY`, and the payload of `MESSAGE_WATCH_OPENED`).
 *
 * With music playing the watch stays connected all day and is looked at for a few minutes of it, so
 * most of what a track change sends is drawn by nobody: the queue with its covers, and the first of
 * the two copies of the state. [visible] is what lets the phone leave those out.
 *
 * A watch counts as looking until it says otherwise. A build older than the message never says, a
 * restarted service has not heard yet, and wrongly believing "nobody is looking" shows somebody an
 * old queue, while the opposite mistake costs only what was always spent.
 *
 * Main thread only.
 */
internal class WatchScreens {
    private val reported = HashMap<String, Boolean>()

    /** False only when every watch heard from has said that none of its screens is open. */
    val visible: Boolean
        get() = reported.isEmpty() || reported.values.any { it }

    /** Records [node]'s report. True when this is the moment somebody started looking. */
    fun report(node: String, screenOpen: Boolean): Boolean {
        val before = visible
        reported[node] = screenOpen
        return !before && visible
    }

    /** The watch app closed, so what it last said no longer describes anything. */
    fun forget(node: String) {
        reported.remove(node)
    }
}
