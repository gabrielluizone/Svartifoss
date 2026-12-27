package com.svartifoss.snfell.watch.view

/**
 * Which track a screen asked the phone about, and whether it still has to ask.
 *
 * Lyrics and track details cost the phone a lookup and a trip over Bluetooth, so they are asked for
 * once per track, and only while a screen that shows them is on. A screen that comes back keeps the
 * answer it has. One that left before the answer came, or that got a failure, asks again.
 */
internal class TrackLookup<K : Any> {

    /** The track the screen is about, or null with nothing playing. */
    var key: K? = null
        private set

    private var answered = false
    private var askedThisVisit = false

    /** The screen came on. */
    fun onVisit() {
        askedThisVisit = false
    }

    /** Whether to ask about [track] now. A yes counts as asked. */
    fun shouldAsk(track: K): Boolean {
        if (track == key && (answered || askedThisVisit)) return false
        key = track
        answered = false
        askedThisVisit = true
        return true
    }

    /** Whether an answer about [track] is for this screen. One that is not [usable] is asked for
     *  again on the next visit. */
    fun accept(track: K, usable: Boolean = true): Boolean {
        // A late failure from a retry must not replace a usable answer.
        if (track != key || (answered && !usable)) return false
        answered = usable
        return true
    }

    fun forget() {
        key = null
        answered = false
    }
}
