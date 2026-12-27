package com.svartifoss.snfell.view.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogFontRequestsTest {
    @Test
    fun interleavedCopiesAreAnsweredOncePerWatch() {
        val requests = CatalogFontRequests()
        assertTrue(requests.firstDelivery("a", 7))
        assertTrue(requests.firstDelivery("b", 7))
        assertFalse(requests.firstDelivery("a", 7))
        assertTrue(requests.firstDelivery("a", 8))
        assertFalse(requests.firstDelivery("b", 7))
    }

    @Test
    fun oldIdsCanBeReusedAfterTheHistoryFills() {
        val requests = CatalogFontRequests()
        repeat(33) { assertTrue(requests.firstDelivery("a", it)) }
        assertTrue(requests.firstDelivery("a", 0))
        assertFalse(requests.firstDelivery("a", 32))
    }
}
