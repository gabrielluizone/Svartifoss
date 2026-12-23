package com.svartifoss.snfell.view.watchface

import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import com.svartifoss.snfell.common.MiscPreferences

/** The watch surface currently being edited. */
internal enum class PanelTarget {
    VOLUME,
    SEEK,
    QUICK_PANEL,
    QUEUE,
    LYRICS
}

/**
 * The editor affordance that owns a setting.
 *
 * One entry per distinct role rather than one per key, so a single view can serve every target the
 * way [STYLE] does.
 *
 * The Seek tab used to carry the resting progress ring's style, layout and gradient as well. They
 * were moved to the Player page, where the ring is actually drawn: three of the tab's five controls
 * previewed the player rather than the seek overlay, which read as the preview being broken rather
 * than as the tab holding two unrelated surfaces.
 */
internal enum class PanelControl {
    /** The page-wide *Shared panel appearance* background. */
    BACKDROP,
    /** One surface's own background, which may defer to [BACKDROP]. */
    SURFACE_BACKDROP,
    BLUR,
    STYLE,
    LAYOUT,
    /** The queue rows' outline, chosen apart from their style. */
    ROW_SHAPE,
    /** How the queue's covers are cut. */
    COVER_SHAPE,
    /** How heavy the surface's stroke is; opens the real numeric field. */
    THICKNESS,
    /** Dims the queue entries that already played. */
    QUEUE_DIM,
    ROW_SIZE,
    UP_NEXT,
    UP_NEXT_STYLE,
    SOURCE,
    SHORTCUT_COVER,
    REMOTE_ARTWORK,
    OPEN_NOTE,
    SHORTCUTS
}

/**
 * Storage contract for one editor setting.
 *
 * [Information] and [Action] both persist nothing, and are kept apart because the editor treats
 * them differently: one is a line of explanatory text, the other opens another screen.
 */
internal sealed interface PanelValueSpec {
    data class Choice(val defaultValue: String) : PanelValueSpec
    data class Toggle(val defaultValue: Boolean) : PanelValueSpec

    /** Explanatory UI with a searchable key, but no value in SharedPreferences. */
    data object Information : PanelValueSpec

    /** A row that opens another screen rather than holding a value. */
    data object Action : PanelValueSpec
}

internal data class PanelSettingSpec(
        val key: String,
        val target: PanelTarget,
        val control: PanelControl,
        val value: PanelValueSpec
) {
    val persisted: Boolean
        get() = value is PanelValueSpec.Choice || value is PanelValueSpec.Toggle
}

internal data class PanelSearchTarget(
        val target: PanelTarget,
        val control: PanelControl)

/**
 * Pure description of every row that historically lived in a `cat_wf_panel_*` category.
 *
 * The third of the sibling set with [TypographyEditorModel] and [ColorEditorModel], on the same
 * terms: presentation metadata only, with keys, types and defaults still owned by
 * [MiscPreferences], so the compact editor changes what the page looks like and nothing about what
 * a saved face, custom theme, backup, preview or watch reads.
 *
 * A few of these keys are deliberately **not** face-scoped and that is not an oversight:
 * `wear_quick_panel_source` drives a phone-side binding with no per-face notion,
 * `queue_remote_artwork` is a network toggle declared on two screens at once, and the volume
 * panel's thickness and return mark are kept out of the theme contract until its minimum app
 * version moves. All are listed in `AppearancePreferenceScopingTest.DELIBERATELY_GLOBAL`, and
 * [globalKeys] names them here so the editor's own test can assert the split rather than assume it.
 *
 * The global backdrop and blur controls use [PanelTarget.VOLUME] as their canonical navigation
 * target because Volume is the first tab on the rail.
 */
internal object PanelEditorModel {

    /**
     * The one volume layout drawn at a fixed size: its basalt columns take their colours from the
     * style but no stroke, so the thickness row has nothing to change while it is selected.
     */
    const val FIXED_SIZE_VOLUME_LAYOUT = "basalt"

    /** The line under the queue's controls saying which of them are colours and which outlines. */
    const val QUEUE_SHAPE_NOTE_KEY = "queue_shape_note"

    /** Keys that are page-wide rather than per-face. See the class doc. */
    val globalKeys: Set<String> = setOf(
            MiscPreferences.WEAR_QUICK_PANEL_SOURCE.key,
            "queue_remote_artwork",
            // Not scoped on purpose: a scoped key joins the public theme contract and needs the
            // gallery's minimum app version raised with it. See MiscPreferences.WEAR_VOLUME_THICKNESS.
            MiscPreferences.WEAR_VOLUME_THICKNESS.key,
            MiscPreferences.WEAR_QUEUE_DIM_PLAYED.key)

    /**
     * The two controls the editor shows above the tab rail, on every tab.
     *
     * They are the reason the preview needs [previewSurfaceFor] at all. Every other key belongs to
     * exactly one surface, so a fixed key -> surface table answers correctly for it; these two
     * belong to whichever surface is on screen, and answering "volume" for them meant that editing
     * the shared background while looking at the Queue tab dropped the preview onto the volume
     * overlay - a panel the user was not editing and had not asked to see.
     *
     * Note this is a *different question* from [PanelSettingSpec.target], which is where search
     * navigates to and is deliberately fixed at Volume: search arrives with no tab open, and
     * landing somewhere definite beats landing wherever the page was left.
     */
    val pageWideKeys: Set<String> = setOf(
            MiscPreferences.WEAR_OVERLAY_BACKDROP_STYLE.key,
            MiscPreferences.WEAR_OVERLAY_BLUR_RADIUS.key)

    /** The watch surface a tab of this editor is showing. */
    fun previewSurfaceFor(target: PanelTarget): WatchPreviewView.PreviewSurface = when (target) {
        PanelTarget.VOLUME -> WatchPreviewView.PreviewSurface.VOLUME
        PanelTarget.SEEK -> WatchPreviewView.PreviewSurface.SEEK
        PanelTarget.QUICK_PANEL -> WatchPreviewView.PreviewSurface.QUICK_PANEL
        PanelTarget.QUEUE -> WatchPreviewView.PreviewSurface.QUEUE
        PanelTarget.LYRICS -> WatchPreviewView.PreviewSurface.LYRICS
    }

    val specs: List<PanelSettingSpec> = listOf(
            choice(
                    MiscPreferences.WEAR_OVERLAY_BACKDROP_STYLE,
                    PanelTarget.VOLUME,
                    PanelControl.BACKDROP),
            // Deliberately not a slider, unlike the Color page's hue and opacity: this radius has
            // no validated bound anywhere, so the editor opens the real numeric field rather than
            // inventing a range the typed path would then disagree with.
            PanelSettingSpec(
                    MiscPreferences.WEAR_OVERLAY_BLUR_RADIUS.key,
                    PanelTarget.VOLUME,
                    PanelControl.BLUR,
                    PanelValueSpec.Choice(
                            MiscPreferences.WEAR_OVERLAY_BLUR_RADIUS.defaultValue.toString())),

            choice(
                    MiscPreferences.WEAR_VOLUME_STYLE,
                    PanelTarget.VOLUME,
                    PanelControl.STYLE),
            choice(
                    MiscPreferences.WEAR_VOLUME_LAYOUT,
                    PanelTarget.VOLUME,
                    PanelControl.LAYOUT),
            // Like the blur radius: a free numeric field, so the editor opens the real dialog
            // instead of inventing a slider whose range the typed path would then disagree with.
            PanelSettingSpec(
                    MiscPreferences.WEAR_VOLUME_THICKNESS.key,
                    PanelTarget.VOLUME,
                    PanelControl.THICKNESS,
                    PanelValueSpec.Choice(
                            MiscPreferences.WEAR_VOLUME_THICKNESS.defaultValue.toString())),

            choice(
                    MiscPreferences.WEAR_SEEK_STYLE,
                    PanelTarget.SEEK,
                    PanelControl.STYLE),
            choice(
                    MiscPreferences.WEAR_SEEK_LAYOUT,
                    PanelTarget.SEEK,
                    PanelControl.LAYOUT),

            choice(
                    MiscPreferences.WEAR_QUICK_PANEL_STYLE,
                    PanelTarget.QUICK_PANEL,
                    PanelControl.STYLE),
            choice(
                    MiscPreferences.WEAR_QUICK_PANEL_LAYOUT,
                    PanelTarget.QUICK_PANEL,
                    PanelControl.LAYOUT),
            toggle(
                    MiscPreferences.WEAR_SHOW_UP_NEXT_PILL,
                    PanelTarget.QUICK_PANEL,
                    PanelControl.UP_NEXT),
            choice(
                    MiscPreferences.WEAR_UP_NEXT_PILL_STYLE,
                    PanelTarget.QUICK_PANEL,
                    PanelControl.UP_NEXT_STYLE),
            choice(
                    MiscPreferences.WEAR_QUICK_PANEL_SOURCE,
                    PanelTarget.QUICK_PANEL,
                    PanelControl.SOURCE),
            toggle(
                    MiscPreferences.WEAR_QUICK_PANEL_SHORTCUT_COVER,
                    PanelTarget.QUICK_PANEL,
                    PanelControl.SHORTCUT_COVER),
            PanelSettingSpec(
                    "quick_panel_open_note",
                    PanelTarget.QUICK_PANEL,
                    PanelControl.OPEN_NOTE,
                    PanelValueSpec.Information),
            PanelSettingSpec(
                    "watch_streaming_shortcuts",
                    PanelTarget.QUICK_PANEL,
                    PanelControl.SHORTCUTS,
                    PanelValueSpec.Action),

            // The queue's look is three choices, in this order: the style is the colours and
            // effects, the two shapes are outlines only, each following the style until set.
            choice(
                    MiscPreferences.WEAR_QUEUE_STYLE,
                    PanelTarget.QUEUE,
                    PanelControl.STYLE),
            choice(
                    MiscPreferences.WEAR_QUEUE_ROW_SHAPE,
                    PanelTarget.QUEUE,
                    PanelControl.ROW_SHAPE),
            choice(
                    MiscPreferences.WEAR_QUEUE_COVER_SHAPE,
                    PanelTarget.QUEUE,
                    PanelControl.COVER_SHAPE),
            choice(
                    MiscPreferences.WEAR_LIST_ROW_SIZE,
                    PanelTarget.QUEUE,
                    PanelControl.ROW_SIZE),
            PanelSettingSpec(
                    QUEUE_SHAPE_NOTE_KEY,
                    PanelTarget.QUEUE,
                    PanelControl.OPEN_NOTE,
                    PanelValueSpec.Information),
            toggle(
                    MiscPreferences.WEAR_QUEUE_DIM_PLAYED,
                    PanelTarget.QUEUE,
                    PanelControl.QUEUE_DIM),
            PanelSettingSpec(
                    "queue_remote_artwork",
                    PanelTarget.QUEUE,
                    PanelControl.REMOTE_ARTWORK,
                    PanelValueSpec.Toggle(true)),

            // Each surface may keep following the shared background above or name its own.
            choice(
                    MiscPreferences.WEAR_VOLUME_BACKDROP_STYLE,
                    PanelTarget.VOLUME,
                    PanelControl.SURFACE_BACKDROP),
            choice(
                    MiscPreferences.WEAR_PROGRESS_BACKDROP_STYLE,
                    PanelTarget.SEEK,
                    PanelControl.SURFACE_BACKDROP),
            choice(
                    MiscPreferences.WEAR_QUICK_PANEL_BACKDROP_STYLE,
                    PanelTarget.QUICK_PANEL,
                    PanelControl.SURFACE_BACKDROP),
            choice(
                    MiscPreferences.WEAR_QUEUE_BACKDROP_STYLE,
                    PanelTarget.QUEUE,
                    PanelControl.SURFACE_BACKDROP),
            choice(
                    MiscPreferences.WEAR_LYRICS_BACKDROP_STYLE,
                    PanelTarget.LYRICS,
                    PanelControl.SURFACE_BACKDROP))

    private val specsByKey: Map<String, PanelSettingSpec> =
            specs.associateBy(PanelSettingSpec::key).also { indexed ->
                check(indexed.size == specs.size) { "Panel editor keys must be unique" }
            }

    val keys: Set<String> = specsByKey.keys

    fun specFor(key: String): PanelSettingSpec? = specsByKey[key]

    fun specsFor(target: PanelTarget): List<PanelSettingSpec> =
            specs.filter { it.target == target }

    /** The key owning [control] for [target], or null when that surface has no such control. */
    fun keyFor(target: PanelTarget, control: PanelControl): String? =
            specsFor(target).firstOrNull { it.control == control }?.key

    /** Lyrics has a background but no separate style. */
    fun focusKey(target: PanelTarget): String? =
            keyFor(target, PanelControl.STYLE) ?: keyFor(target, PanelControl.SURFACE_BACKDROP)

    /** Destination used when Settings search opens the compact editor for a legacy row key. */
    fun searchTargetFor(key: String): PanelSearchTarget? =
            specFor(key)?.let { PanelSearchTarget(it.target, it.control) }

    private fun choice(
            definition: PreferenceDefinition<String>,
            target: PanelTarget,
            control: PanelControl
    ) = PanelSettingSpec(
            definition.key,
            target,
            control,
            PanelValueSpec.Choice(definition.defaultValue))

    private fun toggle(
            definition: PreferenceDefinition<Boolean>,
            target: PanelTarget,
            control: PanelControl
    ) = PanelSettingSpec(
            definition.key,
            target,
            control,
            PanelValueSpec.Toggle(definition.defaultValue))
}
