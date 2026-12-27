package com.svartifoss.snfell.watch.view.panel

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The quick panel keeps the action rows it has while their look is the same, so what a row reads and
 * its look does not name would only reach the screen when something else changed. Nothing fails when
 * that happens, which is why this reads the code: it starts at `renderActionRows`, goes through
 * every function of the activity that it uses and collects the fields they read.
 */
class ActionRowsContractTest {

    private val members = membersOf(
            File("src/main/java/com/svartifoss/snfell/watch/view/MainActivity.kt").readText())
    private val fields = members.mapNotNull { FIELD.find(it)?.groupValues?.get(1) }.toSet()
    private val functions = members
            .mapNotNull { member -> FUNCTION.find(member)?.let { it.groupValues[1] to member } }
            .groupBy({ it.first }, { it.second })

    @Test
    fun `everything an action row is drawn with is in its look`() {
        val inLook = words(functions.getValue("actionRowsLook").single())
        val read = sortedSetOf<String>()
        val visited = mutableSetOf<String>()
        val pending = ArrayDeque(listOf("renderActionRows"))
        while (pending.isNotEmpty()) {
            val function = pending.removeFirst()
            if (!visited.add(function)) continue
            functions.getValue(function).forEach { body ->
                read += words(body).filter { it in fields }
                // The look holds the answer of these, so what they read does not matter.
                pending += CALL.findAll(body).map { it.groupValues[1] }
                        .filter { it in functions && it !in inLook && it !in ON_TAP && it != "actionRowsLook" }
            }
        }

        assertTrue("The sweep no longer reaches the background of a row: $visited",
                "quickPanelRowBackground" in visited && "applyCoverPill" in visited)
        assertEquals("Add these to ActionRowsLook, or a row keeps the old value",
                emptyList<String>(), read.filter { it !in inLook })
    }

    @Test
    fun `a row leaves its alpha, size and place to the curve of the list`() {
        val rows = functions.getValue("renderActionRows").single()
        listOf("alpha", "scaleX", "scaleY", "translationY").forEach {
            assertFalse("CurvedListLayout sets row.$it again at every scroll", "row.$it = " in rows)
        }
    }

    private companion object {
        /** What a tap does draws nothing. */
        val ON_TAP = setOf("buzz", "hideOverlay", "runMenuEntry")

        const val MODIFIERS = """(?:(?:private|protected|internal|public|override|lateinit)\s+)*"""
        val MEMBER = Regex("""^ {4}(?:@|(?:private|protected|internal|public|override|lateinit|val|var|fun|companion|inner|enum|class|object|init)\b)""")
        val FIELD = Regex("""^ {4}${MODIFIERS}var\s+(\w+)""")
        val FUNCTION = Regex("""^ {4}${MODIFIERS}fun\s+(?:[\w.?<>]+\.)?(\w+)\s*\(""")
        val CALL = Regex("""\b(\w+)\s*\(""")

        fun words(code: String) = Regex("""\w+""").findAll(code).map { it.value }.toSet()

        /** The members of the class, one text each and without comments. */
        fun membersOf(source: String): List<String> {
            val code = source.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
                    .lineSequence().map { it.replace(Regex("""(?<!:)//.*"""), "") }
            val members = mutableListOf(StringBuilder())
            code.forEach { line ->
                if (MEMBER.containsMatchIn(line)) members += StringBuilder()
                members.last().appendLine(line)
            }
            return members.map { it.toString() }
        }
    }
}
