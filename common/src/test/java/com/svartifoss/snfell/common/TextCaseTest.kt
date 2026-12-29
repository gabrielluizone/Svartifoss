package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Test

class TextCaseTest {

    @Test
    fun `title case capitalizes every word and lowercases the remaining letters`() {
        assertEquals(
                "Titulo De Um Texto Qualquer",
                TextCase.TITLE_CASE.apply("TITULO DE UM TEXTO QUALQUER"))
    }

    @Test
    fun `title case preserves whitespace and handles punctuation and accents`() {
        assertEquals(
                "Álbum  Do\n\"João\"",
                TextCase.TITLE_CASE.apply("ÁLBUM  DO\n\"JOÃO\""))
    }

    @Test
    fun `title case preference value is parsed`() {
        assertEquals(TextCase.TITLE_CASE, TextCase.fromPreference("title_case"))
    }

    @Test
    fun `sentence case keeps one capital at the first letter`() {
        assertEquals("Hello world again", TextCase.SENTENCE.apply("Hello WORLD again"))
        assertEquals("(It's) a song", TextCase.SENTENCE.apply("(IT'S) A SONG"))
        assertEquals("(It's) a song", TextCase.SENTENCE.apply("(it's) a song"))
        assertEquals("123", TextCase.SENTENCE.apply("123"))
    }

    @Test
    fun `alternating case skips what is not a letter`() {
        assertEquals("sOnG oF tHe", TextCase.ALTERNATING.apply("Song of the"))
        assertEquals("", TextCase.ALTERNATING.apply(""))
    }

    @Test
    fun `inverted case swaps each letter`() {
        assertEquals("sWAP 2 cASE", TextCase.INVERTED.apply("Swap 2 Case"))
        assertEquals(TextCase.INVERTED, TextCase.fromPreference("inverted"))
        assertEquals(TextCase.SENTENCE, TextCase.fromPreference("sentence"))
        assertEquals(TextCase.ALTERNATING, TextCase.fromPreference("alternating"))
    }
}
