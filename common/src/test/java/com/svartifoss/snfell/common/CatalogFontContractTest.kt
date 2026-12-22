package com.svartifoss.snfell.common

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogFontContractTest {
    @Test
    fun `only families the watch cannot draw are asked for, the screen's first`() {
        val settings = mapOf(
                "wear_font@poster" to "vollkorn",
                "wear_title_font@poster" to "follow",
                "wear_font@studio" to "lora",
                "wear_clock_font@studio" to "vollkorn",
                "wear_font@artist" to "inter",
                "wear_font@classic" to "roboto",
                "wear_lyrics_font@classic" to "user_font",
                "wear_font_flex_width@studio" to "teko",
                "wear_queue_style@studio" to "play")
        assertEquals(listOf("lora", "vollkorn"),
                CatalogFontContract.wanted(settings, "studio").sorted())
        assertEquals("lora", CatalogFontContract.wanted(settings - "wear_clock_font@studio", "studio").first())
        assertEquals("vollkorn", CatalogFontContract.wanted(settings, "poster").first())
    }

    @Test
    fun `a request survives the trip and drops what is not a family`() {
        val keys = listOf("lora", "noto_sans")
        assertEquals(keys, CatalogFontContract.decodeRequest(CatalogFontContract.encodeRequest(keys)))
        assertEquals(listOf("lora"),
                CatalogFontContract.decodeRequest("../secret\nlora\nlora\ninter\n".toByteArray()))
        assertEquals(emptyList<String>(), CatalogFontContract.decodeRequest(null))
        assertArrayEquals(ByteArray(0), CatalogFontContract.encodeRequest(emptyList()))
    }

    @Test
    fun `an item names its family only under this revision`() {
        assertEquals("lora", CatalogFontContract.keyFrom(CatalogFontContract.pathFor("lora")))
        assertNull(CatalogFontContract.keyFrom("${CommPaths.DATA_CATALOG_FONT_PREFIX}/0/lora"))
        assertNull(CatalogFontContract.keyFrom("${CommPaths.DATA_CATALOG_FONT_PREFIX}/1/../lora"))
        assertNull(CatalogFontContract.keyFrom(CatalogFontContract.pathFor("inter")))
        assertNull(CatalogFontContract.keyFrom(null))
        assertFalse(CatalogFontContract.isFetched("a/b"))
        assertTrue(CatalogFontContract.isFetched("press_start_2p"))
    }
}
