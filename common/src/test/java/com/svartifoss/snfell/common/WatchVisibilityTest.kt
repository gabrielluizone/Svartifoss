package com.svartifoss.snfell.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchVisibilityTest {
    @Test
    fun bothAnswersSurviveTheTrip() {
        assertTrue(WatchVisibility.decode(WatchVisibility.encode(true)))
        assertFalse(WatchVisibility.decode(WatchVisibility.encode(false)))
    }

    @Test
    fun anythingButAClearNoReadsAsOpen() {
        assertTrue(WatchVisibility.decode(null))
        assertTrue(WatchVisibility.decode(ByteArray(0)))
        assertTrue(WatchVisibility.decode(byteArrayOf(7)))
    }

    /** `/Messages` has a manifest listener on the phone: a report there would start the process of
     *  a phone that is playing nothing. */
    @Test
    fun aReportCannotStartThePhoneApp() {
        assertFalse(CommPaths.MESSAGE_WATCH_VISIBILITY.startsWith("/Messages"))
    }
}
