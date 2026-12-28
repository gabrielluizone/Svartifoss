package com.svartifoss.snfell.watch.view.face

import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.scene.SceneFaces
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [FaceElements] must say what the faces actually draw.
 *
 * The phone hides the app-mark switch and the track-time mode on the faces that registry names as
 * lacking them. Get it wrong one way and the rows come back where they move nothing; the other way
 * and a face that does draw the element loses its controls. Both are silent, so the registry is
 * checked against the source: from each face's entry point, through every function of its own file
 * it calls (its awake composition only - the always-on variants are styled by their own controls).
 *
 * Classic and Matejdro are the View faces; their artist row and time line live in `MainActivity`'s
 * layout, not here, and the registry lists both for them.
 */
class FaceElementsContractTest {

    private companion object {
        /** Each Compose face, as the file and the function its awake composition starts from. */
        val ENTRY_POINTS = mapOf(
                "expressive" to ("ExpressiveFace.kt" to "ExpressiveFace"),
                "now_playing" to ("TransportFace.kt" to "TransportFace"),
                "kitkat" to ("TransportFace.kt" to "TransportFace"),
                "carousel" to ("CarouselFace.kt" to "CarouselFace"),
                "chat" to ("ChatFace.kt" to "ChatFace"),
                "split" to ("SplitFace.kt" to "SplitFace"),
                "note" to ("NoteFace.kt" to "NoteFace"),
                "verse" to ("VerseFace.kt" to "VerseFace"),
                "metadata" to ("MetadataFace.kt" to "MetadataFace"),
                "artist" to ("ArtistFace.kt" to "ArtistFace"),
                "frame" to ("FrameFace.kt" to "FrameFace"),
                "ribbon" to ("RibbonFace.kt" to "RibbonFace"),
                "vinyl" to ("CuratedPlayerFaces.kt" to "VinylComposition"),
                "poster" to ("CuratedPlayerFaces.kt" to "PosterComposition"),
                "studio" to ("CuratedPlayerFaces.kt" to "StudioComposition"),
                "halo" to ("CuratedPlayerFaces.kt" to "HaloComposition"),
                "aurora" to ("CuratedPlayerFaces.kt" to "AuroraComposition"),
                "eclipse" to ("CuratedPlayerFaces.kt" to "EclipseComposition"),
                "spectrum" to ("CuratedPlayerFaces.kt" to "SpectrumComposition"),
                "material" to ("CuratedPlayerFaces.kt" to "MaterialComposition"),
                "immersive" to ("CuratedPlayerFaces.kt" to "ImmersiveComposition"),
                "depth" to ("CuratedPlayerFaces.kt" to "DepthComposition"))

        val VIEW_FACES = setOf("classic", "matejdro")

        /**
         * The layouts both apps draw with one code. What each draws is said beside its drawing, in
         * `SceneFaces`, where the registry reads it and `SceneFacesTest` checks it.
         */
        val SCENES = SceneFaces.KEYS

        /**
         * Where a face's Up Next pill would be drawn, when that is not its awake composition: the
         * curated faces share one outer composable that draws the backdrop, the clock and the pill
         * around whichever composition is selected.
         */
        val PILL_ENTRY_POINTS = ENTRY_POINTS.mapValues { (_, entry) ->
            if (entry.first == "CuratedPlayerFaces.kt") entry.first to "CuratedPlayerFace" else entry
        }
        val UP_NEXT_PILL = Regex("""(?<![A-Za-z])AwakeUpNextPill\(""")

        val SOURCE_ICON = Regex("""(?<![A-Za-z])SourceIconGlyph\(|state\.sourceIcon(?![A-Za-z])""")
        // Merely reading showTrackTime (e.g. to hide a duplicate duration in Metadata) does
        // not style the time. Metadata's live position uses the family in its own table row.
        val TRACK_TIME = Regex("""(?<![A-Za-z])TrackTimeText\(|state\.trackTimeFont(?![A-Za-z])""")
        val DECLARATION = Regex(
                """^(?:@Composable\s+)?(?:private |internal |public )?fun (?:[\w.<>]+\.)?(\w+)\(""",
                RegexOption.MULTILINE)
        val CALL = Regex("""(?<![\w.])(\w+)\(""")
    }

    @Test
    fun everyFaceIsCovered() {
        assertEquals(
                "Add the new face to ENTRY_POINTS or VIEW_FACES",
                ThemeAppearance.ALLOWED_BASE_FACES,
                ENTRY_POINTS.keys + VIEW_FACES + SCENES)
    }

    @Test
    fun theRegistryMatchesTheFacesThatDrawTheAppMark() {
        ENTRY_POINTS.forEach { (face, entry) ->
            assertEquals(
                    "Does $face draw the source app's mark? FaceElements says " +
                            FaceElements.drawsSourceIcon(face),
                    FaceElements.drawsSourceIcon(face),
                    SOURCE_ICON.containsMatchIn(awakeComposition(entry.first, entry.second)))
        }
    }

    @Test
    fun everyTrackTimeOfferedByAComposeFaceHonoursItsVisibility() {
        ENTRY_POINTS.forEach { (face, entry) ->
            if (FaceElements.drawsTrackTime(face)) {
                val body = awakeComposition(entry.first, entry.second)
                assertTrue("$face ignores the track time mode", "state.showTrackTime" in body)
            }
        }
    }

    @Test
    fun theRegistryMatchesTheFacesThatDrawTheTrackTime() {
        ENTRY_POINTS.forEach { (face, entry) ->
            assertEquals(
                    "Does $face draw the track time? FaceElements says " +
                            FaceElements.drawsTrackTime(face),
                    FaceElements.drawsTrackTime(face),
                    TRACK_TIME.containsMatchIn(awakeComposition(entry.first, entry.second)))
        }
    }

    /**
     * "Follow the design" keeps the font a layout was drawn with, so every layout has to name it.
     * Glance and KitKat did not: the watch wrote their time in its own system font, and the phone's
     * miniature in Google Sans.
     */
    @Test
    fun everyTrackTimeNamesTheFontItWasDrawnWith() {
        val seen = mutableSetOf<String>()
        val nameless = mutableListOf<String>()
        sourceDirectory().listFiles { file -> file.extension == "kt" }.orEmpty().forEach { file ->
            val text = withoutComments(file.readText())
            Regex("""(?<![A-Za-z])(?<!fun )TrackTimeText\(""").findAll(text).forEach { call ->
                seen += file.name
                val arguments = argumentsFrom(text, call.range.last)
                if ("fontFamily =" !in arguments) nameless += "${file.name}: ${arguments.trim()}"
            }
        }
        assertTrue("The sweep missed the layouts it is about: $seen", "TransportFace.kt" in seen)
        assertEquals("A track time that names no font", emptyList<String>(), nameless)
    }

    /** What is between the brackets of the call that opens at [open]. */
    private fun argumentsFrom(text: String, open: Int): String {
        var depth = 0
        for (index in open until text.length) {
            when (text[index]) {
                '(' -> depth++
                ')' -> if (--depth == 0) return text.substring(open + 1, index)
            }
        }
        throw AssertionError("The call at $open never closes")
    }

    @Test
    fun theViewFacesDrawBoth() {
        VIEW_FACES.forEach {
            assertTrue(FaceElements.drawsSourceIcon(it))
            assertTrue(FaceElements.drawsTrackTime(it))
        }
    }

    /**
     * The Up Next pill switch is offered, and its band reserved, only where a face paints it. The
     * switch used to be offered on every face while eleven of them never drew the pill, so turning
     * it on in a theme did nothing on the wrist - and still pushed nothing out of the way.
     */
    @Test
    fun theRegistryMatchesTheFacesThatDrawTheUpNextPill() {
        PILL_ENTRY_POINTS.forEach { (face, entry) ->
            assertEquals(
                    "Does $face draw the Up Next pill? FaceElements says " +
                            FaceElements.drawsUpNextPill(face),
                    FaceElements.drawsUpNextPill(face),
                    UP_NEXT_PILL.containsMatchIn(awakeComposition(entry.first, entry.second)))
        }
        VIEW_FACES.forEach {
            assertTrue("The View faces have no Up Next pill", !FaceElements.drawsUpNextPill(it))
        }
    }

    /**
     * The artwork filter is offered beside a background that hides the cover only on the faces
     * that draw a cover anyway. A face that starts honouring `albumArtHidden` for its own cover -
     * or stops - changes whether the filter does anything there, and the phone has to know.
     */
    @Test
    fun theRegistryMatchesTheFacesThatDrawACoverOverAHiddenBackground() {
        val cover = Regex("""(?<![A-Za-z])FaceCoverImage\(|state\.albumArt(?![A-Za-z])""")
        val hiddenGuard = Regex("""albumArt\??\s*\.takeUnless\s*\{\s*state\.albumArtHidden""")
        ENTRY_POINTS.forEach { (face, entry) ->
            val body = awakeComposition(entry.first, entry.second)
            val drawsRegardless = cover.containsMatchIn(body) && !hiddenGuard.containsMatchIn(body)
            assertEquals(
                    "Does $face draw a cover when the background hides the artwork? " +
                            "FaceElements says " +
                            (face in FaceElements.COVER_UNDER_HIDDEN_BACKGROUND_FACES),
                    face in FaceElements.COVER_UNDER_HIDDEN_BACKGROUND_FACES,
                    drawsRegardless)
        }
        VIEW_FACES.forEach {
            assertTrue(it !in FaceElements.COVER_UNDER_HIDDEN_BACKGROUND_FACES)
        }
    }

    /**
     * [root]'s body and the bodies of every function of [fileName] it reaches, minus the always-on
     * variants. A function's body is taken as everything up to the next declaration, which is
     * generous but only ever over-includes a face's own code.
     */
    private fun awakeComposition(fileName: String, root: String): String {
        val text = withoutComments(sourceFile(fileName).readText())
        val declarations = DECLARATION.findAll(text).toList()
        val bodies = declarations.mapIndexed { index, match ->
            val end = declarations.getOrNull(index + 1)?.range?.first ?: text.length
            match.groupValues[1] to text.substring(match.range.first, end)
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.joinToString("\n") }
        assertTrue("$root not found in $fileName", root in bodies)
        val reached = linkedSetOf(root)
        val queue = ArrayDeque(listOf(root))
        while (queue.isNotEmpty()) {
            val body = bodies.getValue(queue.removeFirst())
            CALL.findAll(body).map { it.groupValues[1] }
                    .filter { it in bodies && "Ambient" !in it && it !in reached }
                    .forEach { reached += it; queue += it }
        }
        return reached.joinToString("\n") { bodies.getValue(it) }
    }

    private fun sourceFile(name: String): File =
            sourceDirectory().resolve(name).takeIf { it.isFile } ?: throw AssertionError("No $name")

    private fun sourceDirectory(): File =
            listOf(
                    File("src/main/java/com/svartifoss/snfell/watch/view/face"),
                    File("wear/src/main/java/com/svartifoss/snfell/watch/view/face"))
                    .firstOrNull { it.isDirectory }
                    ?: throw AssertionError("Could not locate the faces from ${File(".").absolutePath}")

    /** Comments removed, so prose naming a helper is not read as a call to it. */
    private fun withoutComments(source: String): String =
            source.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
                    .lineSequence()
                    .joinToString("\n") { line ->
                        val index = line.indexOf("//")
                        if (index < 0 || line.substring(0, index).count { it == '"' } % 2 == 1) {
                            line
                        } else {
                            line.substring(0, index)
                        }
                    }
}
