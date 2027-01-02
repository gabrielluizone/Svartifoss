package com.svartifoss.snfell.view.buttonconfig

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PersistableBundle
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.PlayPlaylistShortcutAction
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.config.CustomIconStorage
import com.svartifoss.snfell.databinding.ItemPickerRailBinding
import com.svartifoss.snfell.databinding.PopupActionPickerBinding
import com.svartifoss.snfell.di.InjectableViewModelFactory
import com.svartifoss.snfell.view.IconRow
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.showRoundCover
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.actionlist.StreamingLinkSheet
import dagger.Provides
import dagger.android.AndroidInjection
import javax.inject.Inject
import javax.inject.Named

/**
 * Pick action, redesigned as one page (see [ActionPickerLayout]).
 *
 * It used to be a stack: a list of categories, each opening a page of its own, some opening a
 * third, and the streaming one opening a whole other window to add a link. Someone choosing an
 * action had to know where it lived before they could see it. Now every section is on one scrolling
 * page, the categories beside the list jump to a section (and follow the scroll, so you always
 * know where you are), the few sub-lists open in place, and a link is added from a sheet over the
 * same page. There is nothing to navigate and so nothing to get lost in.
 *
 * The keyboard stays down until the search field is tapped: opening this to pick "Next" should not
 * cost half the screen.
 */
class ActionPickerActivity : SvtfsActivity() {
    companion object {
        const val EXTRA_ACTION_BUNDLE = "Action"
        const val VIEW_MODEL_REQUEST_CODE = 7961
        const val EXTRA_DISPLAY_NONE = "DisplayNone"
        const val EXTRA_ACCENT = "Accent"
        const val EXTRA_SURFACE = "Surface"

        /** What is being set up, the input it belongs to and how that one is pressed. All optional. */
        const val EXTRA_HEADING = "Heading"
        const val EXTRA_INPUT_NAME = "InputName"
        const val EXTRA_GESTURE = "Gesture"

        /** The action it has now, serialized: marked in the list, which opens on it. */
        const val EXTRA_CURRENT_ACTION = "CurrentAction"

        private const val EXPANDED_CHEVRON_DEGREES = 90f
        private const val INDENT_DP = 28
    }

    private val viewModel: ActionPickerViewModel by viewModels { viewModelFactory }
    private lateinit var binding: PopupActionPickerBinding
    private lateinit var adapter: PickerAdapter
    private lateinit var layoutManager: LinearLayoutManager

    private var displayNone = false
    private var screen: PickerScreen? = null
    private var rail: List<ItemPickerRailBinding> = emptyList()
    private var railBuiltFor: List<String> = emptyList()
    private var litSection = -1
    private var current: PhoneAction? = null
    private var openedAtCurrent = false

    /** True from a tap on a category until the next drag: the scroll that tap causes must not hand
     *  the highlight to whichever section happens to end up at the top, which is not the one that
     *  was asked for when the last sections are too short to scroll to the top. */
    private var scrollingToSection = false

    private val accent by lazy { intent.getIntExtra(EXTRA_ACCENT, SvtfsAccent.resolve(this)) }
    private val accentText by lazy {
        SvtfsAccent.contrastSafe(accent, getColor(R.color.svtfs_surface), minimumContrast = 4.5)
    }

    @Inject
    lateinit var viewModelFactory: InjectableViewModelFactory<ActionPickerViewModel>

    @Inject
    lateinit var customIconStorage: CustomIconStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        displayNone = intent.getBooleanExtra(EXTRA_DISPLAY_NONE, true)

        AndroidInjection.inject(this)
        super.onCreate(savedInstanceState)

        binding = PopupActionPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        layoutManager = LinearLayoutManager(this)
        adapter = PickerAdapter()
        binding.recycler.layoutManager = layoutManager
        binding.recycler.adapter = adapter
        RowBlocks.group(binding.recycler, R.color.svtfs_window_row_block, R.dimen.row_block_window_side) {
            it is IconRow
        }
        binding.recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) scrollingToSection = false
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (!scrollingToSection) lightSectionForScroll()
            }
        })

        intent.getStringExtra(EXTRA_HEADING)?.let { binding.pickerTitle.text = it }
        intent.getStringExtra(EXTRA_INPUT_NAME)?.let {
            binding.pickerInputName.text = it
            binding.pickerInputName.isVisible = true
        }
        if (intent.hasExtra(EXTRA_GESTURE)) {
            binding.pickerGesture.gesture = intent.getIntExtra(EXTRA_GESTURE, 0)
            binding.pickerGesture.setColor(accentText)
            binding.pickerGesture.isVisible = true
        }
        current = intent.getParcelableExtra<PersistableBundle>(EXTRA_CURRENT_ACTION)
                ?.let { PhoneAction.deserialize<PhoneAction>(this, it) }
        // A list opened before, and rotated, keeps the place it was scrolled to.
        openedAtCurrent = savedInstanceState != null
        binding.cancelButton.setOnClickListener { finish() }

        binding.actionSearchInput.doAfterTextChanged {
            viewModel.setQuery(it?.toString().orEmpty())
        }
        binding.actionSearchInput.setOnEditorActionListener { view, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .hideSoftInputFromWindow(view.windowToken, 0)
                true
            } else {
                false
            }
        }

        viewModel.screen.observe(this, ::render)
        viewModel.selectedAction.observe(this, pickObserver)
        viewModel.activityStarter.observe(this, activityOpenObserver)
        viewModel.addLinkRequested.observe(this) { showAddLinkSheet() }

        // Back clears a search first, then closes: there is no page to go back to.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.actionSearchInput.text.isNullOrEmpty()) {
                    finish()
                } else {
                    binding.actionSearchInput.setText("")
                }
            }
        })

        setFinishOnTouchOutside(true)
    }

    private fun render(newScreen: PickerScreen) {
        screen = newScreen
        val layout = newScreen.layout

        binding.pickerRailScroll.isVisible = !newScreen.searching && layout.sectionIds.isNotEmpty()
        binding.actionSearchEmpty.isVisible = newScreen.searching && layout.rows.isEmpty()
        if (!newScreen.searching) buildRail(newScreen)

        // The list diffs off the main thread, so what is at the top is only known once it has been
        // applied. A group opening or closing moves every later section, and the lit shortcut with it.
        adapter.submit(layout.rows, newScreen.sections) {
            if (!newScreen.searching) openAtCurrent(layout.rows)
            if (!newScreen.searching && !scrollingToSection) lightSectionForScroll()
        }
    }

    /** Opens the list on the action the input already has, with the row before it still in sight. */
    private fun openAtCurrent(rows: List<PickerRow<PhoneAction>>) {
        if (openedAtCurrent) return
        openedAtCurrent = true
        val at = rows.indexOfFirst { it is PickerRow.Choice && isCurrent(it.action) }
        if (at > 0) binding.recycler.post { layoutManager.scrollToPositionWithOffset(at - 1, 0) }
    }

    /** The same rule the list tells its rows apart with. */
    private fun isCurrent(action: PhoneAction): Boolean =
            current?.let { it.javaClass == action.javaClass && it.title == action.title } == true

    // region Categories

    private fun buildRail(newScreen: PickerScreen) {
        val ids = newScreen.layout.sectionIds
        if (ids == railBuiltFor) return
        railBuiltFor = ids
        litSection = -1

        val byId = newScreen.sections.associateBy { it.id }
        binding.pickerRail.removeAllViews()
        rail = ids.mapIndexed { index, id ->
            ItemPickerRailBinding.inflate(layoutInflater, binding.pickerRail, true).apply {
                railLabel.text = byId[id]?.chipLabel.orEmpty()
                byId[id]?.let { railIcon.setImageResource(it.iconRes) }
                root.setOnClickListener { jumpToSection(index) }
            }
        }
        lightSection(0)
    }

    private fun jumpToSection(index: Int) {
        val start = screen?.layout?.sectionStarts?.getOrNull(index) ?: return
        scrollingToSection = true
        lightSection(index)
        layoutManager.scrollToPositionWithOffset(start, 0)
    }

    private fun lightSectionForScroll() {
        val current = screen ?: return
        if (current.searching) return
        val first = layoutManager.findFirstVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION) return
        val section = ActionPickerLayout.sectionAt(current.layout.sectionStarts, first)
        if (section >= 0) lightSection(section)
    }

    private fun lightSection(index: Int) {
        if (index == litSection || index !in rail.indices) return
        litSection = index
        rail.forEachIndexed { position, item ->
            val lit = position == index
            val color = if (lit) accentText else getColor(R.color.svtfs_text_secondary)
            item.railLabel.setTextColor(color)
            item.railIcon.setColorFilter(
                    if (lit && PhoneTheme.isExpressive(this)) getColor(R.color.svtfs_on_tonal) else color)
            item.root.isSelected = lit
        }

        // Keep the lit category in sight where the window is too low for all of them.
        val item = rail[index].root
        binding.pickerRailScroll.post {
            val scroll = binding.pickerRailScroll
            if (item.top < scroll.scrollY || item.bottom > scroll.scrollY + scroll.height) {
                scroll.smoothScrollTo(0, item.top)
            }
        }
    }

    // endregion

    /** Kept so it closes with this screen: forgotten, a rotation leaked its window and left its
     *  name lookup running, since the sheet only cancels that when it is dismissed. */
    private var linkSheet: com.google.android.material.bottomsheet.BottomSheetDialog? = null

    private fun showAddLinkSheet() {
        linkSheet?.dismiss()
        linkSheet = StreamingLinkSheet(this, picking = true) { shortcut, _, _ ->
            viewModel.selectedAction.value = PlayPlaylistShortcutAction(this, shortcut.name, shortcut.link)
        }.show()
    }

    override fun onDestroy() {
        linkSheet?.dismiss()
        linkSheet = null
        super.onDestroy()
    }

    private val pickObserver = androidx.lifecycle.Observer<PhoneAction?> {
        val resultIntent = Intent()
        resultIntent.putExtra(EXTRA_ACTION_BUNDLE, it?.serialize())
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    private val activityOpenObserver = androidx.lifecycle.Observer<Intent?> {
        if (it == null) {
            return@Observer
        }

        startActivityForResult(it, VIEW_MODEL_REQUEST_CODE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == VIEW_MODEL_REQUEST_CODE) {
            viewModel.onActivityResultReceived(requestCode, resultCode, data)
        }
    }

    // region List

    private inner class PickerAdapter :
            ListAdapter<PickerRow<PhoneAction>, RecyclerView.ViewHolder>(DIFF) {
        private var sections: Map<String, PickerSectionInfo> = emptyMap()

        fun submit(
                rows: List<PickerRow<PhoneAction>>,
                info: List<PickerSectionInfo>,
                onCommitted: () -> Unit
        ) {
            sections = info.associateBy { it.id }
            submitList(rows, onCommitted)
        }

        override fun getItemViewType(position: Int): Int =
                if (getItem(position) is PickerRow.Header) TYPE_HEADER else TYPE_ITEM

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
                if (viewType == TYPE_HEADER) {
                    HeaderHolder(layoutInflater.inflate(R.layout.item_picker_section, parent, false))
                } else {
                    ItemHolder(layoutInflater.inflate(R.layout.item_action, parent, false))
                }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = getItem(position)) {
                is PickerRow.Header -> (holder as HeaderHolder).bind(sections[row.sectionId])
                is PickerRow.Choice -> (holder as ItemHolder).bindChoice(row)
                is PickerRow.Group -> (holder as ItemHolder).bindGroup(row)
                is PickerRow.AddLink -> (holder as ItemHolder).bindAddLink(row)
            }
        }
    }

    private inner class HeaderHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.section_title)

        fun bind(info: PickerSectionInfo?) {
            title.text = info?.title.orEmpty()
            title.setTextColor(accentText)
        }
    }

    /**
     * The cover [action] is listed with, or null for the ones listed with their glyph.
     *
     * Remembered per action: building one reads the cover from disk, and for a saved shortcut asks
     * the package manager which app opens it, and a list that is scrolled binds the same row again
     * and again. A copy of the cached drawable is handed out each time, since one Drawable cannot
     * belong to two views.
     */
    private fun listCoverOf(action: PhoneAction): android.graphics.drawable.Drawable? {
        if (action.customIconUri != null) return null
        if (!listCovers.containsKey(action)) listCovers[action] = action.listCover
        val cached = listCovers[action] ?: return null
        return cached.constantState?.newDrawable(resources) ?: cached
    }

    private val listCovers = java.util.IdentityHashMap<PhoneAction, android.graphics.drawable.Drawable?>()

    private inner class ItemHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.icon)
        private val textView: TextView = itemView.findViewById(android.R.id.text1)
        private val subtitleView: TextView = itemView.findViewById(R.id.subtitle)
        private val chevronView: ImageView = itemView.findViewById(R.id.chevron)
        private val currentMark: ImageView = itemView.findViewById(R.id.current_mark)
        private val baseStart = itemView.paddingStart
        private var row: PickerRow<PhoneAction>? = null

        init {
            itemView.setOnClickListener {
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@setOnClickListener
                row?.let(viewModel::onRowTapped)
            }
        }

        fun bindChoice(choice: PickerRow.Choice<PhoneAction>) {
            row = choice
            bindAction(choice.action, indent = choice.indent)
            val subtitle = choice.breadcrumb
                    ?: getString(R.string.action_opens_more).takeIf { choice.action.opensMoreOptions }
            showSubtitle(subtitle)
            showChevron(choice.action.opensMoreOptions, expanded = false)
            showCurrent(isCurrent(choice.action))
            ViewCompat.setAccessibilityDelegate(itemView, null)
        }

        fun bindGroup(group: PickerRow.Group<PhoneAction>) {
            row = group
            bindAction(group.header, indent = false)
            showSubtitle(getString(R.string.action_opens_more))
            showChevron(true, expanded = group.expanded)
            showCurrent(false)
            ViewCompat.setAccessibilityDelegate(itemView, expandDelegate(group.expanded))
        }

        fun bindAddLink(add: PickerRow.AddLink) {
            row = add
            setIndent(false)
            // Rows are recycled: undo what a cover row did to the view.
            iconView.background = null
            iconView.scaleType = ImageView.ScaleType.FIT_CENTER
            iconView.setImageResource(R.drawable.ic_add_link)
            iconView.setColorFilter(accent)
            textView.setText(R.string.picker_add_link)
            showSubtitle(getString(R.string.picker_add_link_desc))
            showChevron(false, expanded = false)
            showCurrent(false)
            ViewCompat.setAccessibilityDelegate(itemView, null)
        }

        private fun bindAction(action: PhoneAction, indent: Boolean) {
            setIndent(indent)
            textView.text = action.title

            // A streaming destination is listed with its cover, in a circle: the picture the
            // watch's menu shows and the Actions tab lists. This picker used to draw the glyph its
            // *buttons* keep instead, so every liked-songs action here was the same thumbs-up
            // while the same destinations, one screen away, were covers.
            val cover = listCoverOf(action)
            if (cover != null) {
                iconView.showRoundCover(cover)
                return
            }
            // Rows are recycled: undo what a cover row did to the view.
            iconView.background = null
            iconView.scaleType = ImageView.ScaleType.FIT_CENTER
            if (action.iconTintable) {
                iconView.setColorFilter(action.iconInk.over(ContextCompat.getColor(
                        this@ActionPickerActivity, R.color.svtfs_on_surface)))
            } else {
                iconView.clearColorFilter()
            }
            iconView.setImageDrawable(customIconStorage[action])
        }

        private fun setIndent(indent: Boolean) {
            val extra = if (indent) (INDENT_DP * resources.displayMetrics.density).toInt() else 0
            itemView.setPaddingRelative(
                    baseStart + extra, itemView.paddingTop, itemView.paddingEnd, itemView.paddingBottom)
        }

        private fun showSubtitle(text: String?) {
            subtitleView.text = text
            subtitleView.isVisible = !text.isNullOrEmpty()
        }

        private fun showCurrent(isCurrent: Boolean) {
            itemView.isSelected = isCurrent
            currentMark.isVisible = isCurrent
            currentMark.setColorFilter(accentText)
            textView.setTextColor(if (isCurrent) accentText else getColor(R.color.svtfs_on_surface))
        }

        private fun showChevron(visible: Boolean, expanded: Boolean) {
            chevronView.isVisible = visible
            chevronView.rotation = if (expanded) EXPANDED_CHEVRON_DEGREES else 0f
        }

        /** A group is a disclosure: a screen reader should offer Expand / Collapse for it, not just
         *  "double tap to activate". */
        private fun expandDelegate(expanded: Boolean) = object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfoCompat
            ) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.addAction(
                        if (expanded) AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_COLLAPSE
                        else AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_EXPAND)
            }

            override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                if (action == AccessibilityNodeInfoCompat.ACTION_EXPAND ||
                        action == AccessibilityNodeInfoCompat.ACTION_COLLAPSE) {
                    return host.performClick()
                }
                return super.performAccessibilityAction(host, action, args)
            }
        }
    }

    // endregion

    @dagger.Module
    class Module {
        /** The catalogue is also the search index. Use the activity's language on pre-13
         * Android without retaining the activity across a configuration change. */
        @Provides
        @Named(ActionPickerViewModel.ARG_PICKER_CONTEXT)
        fun pickerContext(activity: ActionPickerActivity): Context =
                activity.applicationContext.createConfigurationContext(activity.resources.configuration)

        @Provides
        @Named(ActionPickerViewModel.ARG_SHOW_NONE)
        fun displayNone(actionPickerActivity: ActionPickerActivity) = actionPickerActivity.displayNone

        @Provides
        @Named(ActionPickerViewModel.ARG_SURFACE)
        fun surface(actionPickerActivity: ActionPickerActivity): ActionPickerSurface =
                ActionPickerSurface.fromExtra(
                        actionPickerActivity.intent.getStringExtra(EXTRA_SURFACE))
    }
}

private const val TYPE_HEADER = 0
private const val TYPE_ITEM = 1

/**
 * Rows are matched by what they are, not where they sit, so a group opening animates its children
 * in instead of redrawing the page. An action has no stable id, but its class plus its title
 * (which carries its parameters: "Set speed to 0.5×" and "…1×" are one class) tells rows apart.
 */
private val DIFF = object : DiffUtil.ItemCallback<PickerRow<PhoneAction>>() {
    override fun areItemsTheSame(
            oldItem: PickerRow<PhoneAction>,
            newItem: PickerRow<PhoneAction>
    ): Boolean = when {
        oldItem is PickerRow.Header && newItem is PickerRow.Header ->
            oldItem.sectionId == newItem.sectionId
        oldItem is PickerRow.Group && newItem is PickerRow.Group -> oldItem.id == newItem.id
        oldItem is PickerRow.AddLink && newItem is PickerRow.AddLink -> true
        oldItem is PickerRow.Choice && newItem is PickerRow.Choice ->
            oldItem.action.javaClass == newItem.action.javaClass &&
                    oldItem.action.title == newItem.action.title
        else -> false
    }

    override fun areContentsTheSame(
            oldItem: PickerRow<PhoneAction>,
            newItem: PickerRow<PhoneAction>
    ): Boolean = oldItem == newItem
}
