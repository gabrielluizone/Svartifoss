package com.svartifoss.snfell.watch.view.compose

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every scrolling screen in the watch app shows a scroll bar while the user scrolls it.
 *
 * Wear OS quality guideline WO-V8 asks for exactly that ("Display the scroll bar when the user
 * interacts with a scrollable view"), and Google's review scrolls whichever screen it reaches and
 * looks. 4.4.2 was rejected on 2026-12-01 because the shortcut screen - a `ScalingLazyColumn` with
 * no indicator beside it - showed none, and the lyrics screen had the same gap. Nothing about a
 * screen like that fails loudly: it scrolls perfectly well, it simply never says so, which is how it
 * got through three releases of tests and checks on large watches. This pins the rule where it can
 * be pinned without a device: a source sweep, like the other structural tests in this module.
 *
 * Compose: a file that creates N scrolling containers must draw at least N `CurvedScrollIndicator`s
 * (one per list or scroll state it owns). Views: a scroll container must not hide its bar
 * (`android:scrollbars="none"`) unless the layout supplies its own indicator overlay, as the quick
 * panel does with `QuickActionsScrollIndicatorView`.
 */
class ScrollIndicatorContractTest {

    private companion object {
        val KOTLIN_ROOTS = listOf("src/main/java", "src/github/java", "src/play/java")
        const val RES_ROOT = "src/main/res"

        /**
         * A scrolling surface that is allowed no indicator, with the reason. Empty on purpose:
         * adding to it is meant to be the moment someone stops and justifies it, as with the other
         * structural tests' escape hatches.
         */
        val EXEMPT_KOTLIN_FILES: Map<String, String> = emptyMap()

        val COMPOSE_CONTAINER =
                Regex("""\b(?:ScalingLazyColumn|TransformingLazyColumn|LazyColumn)\(|\.verticalScroll\(""")
        val COMPOSE_INDICATOR = Regex("""\bCurvedScrollIndicator\(""")

        /** The screens that must be found scrolling, so a sweep that finds nothing cannot pass. */
        val KNOWN_SCROLLING_SCREENS = setOf(
                "ShortcutDetailScreen.kt", "LyricsScreen.kt", "QueueScreen.kt", "MenuScreen.kt",
                "FacePickerScreen.kt")

        val VIEW_CONTAINER =
                Regex("""<([\w.]*(?:ScrollView|RecyclerView|ListView))\b([^>]*)>""", RegexOption.DOT_MATCHES_ALL)
        const val OWN_INDICATOR_VIEW = "QuickActionsScrollIndicatorView"
    }

    @Test
    fun everyComposeScrollContainerHasAnIndicator() {
        val files = kotlinFiles()
        assertTrue("Could not locate the watch sources from ${File(".").absolutePath}", files.isNotEmpty())

        val scrolling = mutableMapOf<String, Pair<Int, Int>>()
        for (file in files) {
            val code = codeOf(file)
            val containers = COMPOSE_CONTAINER.findAll(code).count()
            if (containers == 0) continue
            scrolling[file.name] = containers to COMPOSE_INDICATOR.findAll(code).count()
        }

        val missing = scrolling.filter { (name, counts) ->
            name !in EXEMPT_KOTLIN_FILES && counts.second < counts.first
        }
        assertTrue(
                "These screens scroll without drawing a CurvedScrollIndicator for each scrolling " +
                        "container (file: containers/indicators) - Wear OS guideline WO-V8, the " +
                        "reason 4.4.2 was rejected: " +
                        missing.entries.joinToString { "${it.key}: ${it.value.first}/${it.value.second}" },
                missing.isEmpty())

        val unseen = KNOWN_SCROLLING_SCREENS - scrolling.keys
        assertTrue(
                "The sweep no longer finds these scrolling screens, so it may be matching " +
                        "nothing: $unseen",
                unseen.isEmpty())
    }

    @Test
    fun noViewScrollContainerHidesItsBarWithoutAnIndicatorOfItsOwn() {
        val layouts = layoutFiles()
        assertTrue("Could not locate the watch layouts from ${File(".").absolutePath}", layouts.isNotEmpty())

        val offenders = mutableListOf<String>()
        var containers = 0
        for (layout in layouts) {
            val xml = layout.readText().replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")
            for (match in VIEW_CONTAINER.findAll(xml)) {
                containers++
                val hidesItsBar = Regex("""android:scrollbars\s*=\s*"none"""").containsMatchIn(match.groupValues[2])
                if (hidesItsBar && !xml.contains(OWN_INDICATOR_VIEW)) {
                    offenders += "${layout.name}: <${match.groupValues[1]}>"
                }
            }
        }

        assertTrue("The sweep found no View scroll containers at all, so it may be matching nothing.", containers > 0)
        assertEquals(
                "A scroll container hides its scroll bar (android:scrollbars=\"none\") and the " +
                        "layout draws no indicator of its own - Wear OS guideline WO-V8. Use " +
                        "scrollbars=\"vertical\", or add an overlay indicator like the quick panel's: " +
                        offenders,
                emptyList<String>(), offenders)
    }

    private fun kotlinFiles(): List<File> = KOTLIN_ROOTS
            .mapNotNull { root -> listOf(File("."), File("wear")).map { File(it, root) }.firstOrNull { it.isDirectory } }
            .flatMap { root -> root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }

    private fun layoutFiles(): List<File> {
        val res = listOf(File("."), File("wear")).map { File(it, RES_ROOT) }.firstOrNull { it.isDirectory }
                ?: return emptyList()
        return res.listFiles { dir -> dir.isDirectory && dir.name.startsWith("layout") }
                .orEmpty()
                .flatMap { dir -> dir.listFiles { file -> file.extension == "xml" }.orEmpty().toList() }
    }

    /** The source without comments, so a rule is matched only against code. */
    private fun codeOf(file: File): String = file.readText()
            .replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
            .lines()
            .joinToString("\n") { line ->
                val index = line.indexOf("//")
                if (index >= 0) line.substring(0, index) else line
            }
}
