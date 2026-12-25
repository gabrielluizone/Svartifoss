package com.svartifoss.snfell.music

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SharedWorkTest {
    @Test
    fun theRowsOfAnAlbumDownloadTheirCoverOnce() = runTest {
        var downloads = 0
        val covers = SharedWork<String?>(backgroundScope)
        val rows = List(20) { async { covers.get("sleeve") { downloads++; delay(500); "cover" } } }
        assertEquals(List(20) { "cover" }, rows.awaitAll())
        assertEquals(1, downloads)
    }

    @Test
    fun aRowThatGivesUpTakesNothingFromTheOthers() = runTest {
        val covers = SharedWork<String?>(backgroundScope)
        val impatient = async { withTimeoutOrNull(100) { covers.get("sleeve") { delay(500); "cover" } } }
        runCurrent()
        val patient = async { covers.get("sleeve") { error("asked for twice") } }
        assertNull(impatient.await())
        assertEquals("cover", patient.await())
    }

    @Test
    fun aFailureIsNotRemembered() = runTest {
        val covers = SharedWork<String?>(backgroundScope)
        assertNull(covers.get("sleeve") { null })
        assertEquals("cover", covers.get("sleeve") { "cover" })
    }
}
