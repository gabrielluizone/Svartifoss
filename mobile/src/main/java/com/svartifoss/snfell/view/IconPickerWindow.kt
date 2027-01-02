package com.svartifoss.snfell.view

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.matejdro.wearutils.miscutils.BitmapUtils
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.FixedInk
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.settings.showSvtfsColorPickerDialog

/**
 * The window of [BuiltInIconPicker]: the icon as it is now on a dark and on a light surface, its
 * colour, and every icon to choose from. A tap only chooses; **Use this** is what changes anything.
 */
internal class IconPickerWindow(
        private val activity: Activity,
        private val accent: Int,
        private val now: BuiltInIconPicker.Now,
        private val onChosen: (icon: Pair<Uri, Bitmap>?, ink: IconInk?) -> Unit,
        private val onGallery: () -> Unit
) {
    /** One row of the grid: a heading across it, or an icon. */
    sealed interface Cell {
        class Heading(@StringRes val title: Int) : Cell
        class Icon(val entry: BuiltInIconPicker.IconEntry) : Cell
    }

    private val dialog = Dialog(activity, R.style.SvtfsPickerDialog)
    private val context: Context get() = dialog.context
    private val density = activity.resources.displayMetrics.density
    private val accentInk = SvtfsAccent.contrastSafe(accent, PhoneTheme.background(activity))
    private val onSurface = ContextCompat.getColor(activity, R.color.svtfs_on_surface)

    private lateinit var root: View
    private lateinit var adapter: Grid
    private var sections: List<Pair<Int, List<BuiltInIconPicker.IconEntry>>> = emptyList()
    private var query = ""
    private var picked: BuiltInIconPicker.IconEntry? = null
    private var color: Int? = now.ink?.color
    private var adapts = now.ink?.adapts ?: true

    /** Whether the icon is a template. A full-colour picture keeps its own colours. */
    private val takesColor get() = picked?.tintable ?: now.tintable
    private val ink get() = color?.takeIf { takesColor }?.let { IconInk(it, adapts) }

    fun show(builtIn: List<Pair<Int, List<BuiltInIconPicker.IconEntry>>>) {
        sections = builtIn
        root = activity.layoutInflater.cloneInContext(context).inflate(R.layout.dialog_icon_selection, null)
        root.findViewById<View>(R.id.icon_back).setOnClickListener { dialog.dismiss() }
        root.findViewById<View>(R.id.icon_gallery).setOnClickListener {
            dialog.dismiss()
            onGallery()
        }
        root.findViewById<EditText>(R.id.icon_search_input).apply {
            SvtfsAccent.applyToEditText(this, accentInk)
            doAfterTextChanged {
                query = it?.toString().orEmpty()
                fill()
            }
        }
        listOf(R.id.icon_on_dark to IconInk.DARK_GROUND, R.id.icon_on_light to IconInk.LIGHT_GROUND)
                .forEachIndexed { index, (id, ground) ->
                    val radius = 20f * density
                    val left = if (index == 0) radius else 0f
                    val right = if (index == 1) radius else 0f
                    root.findViewById<View>(id).background = GradientDrawable().apply {
                        setColor(ground)
                        cornerRadii = floatArrayOf(left, left, right, right, right, right, left, left)
                    }
                }

        // A phone on its side has no height for everything in one column.
        val screen = activity.resources.configuration
        val sideBySide = screen.screenHeightDp < 480
        if (sideBySide) {
            (root.findViewById<View>(R.id.icon_body) as LinearLayout).apply {
                orientation = LinearLayout.HORIZONTAL
                for (half in 0 until childCount) getChildAt(half).layoutParams =
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }
        }
        // Settled before the first layout: the grid used to open with three columns and turn to
        // five once it had been measured.
        val columns = (screen.screenWidthDp / (if (sideBySide) 2 else 1) / CELL_DP).coerceIn(5, 12)
        adapter = Grid()
        root.findViewById<RecyclerView>(R.id.icon_grid).apply {
            layoutManager = GridLayoutManager(context, columns).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int) =
                            if (this@IconPickerWindow.adapter.cells[position] is Cell.Heading) columns else 1
                }
            }
            itemAnimator = null
            adapter = this@IconPickerWindow.adapter
        }
        fill()
        buildColors()

        root.findViewById<View>(R.id.icon_restore).apply {
            isVisible = now.restore != null
            setOnClickListener {
                dialog.dismiss()
                now.restore?.invoke()
            }
        }
        root.findViewById<MaterialButton>(R.id.icon_use).apply {
            backgroundTintList = ColorStateList.valueOf(accent)
            val on = SvtfsAccent.foregroundFor(accent)
            setTextColor(on)
            iconTint = ColorStateList.valueOf(on)
            setOnClickListener { use() }
        }

        dialog.setContentView(root)
        dialog.window?.let {
            SystemBars.fillDialog(it, root, darkMarks = !PhoneTheme.isDark(activity))
            it.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        drawChoice()
        dialog.show()
    }

    /** Icons that took a while to find. At the end, so that nothing on the screen moves. */
    fun append(@StringRes title: Int, entries: List<BuiltInIconPicker.IconEntry>) {
        if (!dialog.isShowing || entries.isEmpty()) return
        sections = sections + (title to entries)
        fill()
    }

    private fun use() {
        val entry = picked
        val icon = if (entry == null) null else {
            val drawable = entry.drawable(activity) ?: return
            // A template is saved in white, whatever its file is drawn in: every surface tints it.
            if (entry.tintable) drawable.mutate().setTint(Color.WHITE)
            val bitmap = BitmapUtils.getBitmap(drawable) ?: return
            entry.uri(activity) to bitmap
        }
        dialog.dismiss()
        onChosen(icon, ink)
    }

    private fun fill() {
        val needle = BuiltInIconPicker.normalizeForSearch(query)
        val cells = sections.flatMap { (title, entries) ->
            val found = if (needle.isBlank()) entries else entries.filter { needle in it.searchKey }
            if (found.isEmpty()) emptyList() else listOf(Cell.Heading(title)) + found.map { Cell.Icon(it) }
        }
        adapter.submit(cells)
        root.findViewById<View>(R.id.icon_search_empty).isVisible = cells.isEmpty()
    }

    private fun drawChoice() {
        val colors = ink
        listOf(R.id.icon_on_dark to (colors?.onDark ?: Color.WHITE),
                R.id.icon_on_light to (colors?.onLight ?: Color.BLACK)).forEach { (id, tint) ->
            root.findViewById<ImageView>(id).apply {
                setImageDrawable(picked?.drawable(activity)
                        ?: now.icon?.let { it.constantState?.newDrawable(resources)?.mutate() ?: it })
                if (picked?.tintable ?: now.tintable) setColorFilter(tint) else clearColorFilter()
            }
        }
        val swatches = root.findViewById<LinearLayout>(R.id.icon_colors)
        for (index in 0 until swatches.childCount) {
            val swatch = swatches.getChildAt(index)
            swatch.isEnabled = takesColor
            swatch.alpha = if (takesColor) 1f else .38f
            val preset = swatch.tag as? Int
            val chosen = takesColor && when (index) {
                0 -> color == null
                swatches.childCount - 1 -> color != null && PRESETS.none { it == color }
                else -> preset == color
            }
            swatch.isSelected = chosen
            swatch.background = ring(chosen, oval = true)
        }
        root.findViewById<View>(R.id.icon_adapt_row).apply {
            // Its room is kept, or the grid would jump with every other colour.
            visibility = if (ink == null) View.INVISIBLE else View.VISIBLE
        }
    }

    private fun buildColors() {
        val row = root.findViewById<LinearLayout>(R.id.icon_colors)
        row.addView(swatch(activity.getString(R.string.icon_color_theme), R.drawable.ic_contrast, null) {
            color = null
            drawChoice()
        })
        // The names of the clock's colours are those of the list it is picked from.
        val clock = activity.resources.getStringArray(R.array.wear_clock_color_values)
                .zip(activity.resources.getStringArray(R.array.wear_clock_color_entries)).toMap()
        val names = OWN.values.map { activity.getString(it) } + FixedInk.NAMES.map { clock.getValue(it) }
        PRESETS.forEachIndexed { index, preset ->
            row.addView(swatch(names[index], 0, preset) {
                color = preset
                drawChoice()
            })
        }
        row.addView(swatch(activity.getString(R.string.color_picker_title), R.drawable.ic_palette, null) {
            showSvtfsColorPickerDialog(context, accentInk, color ?: accent,
                    onReset = {
                        color = null
                        drawChoice()
                    },
                    onApply = {
                        color = Color.parseColor(it)
                        drawChoice()
                    })
        })
        val switch = root.findViewById<SwitchCompat>(R.id.icon_adapt)
        switch.isChecked = adapts
        SvtfsAccent.applyToSwitch(switch, accent)
        switch.setOnCheckedChangeListener { _, checked ->
            adapts = checked
            drawChoice()
        }
        root.findViewById<View>(R.id.icon_adapt_row).setOnClickListener { switch.toggle() }
    }

    private fun swatch(label: String, icon: Int, preset: Int?, onClick: () -> Unit): View {
        val size = (44 * density).toInt()
        return ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(size, size)
            tag = preset
            contentDescription = label
            val inset = ((if (icon == 0) 7 else 11) * density).toInt()
            setPadding(inset, inset, inset, inset)
            if (icon == 0) {
                setImageDrawable(GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setSize(size, size)
                    setColor(preset ?: Color.TRANSPARENT)
                    setStroke(density.toInt().coerceAtLeast(1),
                            ColorUtils.setAlphaComponent(onSurface, 0x40))
                })
            } else {
                setImageResource(icon)
                setColorFilter(onSurface)
            }
            announceAsChoice(this)
            setOnClickListener { onClick() }
        }
    }

    /** The mark of what is chosen, for a colour and for an icon. */
    private fun ring(chosen: Boolean, oval: Boolean): Drawable? = if (!chosen) null else
        GradientDrawable().apply {
            if (oval) shape = GradientDrawable.OVAL else cornerRadius = activity.resources.getDimension(R.dimen.chosen_icon_corner)
            setColor(ColorUtils.setAlphaComponent(accentInk, 0x1F))
            setStroke((2 * density).toInt(), accentInk)
        }

    private fun announceAsChoice(view: View) {
        ViewCompat.setAccessibilityDelegate(view, object : androidx.core.view.AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = android.widget.RadioButton::class.java.name
                info.isCheckable = true
                info.isChecked = host.isSelected
            }
        })
    }

    private inner class Grid : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        var cells: List<Cell> = emptyList()
            private set

        fun submit(next: List<Cell>) {
            val old = cells
            cells = next
            val appended = next.size > old.size && old.isNotEmpty() && old.indices.all { same(old[it], next[it]) }
            if (appended) notifyItemRangeInserted(old.size, next.size - old.size) else notifyDataSetChanged()
        }

        private fun same(one: Cell, other: Cell) = when (one) {
            is Cell.Heading -> other is Cell.Heading && one.title == other.title
            is Cell.Icon -> other is Cell.Icon && one.entry === other.entry
        }

        override fun getItemCount() = cells.size
        override fun getItemViewType(position: Int) = if (cells[position] is Cell.Heading) 0 else 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view = activity.layoutInflater.cloneInContext(context).inflate(
                    if (viewType == 0) R.layout.item_icon_heading else R.layout.item_icon_picker, parent, false)
            if (viewType == 1) announceAsChoice(view)
            return object : RecyclerView.ViewHolder(view) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val cell = cells[position]) {
                is Cell.Heading -> (holder.itemView as TextView).apply {
                    setText(cell.title)
                    setTextColor(accentInk)
                }
                is Cell.Icon -> with(holder.itemView) {
                    val entry = cell.entry
                    findViewById<ImageView>(R.id.icon_picker_image).apply {
                        setImageDrawable(entry.drawable(context))
                        if (entry.tintable) setColorFilter(onSurface) else clearColorFilter()
                    }
                    contentDescription = entry.label
                    isSelected = entry === picked
                    background = ring(isSelected, oval = false)
                    setOnClickListener {
                        val before = cells.indexOfFirst { it is Cell.Icon && it.entry === picked }
                        picked = entry
                        if (before >= 0) notifyItemChanged(before)
                        notifyItemChanged(holder.bindingAdapterPosition)
                        drawChoice()
                    }
                }
            }
        }
    }

    private companion object {
        /** The narrowest a cell gets: 56dp across and high leaves a finger its 48. */
        const val CELL_DP = 72

        /** What the clock's own colours lack, and their names. */
        val OWN: Map<Int, Int> = linkedMapOf(
                0xFFFFFFFF.toInt() to R.string.transport_white,
                0xFFE5484D.toInt() to R.string.icon_color_red,
                0xFFF76B15.toInt() to R.string.icon_color_orange,
                0xFF30A46C.toInt() to R.string.icon_color_green,
                0xFF0091FF.toInt() to R.string.icon_color_blue,
                0xFF8E4EC6.toInt() to R.string.icon_color_purple)

        val PRESETS: List<Int> = OWN.keys.toList() + FixedInk.NAMES.map { requireNotNull(FixedInk.of(it)) }
    }
}
