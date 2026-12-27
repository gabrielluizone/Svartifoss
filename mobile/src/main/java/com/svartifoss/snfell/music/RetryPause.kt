package com.svartifoss.snfell.music

/**
 * Spaces out the tries for a picture that does not arrive. The first pause is [firstMs], each one
 * after it is twice as long, and none is longer than [longestMs].
 *
 * The caller asks on every change the player reports, which some players do once a second. A
 * connection that was gone for a moment is tried again almost at once, while an address that never
 * answers costs one request a minute instead of sixty.
 */
internal class RetryPause(private val firstMs: Long, private val longestMs: Long) {
    private var address: String? = null
    private var pauseMs = firstMs
    private var nextTryAt = 0L

    /** Whether [address] may be asked for now. A yes counts as a try. Another address starts over. */
    fun mayTry(address: String, now: Long): Boolean {
        if (address != this.address) {
            this.address = address
            pauseMs = firstMs
        } else if (now < nextTryAt) {
            return false
        }
        nextTryAt = now + pauseMs
        pauseMs = (pauseMs * 2).coerceAtMost(longestMs)
        return true
    }
}
