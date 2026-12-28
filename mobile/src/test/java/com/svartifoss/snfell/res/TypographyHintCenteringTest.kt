package com.svartifoss.snfell.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class TypographyHintCenteringTest {
    @Test
    fun picturedHintHasEqualInsetsWithOrWithoutTheVisibilitySwitch() {
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(File("src/main/res/layout/pref_typography_editor.xml"))
        val labels = xml.getElementsByTagName("TextView")
        val hint = (0 until labels.length).map { labels.item(it) as Element }
                .single { it.getAttribute("android:id") == "@+id/typography_pictured_hint" }
        assertEquals("center", hint.getAttribute("android:gravity"))
        assertEquals("false", hint.getAttribute("android:includeFontPadding"))
        for (view in listOf(hint, hint.parentNode as Element)) {
            assertEquals(view.getAttribute("android:paddingTop"), view.getAttribute("android:paddingBottom"))
            assertEquals(view.getAttribute("android:layout_marginTop"), view.getAttribute("android:layout_marginBottom"))
        }
    }
}
