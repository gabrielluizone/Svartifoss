package com.svartifoss.snfell.view.watchface

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.util.LruCache
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.watchface.home.WatchLookThumbnailer
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The picture picker, for the styles of [VisualChoiceCatalog] and the Background page's layer
 * styles.
 *
 * Above, the user's own watch, large, drawn live by the same preview as the Watch tab, with the
 * highlighted value on it; a swipe moves to the values beside it. Below, every value at once, each
 * cell showing only the thing being chosen ([VisualChoiceCatalog.element]) - a mini button shape is
 * one button, a queue style one row - so it can be read, and is then seen in place above. A tap
 * only highlights; "Use this" at the bottom is what writes, so looking around costs nothing, and Back
 * leaves everything as it was. On a built-in theme the caller may also show "Restore default", to
 * put the setting back as that layout ships.
 *
 * Every cell's picture comes from [WatchLookThumbnailer], drawn as the cell comes into view and held
 * while a list moves; nothing outlives the window. A cell is the preview's [key] candidate set to
 * `pictureValue(value)`, plus the companion values picking it would also write, so a picture and the
 * result of picking it come from the same code. For a preference the two are the same value; a
 * background layer's style, which is not a preference, is drawn as the whole stack with that one
 * layer's style replaced.
 */
internal object VisualChoiceDialog {

    /** Keeps the large previews showing what the docked one does: the song, the icons, the watch. */
    interface LivePreviews {
        fun attach(preview: WatchPreviewView)
        fun detach(preview: WatchPreviewView)
    }

    /** The largest the watch is drawn, so a tablet does not fill the screen with it. */
    private const val PREVIEW_MAX_DP = 300

    /** Room left beside the watch for the neighbours to peek in. */
    private const val PREVIEW_SIDE_DP = 88

    /** The watch's share of an upright screen's height; the grid has what is left. */
    private const val PREVIEW_HEIGHT_SHARE = 0.34f

    /** Room above and below the watch, where its shadow falls. */
    private const val PREVIEW_MARGIN_DP = 16

    private const val PEEK_GAP_DP = 16
    private const val NEIGHBOUR_ALPHA = 0.4f
    private const val NEIGHBOUR_SCALE = 0.86f

    /** What a grid cell's margins and padding take from its width; see item_visual_choice. */
    private const val CELL_SPACING_DP = 12
    private const val HIGHLIGHT_FILL_ALPHA = 0x1F

    /** Tells a cell only the highlight moved, so its picture is left alone. */
    private val HIGHLIGHT = Any()

    fun show(
            activity: Activity,
            title: CharSequence?,
            key: String,
            labels: Array<CharSequence>,
            values: Array<CharSequence>,
            selected: String?,
            pictures: WatchLookThumbnailer,
            live: LivePreviews,
            ringColor: Int,
            companions: (String) -> Map<String, Any?> = { emptyMap() },
            pictureValue: (String) -> String = { it },
            onChosen: (String) -> Unit
    ): Dialog {
        val dialog = Dialog(activity, R.style.SvtfsPickerDialog)
        // The activity's inflater, so AppCompat still puts its own views in, with the dialog's theme.
        val root = activity.layoutInflater.cloneInContext(dialog.context)
                .inflate(R.layout.dialog_visual_choice, null)
        dialog.setContentView(root, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dialog.window?.let {
            SystemBars.fillDialog(it, root, darkMarks = !PhoneTheme.isDark(activity))
        }

        root.findViewById<TextView>(R.id.choice_title).text = title
        root.findViewById<View>(R.id.choice_back).setOnClickListener { dialog.dismiss() }
        val picker = Picker(root, key, labels, values.map(CharSequence::toString), selected,
                pictures, live, ringColor, companions, pictureValue)
        // A container round its label, so it is said to be a button.
        asButton(root.findViewById(R.id.choice_restore))
        root.findViewById<MaterialButton>(R.id.choice_use).apply {
            val onAccent = ColorStateList.valueOf(SvtfsAccent.foregroundFor(ringColor))
            backgroundTintList = ColorStateList.valueOf(ringColor)
            setTextColor(onAccent)
            iconTint = onAccent
            setOnClickListener {
                val value = picker.highlighted
                dialog.dismiss()
                onChosen(value)
            }
        }
        dialog.setOnDismissListener { picker.close() }
        dialog.show()
        return dialog
    }

    private fun asButton(view: View) = ViewCompat.setAccessibilityDelegate(
            view, object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = Button::class.java.name
                }
            })

    /** One open picker: which value is highlighted, and the two views that show it. */
    private class Picker(
            root: View,
            private val key: String,
            private val labels: Array<CharSequence>,
            private val values: List<String>,
            selected: String?,
            private val pictures: WatchLookThumbnailer,
            private val live: LivePreviews,
            private val ringColor: Int,
            private val companions: (String) -> Map<String, Any?>,
            private val pictureValue: (String) -> String
    ) {
        private val context = root.context
        private val density = context.resources.displayMetrics.density
        private val element = VisualChoiceCatalog.element(key)
        private val pager: ViewPager2 = root.findViewById(R.id.choice_pager)
        private val grid: RecyclerView = root.findViewById(R.id.choice_grid)
        private val name: TextView = root.findViewById(R.id.choice_name)
        private val position: TextView = root.findViewById(R.id.choice_position)

        /** The stored value's place, or -1 when it is not offered. */
        private val stored = values.indexOf(selected)
        private var current = stored.coerceAtLeast(0)
        private val attached = HashSet<WatchPreviewView>()
        private var pagerMoving = false
        private var gridMoving = false

        val highlighted: String get() = values[current]

        init {
            showName()
            setUpPreview()
            setUpGrid()
        }

        fun close() {
            pictures.cancelChoices()
            // Closed mid-fling: the theme strip shares this renderer and must not stay held.
            pictures.hold(false)
            attached.forEach(live::detach)
            attached.clear()
            grid.adapter = null
            pager.adapter = null
        }

        private fun dp(value: Int) = (value * density).roundToInt()

        private fun setUpPreview() {
            val metrics = context.resources.displayMetrics
            val upright = context.resources.configuration.orientation !=
                    Configuration.ORIENTATION_LANDSCAPE
            // Upright the watch takes a share of the screen and the grid the rest; on its side it
            // takes the height the layout leaves it.
            val share = min(dp(PREVIEW_MAX_DP), min(metrics.widthPixels - dp(PREVIEW_SIDE_DP),
                    (metrics.heightPixels * PREVIEW_HEIGHT_SHARE).roundToInt()))
            if (upright) pager.updateLayoutParams { height = share + dp(PREVIEW_MARGIN_DP) }
            pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(index: Int) {
                    if (index == current) return
                    highlight(index)
                    showInGrid(index)
                }

                override fun onPageScrollStateChanged(state: Int) {
                    pagerMoving = state != ViewPager2.SCROLL_STATE_IDLE
                    holdWhileMoving()
                }
            })
            pager.doOnPreDraw {
                val size = if (upright) share else min(dp(PREVIEW_MAX_DP),
                        min(pager.width - dp(PREVIEW_SIDE_DP) / 2,
                                pager.height - dp(PREVIEW_MARGIN_DP))).coerceAtLeast(1)
                // The neighbours peek in at the sides, so a swipe is seen to be there.
                val side = ((pager.width - size - dp(PEEK_GAP_DP)) / 2).coerceAtLeast(0)
                (pager.getChildAt(0) as RecyclerView).apply {
                    setPadding(side, 0, side, 0)
                    clipToPadding = false
                    clipChildren = false
                }
                pager.offscreenPageLimit = 1
                pager.setPageTransformer { page, offset ->
                    val away = min(1f, abs(offset))
                    page.alpha = 1f - away * (1f - NEIGHBOUR_ALPHA)
                    page.scaleX = 1f - away * (1f - NEIGHBOUR_SCALE)
                    page.scaleY = page.scaleX
                }
                pager.adapter = PageAdapter(size)
                pager.setCurrentItem(current, false)
            }
        }

        private fun setUpGrid() {
            // A picture arriving redraws its cell; an animated change would make it flicker.
            grid.itemAnimator = null
            // Nothing is drawn while the grid moves: a picture costs more than a frame, so drawing
            // during a fling stuttered. What is on screen when it rests is drawn then.
            grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(view: RecyclerView, state: Int) {
                    gridMoving = state != RecyclerView.SCROLL_STATE_IDLE
                    holdWhileMoving()
                }
            })
            grid.doOnPreDraw {
                val available = grid.width - grid.paddingLeft - grid.paddingRight
                val columns = (available / dp(element.minCellDp)).coerceIn(2, 8)
                val width = (available / columns - dp(CELL_SPACING_DP)).coerceAtLeast(1)
                val aspect = pictures.elementAspect(
                        key, pictureValue(highlighted), companions(highlighted), element)
                val layout = GridLayoutManager(context, columns)
                grid.layoutManager = layout
                grid.adapter = CellAdapter(width, (width * aspect).roundToInt().coerceAtLeast(1))
                // Opens on the current choice, with the ones before it showing too.
                if (current >= columns) layout.scrollToPositionWithOffset(current, grid.height / 3)
            }
        }

        private fun holdWhileMoving() = pictures.hold(pagerMoving || gridMoving)

        /** A tap in the grid: the watch above turns to it, sliding only from a neighbour. */
        private fun pick(index: Int) {
            val near = abs(index - current) <= 1
            highlight(index)
            pager.setCurrentItem(index, near)
        }

        private fun highlight(index: Int) {
            if (index == current) return
            val previous = current
            current = index
            grid.adapter?.notifyItemChanged(previous, HIGHLIGHT)
            grid.adapter?.notifyItemChanged(index, HIGHLIGHT)
            showName()
        }

        private fun showName() {
            name.text = labels[current]
            position.text = context.getString(
                    if (current == stored) R.string.visual_choice_position_current
                    else R.string.visual_choice_position,
                    current + 1, values.size)
        }

        private fun showInGrid(index: Int) {
            val layout = grid.layoutManager as? GridLayoutManager ?: return
            if (index < layout.findFirstCompletelyVisibleItemPosition() ||
                    index > layout.findLastCompletelyVisibleItemPosition()) {
                grid.smoothScrollToPosition(index)
            }
        }

        private fun cellBackground(isHighlighted: Boolean): Drawable {
            val corner = context.resources.getDimension(R.dimen.chosen_picture_corner)
            val mask = GradientDrawable().apply {
                cornerRadius = corner
                setColor(Color.WHITE)
            }
            val ring = if (!isHighlighted) null else GradientDrawable().apply {
                cornerRadius = corner
                setColor(ColorUtils.setAlphaComponent(ringColor, HIGHLIGHT_FILL_ALPHA))
                setStroke(dp(2), ringColor)
            }
            val ripple = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.svtfs_ripple))
            return RippleDrawable(ripple, ring, mask)
        }

        private fun placeholder(): Drawable = GradientDrawable().apply {
            if (element.isDisc) shape = GradientDrawable.OVAL
            else cornerRadius = context.resources.getDimension(R.dimen.chosen_picture_corner)
            setColor(ContextCompat.getColor(context, R.color.svtfs_divider))
        }

        /** The watch with one value, page by page. */
        private inner class PageAdapter(private val size: Int) : RecyclerView.Adapter<Page>() {

            override fun getItemCount() = values.size

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Page {
                val view = LayoutInflater.from(parent.context)
                        .inflate(R.layout.item_visual_choice_page, parent, false)
                val preview = view.findViewById<WatchPreviewView>(R.id.visual_choice_preview)
                preview.updateLayoutParams {
                    width = size
                    height = size
                }
                return Page(view, preview)
            }

            override fun onBindViewHolder(page: Page, index: Int) {
                val value = values[index]
                page.preview.showPreference(key, pictureValue(value), companions(value))
            }

            override fun onViewAttachedToWindow(page: Page) {
                if (attached.add(page.preview)) live.attach(page.preview)
            }

            override fun onViewDetachedFromWindow(page: Page) {
                if (attached.remove(page.preview)) live.detach(page.preview)
            }
        }

        private class Page(view: View, val preview: WatchPreviewView) : RecyclerView.ViewHolder(view)

        /** Every value at once, each cell only the thing being chosen. */
        private inner class CellAdapter(
                private val pictureWidth: Int,
                private val pictureHeight: Int
        ) : RecyclerView.Adapter<Cell>() {

            /** This picker's pictures, by value; dropped with it. */
            private val drawn = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
                override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
            }

            override fun getItemCount() = values.size

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Cell {
                val view = LayoutInflater.from(parent.context)
                        .inflate(R.layout.item_visual_choice, parent, false)
                val picture = view.findViewById<ImageView>(R.id.visual_choice_picture)
                picture.updateLayoutParams { height = pictureHeight }
                val cell = Cell(view, picture)
                view.setOnClickListener {
                    val index = cell.bindingAdapterPosition
                    if (index != RecyclerView.NO_POSITION) pick(index)
                }
                ViewCompat.setAccessibilityDelegate(view, object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                            host: View,
                            info: AccessibilityNodeInfoCompat
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = RadioButton::class.java.name
                        info.isCheckable = true
                        info.isChecked = host.isSelected
                    }
                })
                return cell
            }

            override fun onBindViewHolder(cell: Cell, index: Int) {
                val value = values[index]
                cell.value?.takeIf { it != value }?.let { pictures.cancelChoice(key, pictureValue(it), cell) }
                cell.value = value
                cell.itemView.contentDescription = labels[index]
                showHighlight(cell, index == current)
                val ready = drawn[value]
                if (ready != null) {
                    cell.picture.setImageBitmap(ready)
                    return
                }
                cell.picture.setImageDrawable(placeholder())
                pictures.requestElement(
                        key, pictureValue(value), companions(value), element, pictureWidth, cell) { bitmap ->
                    drawn.put(value, bitmap)
                    if (cell.value == value) cell.picture.setImageBitmap(bitmap)
                }
            }

            override fun onBindViewHolder(cell: Cell, index: Int, payloads: MutableList<Any>) {
                if (payloads.isEmpty()) onBindViewHolder(cell, index)
                else showHighlight(cell, index == current)
            }

            override fun onViewRecycled(cell: Cell) {
                // A cell scrolled away before its turn: its picture is not needed any more.
                cell.value?.let { pictures.cancelChoice(key, pictureValue(it), cell) }
                cell.value = null
                cell.picture.setImageDrawable(null)
            }

            private fun showHighlight(cell: Cell, isHighlighted: Boolean) {
                cell.itemView.isSelected = isHighlighted
                cell.itemView.background = cellBackground(isHighlighted)
            }
        }

        private class Cell(view: View, val picture: ImageView) : RecyclerView.ViewHolder(view) {
            var value: String? = null
        }
    }
}
