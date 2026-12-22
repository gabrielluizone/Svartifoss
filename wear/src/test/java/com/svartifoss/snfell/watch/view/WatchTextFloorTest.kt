package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.WatchTextSize
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier

/**
 * No screen of the watch designs text smaller than [WatchTextSize.MIN_SP].
 *
 * A size that is too small never fails anything: it is drawn, it looks tidy in a screenshot, and
 * nobody can read it on the wrist. Several layouts set the artist in 8sp that way. This reads the
 * sources, the layouts and the numbers shared with the phone's miniature.
 */
class WatchTextFloorTest {

    private val module = listOf(File("src/main"), File("wear/src/main"))
            .firstOrNull { File(it, "java").isDirectory }
            ?: error("Could not locate the watch sources from ${File(".").absolutePath}")

    @Test
    fun `no source sets text under the floor`() {
        val offenders = File(module, "java").walkTopDown()
                .filter { it.isFile && it.extension == "kt" && it.name !in EXEMPT }
                .flatMap { file ->
                    file.readLines().asSequence().withIndex()
                            .filter { (_, line) -> SIZES.any { size -> size.findAll(line).any(::isTooSmall) } }
                            .map { (index, line) -> "${file.name}:${index + 1}  ${line.trim()}" }
                }
                .toList()
        assertTrue("Text under ${WatchTextSize.MIN_SP}sp:\n" + offenders.joinToString("\n"),
                offenders.isEmpty())
    }

    @Test
    fun `no layout sets text under the floor`() {
        val offenders = File(module, "res").walkTopDown()
                .filter { it.isFile && it.extension == "xml" }
                .flatMap { file ->
                    XML_SIZE.findAll(file.readText()).filter(::isTooSmall)
                            .map { "${file.parentFile.name}/${file.name}  ${it.value}" }
                }
                .toList()
        assertTrue("Text under ${WatchTextSize.MIN_SP}sp:\n" + offenders.joinToString("\n"),
                offenders.isEmpty())
    }

    @Test
    fun `no shared face size is under the floor`() {
        val sizes = sizesOf(FaceGeometry::class.java)
        assertTrue("The sweep no longer finds the shared sizes", sizes.size > 20)
        val offenders = sizes.filterValues { it < WatchTextSize.MIN_SP }
        assertTrue("Text under ${WatchTextSize.MIN_SP}sp: $offenders", offenders.isEmpty())
    }

    private fun isTooSmall(match: MatchResult) =
            match.groupValues[1].toFloat() < WatchTextSize.MIN_SP

    private fun sizesOf(owner: Class<*>): Map<String, Float> =
            owner.declaredFields
                    .filter { Modifier.isStatic(it.modifiers) && it.type == Float::class.javaPrimitiveType }
                    .filter { it.name.endsWith("_SP") && NOT_A_SIZE.none(it.name::contains) }
                    .associate { "${owner.simpleName}.${it.name}" to it.getFloat(null) } +
                    owner.declaredClasses.flatMap { sizesOf(it).entries }.associate { it.toPair() }

    private companion object {
        /** Drawn over the player for whoever is measuring it, never in normal use. */
        val EXEMPT = setOf("DeveloperOverlayView.kt")

        /** `9.sp`, unless it spaces letters, and a View's `textSize = 9f`. */
        val SIZES = listOf(
                Regex("""(?<!letterSpacing = )(?<![\w.])(\d+(?:\.\d+)?)f?\.sp\b"""),
                Regex("""\btextSize = (\d+(?:\.\d+)?)f\b"""))

        val XML_SIZE = Regex("""android:(?:textSize|autoSizeMinTextSize)="(\d+(?:\.\d+)?)[sd]p"""")

        val NOT_A_SIZE = listOf("TRACKING", "STEP")
    }
}
