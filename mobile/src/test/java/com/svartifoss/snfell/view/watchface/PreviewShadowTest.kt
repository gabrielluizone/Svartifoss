package com.svartifoss.snfell.view.watchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

class PreviewShadowTest {

    @Test
    fun nothingShortensAShadowThatIsNotClipped() {
        val shadow = PreviewShadow.within(room = null, dpScale = 2f)
        assertEquals(PreviewShadow.OFFSET_DP * 2, shadow.offset, .001f)
        assertEquals(PreviewShadow.SPREAD_DP * 2, shadow.spread, .001f)
        assertEquals(shadow, PreviewShadow.within(room = 500f, dpScale = 2f))
    }

    @Test
    fun aShadowThatWouldBeCutShrinksWhole() {
        val room = 7.2f
        val full = PreviewShadow.within(null, 1f)
        val shadow = PreviewShadow.within(room, 1f)
        assertEquals(room, shadow.offset + shadow.spread, .001f)
        assertEquals("the same shadow, only smaller",
                full.offset / full.spread, shadow.offset / shadow.spread, .001f)
        assertEquals(0f, PreviewShadow.within(0f, 1f).spread, 0f)
        assertEquals(0f, PreviewShadow.within(-3f, 1f).spread, 0f)
    }

    @Test
    fun itEndsInNothing() {
        val alphas = PreviewShadow.STOPS.map { PreviewShadow.colorAt(it) ushr 24 }
        assertEquals("a shadow that ends in a tone has an edge", 0, alphas.last())
        assertEquals(alphas.sortedDescending(), alphas)
        assertTrue(alphas.first() > 0)
        assertEquals("black, whatever its strength", 0, PreviewShadow.colorAt(0f) and 0xffffff)
    }

    /** The view keeps a margin of a few pixels, so a parent that clips it cuts the shadow. */
    @Test
    fun everyScreenLeavesTheShadowRoom() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val found = File("src/main/res").listFiles { file -> file.name.startsWith("layout") }!!
                .flatMap { it.listFiles()!!.toList() }
                .flatMap { file ->
                    val views = factory.newDocumentBuilder().parse(file)
                            .getElementsByTagName(WatchPreviewView::class.java.name)
                    (0 until views.length).map { file to views.item(it).parentNode as Element }
                }
        assertTrue("the miniatures were found", found.size >= 8)
        for ((file, parent) in found) {
            assertEquals("${file.parentFile.name}/${file.name}: the shadow of the watch is cut",
                    "false", parent.getAttributeNS(ANDROID, "clipChildren"))
            val padded = listOf("padding", "paddingTop", "paddingBottom")
                    .any { parent.hasAttributeNS(ANDROID, it) }
            if (padded) {
                assertEquals("${file.parentFile.name}/${file.name}: the padding cuts the shadow",
                        "false", parent.getAttributeNS(ANDROID, "clipToPadding"))
            }
        }
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
    }
}
