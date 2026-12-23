package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Test

class LargeCoverUrlTest {
    @Test
    fun `a YouTube cover is tried in its larger sizes first`() {
        assertEquals(listOf(
                "https://i.ytimg.com/vi/abc/maxresdefault.jpg",
                "https://i.ytimg.com/vi/abc/sddefault.jpg",
                "https://i.ytimg.com/vi/abc/hqdefault.jpg"),
                LargeCoverUrl.candidates("https://i.ytimg.com/vi/abc/hqdefault.jpg"))
    }

    @Test
    fun `any other address is used as published`() {
        val spotify = "https://image-cdn-ak.spotifycdn.com/image/ab67616d00001e02"
        assertEquals(listOf(spotify), LargeCoverUrl.candidates(spotify))
        val signed = "https://i.ytimg.com/vi/abc/hqdefault.jpg?sqp=x&rs=y"
        assertEquals(listOf(signed), LargeCoverUrl.candidates(signed))
    }
}
