package com.svartifoss.snfell.config

import com.svartifoss.snfell.proto.WatchInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchReportsTest {
    private fun report(time: Long, version: String? = null): ByteArray =
            WatchInfo.newBuilder().setTime(time).setRoundWatch(true).setDisplayDensity(2f)
                    .setDisplayWidth(400).setDisplayHeight(400)
                    .apply { if (version != null) appVersionName = version }
                    .build().toByteArray()

    @Test
    fun newestValidWatchSuppliesBothVersionAndIconsRegardlessOfBatchOrder() {
        val items = listOf(report(5, "old"), null, report(8, "current"), byteArrayOf(1), report(6))
        val latest = newestWatchReport(items.indices.asIterable()) { items[it] }!!
        assertEquals(2, latest.source)
        assertEquals("current", latest.info.appVersionName)
        assertEquals(8L, latest.info.time)
        assertNull(newestWatchReport(listOf(null, byteArrayOf(1))) { it })
        assertNull(newestWatchReport(emptyList<ByteArray>()) { it })
    }

    @Test
    fun anOlderWatchVersionDoesNotSubstituteForAMissingVersionOnTheCurrentWatch() {
        val latest = newestWatchReport(listOf(report(4, "old"), report(6))) { it }!!
        assertEquals(false, latest.info.hasAppVersionName())
    }

    @Test
    fun repeatedHardwareReportsReuseThePicturesAndPublishOnceWhenReady() = runTest {
        val cache = WatchButtonIcons<String>()
        val reads = mutableListOf<Int>()
        val frames = mutableListOf<Map<Int, String>>()
        val assets = mapOf(1 to "a", 2 to "a", 3 to "b")
        cache.update(assets, {
            reads += it
            "icon$it"
        }, frames::add)
        val shown = mapOf(1 to "icon1", 2 to "icon1", 3 to "icon3")
        assertEquals(listOf(emptyMap(), shown), frames)
        assertEquals(listOf(1, 3), reads)
        frames.clear()
        cache.update(assets, { error("read the same icon again") }, frames::add)
        assertEquals(listOf(shown), frames)
    }

    @Test
    fun absentIdentifiersDoNotConflateUnrelatedImages() = runTest {
        val cache = WatchButtonIcons<String>()
        val assets = mapOf(1 to null, 2 to "", 3 to null)
        val reads = mutableListOf<Int>()
        repeat(2) {
            cache.update(assets, { code ->
                reads += code
                "icon$code"
            }) {}
        }
        assertEquals(listOf(1, 2, 3, 1, 2, 3), reads)
    }

    @Test
    fun replacingAButtonNeverShowsThePreviousPictureAndMissingIconsCanRetry() = runTest {
        val cache = WatchButtonIcons<String>()
        val frames = mutableListOf<Map<Int, String>>()
        cache.update(mapOf(1 to "a", 2 to "b"), { "old$it" }) {}
        cache.update(mapOf(1 to "new", 2 to "b"), { null }, frames::add)
        assertEquals(listOf(mapOf(2 to "old2")), frames)
        cache.update(mapOf(1 to "new"), { "new$it" }, frames::add)
        assertEquals(mapOf(1 to "new1"), frames.last())
        cache.update(emptyMap(), { error("nothing to load") }, frames::add)
        assertEquals(emptyMap<Int, String>(), frames.last())
    }

    @Test
    fun aLateReadCannotReplaceTheNewWatchOrItsCache() = runTest {
        val cache = WatchButtonIcons<String>()
        val frames = mutableListOf<Map<Int, String>>()
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<String>()
        val slow = launch {
            cache.update(mapOf(1 to "old"), {
                started.complete(Unit)
                withContext(NonCancellable) { finish.await() }
            }, frames::add)
        }
        started.await()
        slow.cancel()
        cache.update(mapOf(1 to "new"), { "current" }, frames::add)
        finish.complete("stale")
        slow.join()
        assertEquals(mapOf(1 to "current"), frames.last())
        cache.update(mapOf(1 to "new"), { error("lost the current cache") }, frames::add)
    }
}
