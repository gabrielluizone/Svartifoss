package com.svartifoss.snfell.view.settings

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.AttributeSet
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.doOnLayout
import androidx.preference.ListPreference
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.matejdro.wearutils.preferences.compat.PreferenceWithDialog
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.ColorModifier
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.SurfaceColorTreatment
import com.svartifoss.snfell.common.SurfacePaletteResolver
import com.svartifoss.snfell.view.ExpressiveParts
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.NEUTRAL_WATCH_ACCENT
import kotlin.math.roundToInt

/**
 * A [ListPreference] for a colour treatment - the global "Watch color treatment" and its
 * per-element overrides - whose dialog explains every option instead of naming it:
 *
 *  - each row shows the treatment's actual colours for the cover playing now, as one disc
 *    ([TreatmentSwatchDrawable]), with its name and a line saying what it does
 *    ([ColorTreatmentCatalog]);
 *  - when the page can draw the watch ([previewRenderer]), the top of the dialog is the user's own
 *    watch with the tapped option applied, and nothing is stored until OK - so options can be
 *    compared without leaving the dialog. Without a renderer a tap commits and closes, as it
 *    always did.
 *
 * The swatch data ([albumAccents], [albumMaterialSeed], [normalPreviewColor],
 * [globalTreatmentValue], ...) has no route from a bare [androidx.preference.Preference] to the live
 * album accent, so the owning fragment must set all of it right before the dialog opens (see
 * WatchFacePrefsFragment.onDisplayPreferenceDialog) - stale values just mean a slightly outdated
 * preview, never a wrong persisted choice, since a row always applies its own preference value
 * regardless of what its swatch showed.
 */
class ColorTreatmentPreference @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : ListPreference(context, attrs), PreferenceWithDialog {

    /** Draws the watch with one value of a preference as the candidate, for the dialog's top. */
    interface PreviewRenderer {
        /** Draws the watch with [key] = [value]; [onDrawn] runs on the main thread when it exists. */
        fun render(key: String, value: String, onDrawn: (Bitmap) -> Unit)

        /** Forgets pictures still queued: the dialog that asked for them has closed. */
        fun cancel()
    }

    /** The preference key holding this target's own custom color, or null for the global picker
     *  (which has no per-target override - see [R.styleable.ColorTreatmentPreference]). */
    val customColorKey: String?

    /** Raw (primary, secondary, tertiary) album accent - what every album treatment's swatches are
     *  derived from. Set by the owning fragment; see the class doc. */
    var albumAccents: Triple<Int, Int, Int> = Triple(DEFAULT_COLOR, DEFAULT_COLOR, DEFAULT_COLOR)

    /** The live cover's Material seed, so the Material engine's rows show the colours the watch
     *  will build from it; null seeds from the album accent, as the watch does without one. Set by
     *  the owning fragment beside [albumAccents]. */
    var albumMaterialSeed: Int? = null

    /** The live cover's background colour, which the Backdrop color row leads with; null leads
     *  with the album accent, as the watch does without one. Set beside [albumAccents]. */
    var albumBackdrop: Int? = null

    /** The live cover's most colourful part, which the Highlight color row leads with; null leads
     *  with the album accent. Set beside [albumAccents]. */
    var albumHighlight: Int? = null

    /** The color the "Normal" row's swatch would actually resolve to - [customColorKey]'s value
     *  if this target has one set, else the global Normal color. Set by the owning fragment. */
    var normalPreviewColor: Int = DEFAULT_COLOR

    /** The current global "wear_color_treatment" value, needed to resolve what a "Follow watch
     *  treatment" row would actually show. Set by the owning fragment; irrelevant for the global
     *  picker itself, which has no Follow option. */
    var globalTreatmentValue: String = "expressive"

    /** The active tone modifier ("wear_color_modifier"), applied to every swatch so the rows show
     *  what the surface will really look like rather than the unmodified treatment. Set by the
     *  owning fragment; see the class doc. */
    var colorModifierValue: String = "none"

    /** The active palette hue shift ("wear_color_hue_shift"), applied to every swatch so the rows
     *  show the real colours. Set by the owning fragment; see the class doc. */
    var colorHueShiftValue: Int = 0

    /** Whether the surface gets a palette or one colour ("wear_normal_color_multi"). Set by the
     *  owning fragment. */
    var normalColorMulti: Boolean = true

    /** Draws the watch for the dialog's top; null leaves the dialog without a picture, committing
     *  a row as soon as it is tapped. Set by the owning fragment beside the swatch data. */
    var previewRenderer: PreviewRenderer? = null

    init {
        val typed = context.obtainStyledAttributes(attrs, R.styleable.ColorTreatmentPreference)
        customColorKey = typed.getString(R.styleable.ColorTreatmentPreference_customColorKey)
        typed.recycle()
    }

    /** Commits a chosen value through the change listener so the preview hook runs before persist. */
    fun applyChoice(value: String) {
        if (value == this.value) return
        if (callChangeListener(value)) {
            this.value = value
        }
    }

    /**
     * The colours [value] paints with, derived by the same `common` resolver the watch and the
     * preview use - so a swatch cannot promise a palette the watch renders differently, and a
     * treatment added later shows real colours here without this class being touched.
     */
    internal fun swatchFor(value: String): Triple<Int, Int, Int> {
        val global = SurfaceColorTreatment.fromPreference(
                globalTreatmentValue, default = SurfaceColorTreatment.EXPRESSIVE)
        val (rawPrimary, rawSecondary, rawTertiary) = albumAccents
        val triad = SurfacePaletteResolver.derive(
                SurfaceColorTreatment.fromPreference(value).resolveAgainst(global),
                ColorModifier.fromPreference(colorModifierValue),
                rawPrimary,
                rawSecondary,
                rawTertiary,
                normalPreviewColor,
                colorHueShiftValue.toFloat(),
                normalColorMulti,
                albumMaterialSeed,
                albumBackdrop,
                albumHighlight)
        return Triple(triad.primary, triad.secondary, triad.tertiary)
    }

    override fun createDialog(key: String): PreferenceDialogFragmentCompat =
            ColorTreatmentPreferenceDialog.create(key)

    class ColorTreatmentPreferenceDialog : PreferenceDialogFragmentCompat() {
        companion object {
            fun create(key: String) = ColorTreatmentPreferenceDialog().apply {
                arguments = Bundle(1).apply { putString(ARG_KEY, key) }
            }

            private const val STATE_CHOSEN = "color_treatment_chosen"

            /** The watch picture's size: the renderer's own, so it is shown 1:1. */
            private const val PREVIEW_DP = 112

            /** A row's height with a one-line description, for deciding whether the list scrolls. */
            private const val ROW_DP = 68

            /** The tallest the dialog's content gets before the list scrolls, as a share of the
             *  screen. */
            private const val CONTENT_HEIGHT_SHARE = 0.62f

            /** What the "face" value of the title picker shows: the face decides, and nearly every
             *  face designed its title white. */
            private const val FACE_SWATCH = 0xFFF2F2F2.toInt()
        }

        /** The value the dialog has selected; stored only on OK when there is a picture. */
        private var chosen: String? = null

        private val drawn = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
        }

        private var previewView: ImageView? = null
        private var rowsAdapter: RowsAdapter? = null

        private val pref: ColorTreatmentPreference
            get() = preference as ColorTreatmentPreference

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            chosen = savedInstanceState?.getString(STATE_CHOSEN) ?: pref.value
        }

        override fun onSaveInstanceState(outState: Bundle) {
            super.onSaveInstanceState(outState)
            outState.putString(STATE_CHOSEN, chosen)
        }

        override fun onPrepareDialogBuilder(builder: AlertDialog.Builder) {
            val context = builder.context
            val density = context.resources.displayMetrics.density
            fun dp(value: Int) = (value * density).roundToInt()

            val labels = pref.entries ?: emptyArray()
            val values = pref.entryValues?.map(CharSequence::toString) ?: emptyList()
            val renderer = pref.previewRenderer
            val accent = SvtfsAccent.contrastSafe(context, SvtfsAccent.resolve(context))

            val container = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

            if (renderer != null) {
                val frame = FrameLayout(context).apply {
                    setPadding(0, dp(4), 0, dp(10))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                val picture = ImageView(context).apply {
                    layoutParams = FrameLayout.LayoutParams(
                            dp(PREVIEW_DP), dp(PREVIEW_DP), Gravity.CENTER_HORIZONTAL)
                    // The empty watch until the first picture lands, so the dialog does not jump.
                    setImageDrawable(GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(ContextCompat.getColor(context, R.color.svtfs_divider))
                    })
                }
                frame.addView(picture)
                container.addView(frame)
                previewView = picture
            }

            val adapter = RowsAdapter(
                    labels = labels,
                    values = values,
                    accent = accent,
                    onPicked = { value ->
                        if (renderer == null) {
                            pref.applyChoice(value)
                            dismiss()
                        } else {
                            select(value)
                        }
                    })
            rowsAdapter = adapter

            val list = RecyclerView(context).apply {
                layoutManager = LinearLayoutManager(context)
                this.adapter = adapter
                clipToPadding = false
                setPadding(dp(12), dp(2), dp(12), dp(6))
                isVerticalScrollBarEnabled = true
                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            }
            val previewHeight = if (renderer != null) dp(PREVIEW_DP + 14) else 0
            val cap = (context.resources.displayMetrics.heightPixels * CONTENT_HEIGHT_SHARE)
                    .roundToInt() - previewHeight
            list.layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    if (values.size * dp(ROW_DP) > cap) cap else ViewGroup.LayoutParams.WRAP_CONTENT)
            container.addView(list)

            // Opens on the current choice, a third of the way down so the ones above show too.
            val index = values.indexOf(chosen)
            if (index > 0) {
                list.doOnLayout { laidOut ->
                    (list.layoutManager as LinearLayoutManager)
                            .scrollToPositionWithOffset(index, laidOut.height / 3)
                }
            }

            builder.setView(container)
            if (renderer == null) {
                // Selecting a row commits and closes; only Cancel remains, like a stock list.
                builder.setPositiveButton(null, null)
            }
            chosen?.let(::showPicture)
        }

        override fun onDialogClosed(positiveResult: Boolean) {
            pref.previewRenderer?.cancel()
            if (positiveResult) chosen?.let(pref::applyChoice)
        }

        override fun onDestroyView() {
            previewView?.setImageDrawable(null)
            previewView = null
            drawn.evictAll()
            rowsAdapter = null
            super.onDestroyView()
        }

        private fun select(value: String) {
            val previous = chosen
            if (previous == value) return
            chosen = value
            rowsAdapter?.selectionChanged(previous, value)
            showPicture(value)
        }

        private fun showPicture(value: String) {
            val picture = previewView ?: return
            // Only the final selection is visible when several rows are tapped in one frame.
            pref.previewRenderer?.cancel()
            drawn[value]?.let {
                picture.setImageBitmap(it)
                return
            }
            pref.previewRenderer?.render(pref.key, value) { bitmap ->
                if (previewView !== picture) return@render
                drawn.put(value, bitmap)
                // A later tap may have moved on before this one was drawn.
                if (chosen == value) previewView?.setImageBitmap(bitmap)
            }
        }

        private inner class RowsAdapter(
                private val labels: Array<CharSequence>,
                private val values: List<String>,
                private val accent: Int,
                private val onPicked: (String) -> Unit
        ) : RecyclerView.Adapter<RowsAdapter.Row>() {

            override fun getItemCount() = values.size

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Row(
                    LayoutInflater.from(parent.context)
                            .inflate(R.layout.item_color_treatment_choice, parent, false))

            override fun onBindViewHolder(holder: Row, position: Int) = holder.bind(position)

            fun selectionChanged(previous: String?, current: String) {
                values.indexOf(previous).takeIf { it >= 0 }?.let(::notifyItemChanged)
                values.indexOf(current).takeIf { it >= 0 }?.let(::notifyItemChanged)
            }

            inner class Row(view: View) : RecyclerView.ViewHolder(view) {
                private val swatch: ImageView = view.findViewById(R.id.choice_swatch)
                private val title: TextView = view.findViewById(R.id.choice_title)
                private val description: TextView = view.findViewById(R.id.choice_description)
                private val check: ImageView = view.findViewById(R.id.choice_check)

                fun bind(position: Int) {
                    val context = itemView.context
                    val density = context.resources.displayMetrics.density
                    val value = values[position]
                    val selected = value == chosen
                    val onSurface = ContextCompat.getColor(context, R.color.svtfs_on_surface)
                    val divider = ContextCompat.getColor(context, R.color.svtfs_divider)

                    title.text = labels[position]
                    title.setTextColor(if (selected) accent else onSurface)
                    val describedBy = describe(context, value)
                    description.text = describedBy
                    description.visibility = if (describedBy.isNullOrEmpty()) View.GONE else View.VISIBLE

                    val (primary, secondary, tertiary) = if (value == MiscPreferences.TITLE_COLOR_FACE_DEFAULT) {
                        Triple(FACE_SWATCH, FACE_SWATCH, FACE_SWATCH)
                    } else {
                        pref.swatchFor(value)
                    }
                    swatch.setImageDrawable(TreatmentSwatchDrawable(
                            primary, secondary, tertiary, divider, density))

                    check.visibility = if (selected) View.VISIBLE else View.INVISIBLE
                    check.imageTintList = ColorStateList.valueOf(accent)

                    itemView.background = if (selected) {
                        ExpressiveParts.chosenRow(context) ?: GradientDrawable().apply {
                            cornerRadius = 16 * density
                            setColor(ColorUtils.setAlphaComponent(accent, 0x24))
                            setStroke((1.5f * density).roundToInt(),
                                    ColorUtils.setAlphaComponent(accent, 0x8C))
                        }
                    } else {
                        null
                    }
                    itemView.foreground = rippleFor(context)

                    itemView.contentDescription = listOfNotNull(labels[position], describedBy)
                            .joinToString(", ")
                    itemView.setOnClickListener { onPicked(value) }
                    ViewCompat.setAccessibilityDelegate(itemView, object : AccessibilityDelegateCompat() {
                        override fun onInitializeAccessibilityNodeInfo(
                                host: View,
                                info: AccessibilityNodeInfoCompat
                        ) {
                            super.onInitializeAccessibilityNodeInfo(host, info)
                            info.className = RadioButton::class.java.name
                            info.isCheckable = true
                            info.isChecked = selected
                        }
                    })
                }
            }
        }

        /**
         * The line under a row's name: what the treatment does, or - for "follow" - the name of the
         * treatment it follows, which is the useful thing to know about it.
         */
        private fun describe(context: Context, value: String): CharSequence? {
            if (value == ColorTreatmentCatalog.FOLLOW) {
                return ColorTreatmentCatalog.nameFor(pref.globalTreatmentValue)?.let(context::getString)
            }
            return ColorTreatmentCatalog.descriptionFor(value)?.let(context::getString)
        }

        private fun rippleFor(context: Context) = TypedValue().let { typed ->
            context.theme.resolveAttribute(android.R.attr.selectableItemBackground, typed, true)
            ContextCompat.getDrawable(context, typed.resourceId)
        }
    }

    companion object {
        private const val DEFAULT_COLOR = NEUTRAL_WATCH_ACCENT
    }
}
