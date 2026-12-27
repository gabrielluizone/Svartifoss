package com.svartifoss.snfell.watch.theme

import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The menus around the new layouts, in a font the watch may still have to get from the phone. */
class SceneFontFamiliesTest {

    /** Compose keeps what it loaded for a family under that family, and asks again for another. */
    @Test
    fun theFontIsLoadedAgainOnlyWhenWhatIsShownChanges() {
        val waiting = sceneFontFamily("oswald", GoogleSansFamily)
        assertEquals(waiting, sceneFontFamily("oswald", GoogleSansFamily))
        assertEquals(waiting.hashCode(), sceneFontFamily("oswald", GoogleSansFamily).hashCode())
        assertNotEquals(waiting, sceneFontFamily("oswald", InterFamily))
        assertNotEquals(waiting, sceneFontFamily("acme", GoogleSansFamily))
        assertEquals(sceneFontFamily("outfit"), sceneFontFamily("outfit"))
    }

    /** A menu that is open while its font arrives has to notice. */
    @Test
    fun aFontOnItsWayIsWatchedFor() {
        fun observed(resolve: () -> Unit) = mutableSetOf<Any>().apply {
            Snapshot.observe(readObserver = { add(it) }, block = resolve)
        }
        val arrivals = observed { FetchedFonts.fontFamily("oswald") }
        assertTrue(arrivals.isNotEmpty())
        assertEquals(arrivals, observed { sceneFontFamily("oswald") })
    }
}
