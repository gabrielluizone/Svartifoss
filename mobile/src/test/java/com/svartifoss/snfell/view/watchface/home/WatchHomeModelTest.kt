package com.svartifoss.snfell.view.watchface.home

import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.view.watchface.AodEditorModel
import com.svartifoss.snfell.view.watchface.BackgroundEditorModel
import com.svartifoss.snfell.view.watchface.ColorEditorModel
import com.svartifoss.snfell.view.watchface.MiniButtonEditorModel
import com.svartifoss.snfell.view.watchface.PanelEditorModel
import com.svartifoss.snfell.view.watchface.PlayerEditorModel
import com.svartifoss.snfell.view.watchface.TypographyEditorModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Home's quick adjustments are views over settings that live on the seven pages, never settings of
 * their own: every key exists, belongs to exactly one page, and is offered on exactly the layouts
 * that page offers it on.
 */
class WatchHomeModelTest {

    private val owners = mapOf(
            "Player" to PlayerEditorModel.keys,
            "Text" to TypographyEditorModel.keys,
            "Colors" to ColorEditorModel.keys,
            "Background" to BackgroundEditorModel.keys,
            "Always-on" to AodEditorModel.keys,
            "Panels" to PanelEditorModel.keys,
            "Mini buttons" to MiniButtonEditorModel.keys)

    private fun declaredKeys(): Set<String> {
        val xml = File("src/main/res/xml/watch_face_settings.xml").takeIf { it.exists() }
                ?: File("mobile/src/main/res/xml/watch_face_settings.xml")
        return Regex("""android:key="([^"]+)"""").findAll(xml.readText())
                .map { it.groupValues[1] }
                .toSet()
    }

    @Test
    fun `every key is declared in the watch settings`() {
        val declared = declaredKeys()
        val missing = WatchHomeModel.keys - declared
        assertTrue("Not declared in watch_face_settings.xml: $missing", missing.isEmpty())
    }

    /** A Home control is the same setting as on its page; nothing on Home is stored anywhere else. */
    @Test
    fun `every key belongs to exactly one page`() {
        WatchHomeModel.keys.forEach { key ->
            val pages = owners.filterValues { key in it }.keys
            assertEquals("$key should belong to exactly one page, found $pages", 1, pages.size)
        }
    }

    @Test
    fun `the seven summaries read a picker from their own editor`() {
        val pickers = WatchHomeModel.areaPickers
        assertEquals(owners.size, pickers.size)
        assertTrue(declaredKeys().containsAll(pickers.values))
        assertTrue(WatchHomeModel.areaKeys.containsAll(pickers.values))
        owners.forEach { (page, keys) ->
            assertEquals(page, 1, pickers.values.count { it in keys })
        }
    }

    @Test
    fun `every control has a label`() {
        WatchHomeModel.SWITCHES.forEach { control ->
            assertNotEquals("${control.name} has no label", 0, control.labelRes)
        }
    }

    @Test
    fun `every layout offers nine elements and names each once`() {
        ThemeAppearance.ALLOWED_BASE_FACES.forEach { face ->
            val shown = WatchHomeModel.switchesFor(face)
            assertEquals(face, WatchHomeModel.ELEMENTS, shown.size)
            assertEquals(face, shown.size, shown.map { it.labelRes }.distinct().size)
        }
    }

    @Test
    fun `an element kept by a picker switches between two of its values`() {
        WatchHomeModel.SWITCHES.forEach { control ->
            assertEquals(control.name, control.hiddenValue == null, control.shownValue == null)
            assertEquals(control.name, control.key.endsWith("_mode"), control.hiddenValue != null)
        }
    }

    /** The rule is the Player page's, not a copy: a control appears exactly where its row does. */
    @Test
    fun `switches follow the owning page on every layout`() {
        ThemeAppearance.ALLOWED_BASE_FACES.forEach { face ->
            WatchHomeModel.SWITCHES.minus(HomeSwitch.UP_NEXT).forEach { control ->
                val spec = PlayerEditorModel.specFor(control.key)
                val expected = spec?.let { PlayerEditorModel.appliesToFace(it.control, face) } ?: true
                assertEquals("${control.name} on $face", expected, WatchHomeModel.appliesToFace(control, face))
            }
        }
    }

    @Test
    fun `the Up Next pill is offered only where the layout draws it`() {
        ThemeAppearance.ALLOWED_BASE_FACES.forEach { face ->
            assertEquals(face, FaceElements.drawsUpNextPill(face),
                    WatchHomeModel.appliesToFace(HomeSwitch.UP_NEXT, face))
        }
    }

    @Test
    fun `the controls switch is absent on faces without playback controls`() {
        val withoutControls = ThemeAppearance.ALLOWED_BASE_FACES - PlayerEditorModel.PLAYER_CONTROLS_FACES
        assertTrue("expected some layout without player controls", withoutControls.isNotEmpty())
        withoutControls.forEach { face ->
            assertTrue(!WatchHomeModel.appliesToFace(HomeSwitch.CONTROLS, face))
        }
    }

    @Test
    fun `the normal colour follows only the normal treatment`() {
        assertTrue(WatchHomeModel.showsNormalColor("normal"))
        listOf("expressive", "album", null).forEach { treatment ->
            assertTrue(!WatchHomeModel.showsNormalColor(treatment))
        }
    }
}
