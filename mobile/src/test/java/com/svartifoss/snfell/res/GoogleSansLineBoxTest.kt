package com.svartifoss.snfell.res

import java.io.File
import java.io.RandomAccessFile
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Google Sans's padded line box is 2.25 em tall (2.35 em in Bold): its bounding box keeps room for
 * a few Telugu forms that reach almost an em below the line. A `TextView` lays its line out in
 * that box while `includeFontPadding` is on, which is the default, and centres the box in the
 * view - unless the box is taller than the room the view has. Then Android stops centring and
 * puts the box at the top (`TextView.getVerticalOffset`), so the text drops low in a button, pill
 * or field of fixed height. Both boxes are centred on the capitals since the font fix
 * (licenses/google-sans/MODIFICATIONS.txt); what the font cannot fix is a box that does not fit.
 */
class GoogleSansLineBoxTest {

    private val res = File("src/main/res")
    private val android = "android:"

    private data class Box(val regular: Double, val bold: Double)

    /** head.yMax - head.yMin over unitsPerEm, read from the bundled files. */
    private val padded: Box by lazy {
        fun em(name: String): Double = RandomAccessFile(File(res, "font/$name"), "r").use { font ->
            font.seek(4)
            val tables = font.readUnsignedShort()
            var head = -1L
            for (index in 0 until tables) {
                font.seek(12L + index * 16)
                val tag = ByteArray(4).also(font::readFully).toString(Charsets.US_ASCII)
                font.readInt()
                val offset = font.readInt().toLong() and 0xFFFFFFFFL
                if (tag == "head") head = offset
            }
            check(head >= 0) { "$name has no head table" }
            font.seek(head + 18)
            val unitsPerEm = font.readUnsignedShort()
            font.seek(head + 38)
            val yMin = font.readShort()
            font.readShort()
            val yMax = font.readShort()
            (yMax - yMin).toDouble() / unitsPerEm
        }
        Box(em("google_sans_regular.ttf"), em("google_sans_bold.ttf"))
    }

    private fun document(file: File) =
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement

    private fun Element.elements(tag: String? = null): List<Element> {
        val nodes = if (tag == null) getElementsByTagName("*") else getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    /** Every style of the app: name -> (parent, items). */
    private val styles: Map<String, Pair<String?, Map<String, String>>> by lazy {
        File(res, "values").listFiles { file -> file.extension == "xml" }!!.flatMap { file ->
            document(file).elements("style").map { style ->
                style.getAttribute("name") to (style.getAttribute("parent").ifEmpty { null } to
                        style.elements("item").associate { it.getAttribute("name") to it.textContent.trim() })
            }
        }.toMap()
    }

    private fun styleItem(reference: String?, item: String, depth: Int = 0): String? {
        if (reference == null || depth > 12) return null
        val name = reference.removePrefix("@style/")
        val (parent, items) = styles[name] ?: return null
        items[item]?.let { return it }
        val next = parent ?: name.substringBeforeLast('.', "").ifEmpty { null }
        return styleItem(next, item, depth + 1)
    }

    private fun Element.value(attribute: String): String? =
            getAttribute(attribute).ifEmpty { null } ?: styleItem(getAttribute("style").ifEmpty { null }, attribute)

    private val dimens: Map<String, String> by lazy {
        document(File(res, "values/dimens.xml")).elements("dimen")
                .associate { it.getAttribute("name") to it.textContent.trim() }
    }

    private fun dp(value: String?): Double? {
        val literal = if (value?.startsWith("@dimen/") == true) dimens[value.removePrefix("@dimen/")] else value
        return literal?.let { Regex("^(-?[\\d.]+)(dp|sp|dip)$").find(it)?.groupValues?.get(1)?.toDouble() }
    }

    @Test
    fun `no text of fixed height is taller than its view`() {
        val textTags = listOf("TextView", "Button", "EditText", "CheckBox", "RadioButton", "Chip")
        val problems = mutableListOf<String>()
        val layouts = File("src").listFiles()!!.flatMap { set ->
            File(set, "res").listFiles { file -> file.name.startsWith("layout") }.orEmpty().toList()
        }.flatMap { it.listFiles { file -> file.extension == "xml" }.orEmpty().toList() }
        assertTrue(layouts.size > 100)
        for (layout in layouts) {
            for (view in document(layout).let { listOf(it) + it.elements() }) {
                val tag = view.tagName.substringAfterLast('.')
                if (tag.startsWith("Image") || tag.startsWith("Centered") ||
                        textTags.none { tag.endsWith(it) }) continue
                if (view.getAttribute("${android}text").isEmpty() && view.getAttribute("tools:text").isEmpty()) continue
                if (view.value("${android}includeFontPadding") == "false") continue
                val height = dp(view.value("${android}layout_height")) ?: continue
                val textSize = dp(view.value("${android}textSize"))
                        ?: dp(styleItem(view.value("${android}textAppearance"), "${android}textSize"))
                        ?: 14.0
                fun padding(side: String): Double? = dp(view.value("${android}padding$side"))
                        ?: dp(view.value("${android}paddingVertical")) ?: dp(view.value("${android}padding"))
                var top = padding("Top")
                var bottom = padding("Bottom")
                if (tag.endsWith("Button")) {
                    // Material's buttons inset their background 6dp and pad their text 4dp.
                    top = (top ?: 4.0) + (dp(view.value("${android}insetTop")) ?: 6.0)
                    bottom = (bottom ?: 4.0) + (dp(view.value("${android}insetBottom")) ?: 6.0)
                }
                val bold = view.value("${android}textStyle")?.contains("bold") == true
                val text = (if (bold) padded.bold else padded.regular) * textSize
                val room = height - (top ?: 0.0) - (bottom ?: 0.0)
                if (text > room + 0.5) {
                    problems += "${layout.parentFile.name}/${layout.name} ${view.getAttribute("${android}id")}: " +
                            "%.1fdp of text in %.1fdp".format(text, room)
                }
            }
        }
        assertEquals("Set android:includeFontPadding=\"false\" on these", emptyList<String>(), problems)
    }

    @Test
    fun `every text field lays out without font padding`() {
        for (theme in listOf("AppTheme", "SvtfsDialogBase")) {
            for (attribute in listOf("editTextStyle", "${android}editTextStyle")) {
                val style = styleItem(theme, attribute)
                assertEquals("$theme $attribute", "false", styleItem(style, "${android}includeFontPadding"))
            }
        }
    }
}
