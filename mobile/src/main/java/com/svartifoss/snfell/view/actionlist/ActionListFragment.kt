package com.svartifoss.snfell.view.actionlist

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.NinePatchDrawable
import android.os.Bundle
import android.os.PersistableBundle
import android.os.Vibrator
import android.provider.Settings
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.os.ConfigurationCompat
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.h6ah4i.android.widget.advrecyclerview.animator.DraggableItemAnimator
import com.h6ah4i.android.widget.advrecyclerview.draggable.DraggableItemAdapter
import com.h6ah4i.android.widget.advrecyclerview.draggable.ItemDraggableRange
import com.h6ah4i.android.widget.advrecyclerview.draggable.RecyclerViewDragDropManager
import com.h6ah4i.android.widget.advrecyclerview.utils.AbstractDraggableItemViewHolder
import com.matejdro.wearutils.miscutils.VibratorCompat
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.svtfsRuntimeAccent
import com.svartifoss.snfell.actions.OpenMenuAction
import com.svartifoss.snfell.actions.OpenPlaylistShortcutsAction
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.PlayPlaylistShortcutAction
import com.svartifoss.snfell.actions.ShortcutMenuPlanner
import com.svartifoss.snfell.actions.appplay.AppPlayAction
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.QuickPanelBlockType
import com.svartifoss.snfell.common.QuickPanelStack
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.CustomIconStorage
import com.svartifoss.snfell.databinding.FragmentActionListBinding
import com.svartifoss.snfell.di.InjectableViewModelFactory
import com.svartifoss.snfell.di.LocalActivityConfig
import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.music.PlaylistShortcutStorage
import com.svartifoss.snfell.util.IdentifiedItem
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.showRoundCover
import com.svartifoss.snfell.view.watchface.QuickPanelEditorActivity
import dagger.android.support.AndroidSupportInjection
import javax.inject.Inject

@SuppressLint("NotifyDataSetChanged")
class ActionListFragment : Fragment(), RecyclerViewDragDropManager.OnItemDragEventListener {
    companion object {
        private const val REQUEST_CODE_EDIT_WINDOW = 1031
        private const val STATE_LAST_EDITED_ACTION_POSITION = "LastEditedActionPosition"
    }

    private val viewModel: ActionListViewModel by viewModels { viewModelFactory }
    private var _binding: FragmentActionListBinding? = null
    private val binding get() = checkNotNull(_binding)
    private lateinit var listItemAdapter: ListItemAdapter
    private lateinit var adapter: RecyclerView.Adapter<ListItemHolder>
    private lateinit var dragDropManager: RecyclerViewDragDropManager
    private lateinit var vibrator: Vibrator

    private var actions: List<IdentifiedItem<PhoneAction>> = emptyList()
    private var ignoreNextUpdate: Boolean = false
    private var lastEditedActionPosition = -1

    @Inject
    lateinit var viewModelFactory: InjectableViewModelFactory<ActionListViewModel>

    @Inject
    lateinit var customIconStorage: CustomIconStorage

    @Inject
    @LocalActivityConfig
    lateinit var actionConfig: ActionConfig

    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidSupportInjection.inject(this)
        super.onCreate(savedInstanceState)

        if (savedInstanceState != null) {
            lastEditedActionPosition = savedInstanceState.getInt(STATE_LAST_EDITED_ACTION_POSITION)
        }

        vibrator = requireContext().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_LAST_EDITED_ACTION_POSITION, lastEditedActionPosition)

        super.onSaveInstanceState(outState)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentActionListBinding.inflate(layoutInflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recycler = binding.recycler

        dragDropManager = RecyclerViewDragDropManager()
        dragDropManager.setInitiateOnLongPress(true)
        dragDropManager.setInitiateOnMove(false)
        dragDropManager.setInitiateOnTouch(false)
        dragDropManager.onItemDragEventListener = this
        dragDropManager.setDraggingItemShadowDrawable(ResourcesCompat.getDrawable(
                resources,
                R.drawable.material_shadow_z3,
                null) as NinePatchDrawable)

        listItemAdapter = ListItemAdapter()
        @Suppress("UNCHECKED_CAST")
        adapter = dragDropManager.createWrappedAdapter(listItemAdapter) as RecyclerView.Adapter<ListItemHolder>
        recycler.adapter = adapter
        recycler.itemAnimator = DraggableItemAnimator()
        recycler.layoutManager =
                LinearLayoutManager(
                        context,
                        LinearLayoutManager.VERTICAL,
                        false
                )

        if (!RowBlocks.group(recycler)) {
            recycler.addItemDecoration(
                    DividerItemDecoration(
                            context,
                            DividerItemDecoration.VERTICAL
                    )
            )
        }
        dragDropManager.attachRecyclerView(recycler)

        binding.quickPanelRow.setOnClickListener {
            startActivity(QuickPanelEditorActivity.createIntent(requireContext()))
        }
        viewModel.actions.observe(viewLifecycleOwner, actionListListener)
        viewModel.openActionEditor.observe(viewLifecycleOwner, openEditDialogListener)
    }

    override fun onResume() {
        super.onResume()
        // The adjacent page can append rows or rename shortcuts while this page is off screen.
        viewModel.refreshFromConfig()
        val swipe = ButtonInfo(false, SwipeGesture.UP, GESTURE_SINGLE_TAP)
        val opensMenu = actionConfig.getPlayingConfig().getScreenAction(swipe) is OpenMenuAction &&
                actionConfig.getStoppedConfig().getScreenAction(swipe) is OpenMenuAction
        binding.menuGesture.setText(if (opensMenu) R.string.actions_intro else R.string.actions_menu)
    }

    /** The menu was changed by something other than this page while it was on screen. */
    fun onMenuChangedElsewhere() {
        if (isResumed) viewModel.refreshFromConfig()
    }

    override fun onDestroyView() {
        dragDropManager.release()
        binding.recycler.adapter = null
        _binding = null
        super.onDestroyView()
    }

    fun addAction() {
        lastEditedActionPosition = -1
        startActivityForResult(editorIntent(), REQUEST_CODE_EDIT_WINDOW)
    }

    private fun editorIntent() = Intent(requireContext(), ActionEditorActivity::class.java)
            .putExtra(ActionEditorActivity.EXTRA_ACCENT, svtfsRuntimeAccent())

    private val actionListListener = Observer<List<IdentifiedItem<PhoneAction>>?> {
        if (it == null) {
            return@Observer
        }

        this.actions = it

        binding.actionListEmpty.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
        binding.recycler.visibility = if (it.isEmpty()) View.GONE else View.VISIBLE
        binding.actionListSummary.visibility = if (it.isEmpty()) View.GONE else View.VISIBLE
        binding.actionListSummary.text = resources.getQuantityString(
                R.plurals.actions_list_summary,
                it.size,
                it.size
        )

        if (!ignoreNextUpdate) {
            adapter.notifyDataSetChanged()
        }
        ignoreNextUpdate = false
    }

    private val openEditDialogListener = Observer<Int?> {
        if (it == null || it < 0) {
            return@Observer
        }

        lastEditedActionPosition = it

        val intent = editorIntent()
        intent.putExtra(ActionEditorActivity.EXTRA_ACTION, actions[it].item.serialize())
        startActivityForResult(intent, REQUEST_CODE_EDIT_WINDOW)
    }

    /** A favourite can be saved before the panel has a Favourites block. Never silently
     * rearrange the panel or imply that the new favourite is already visible there. */
    private fun offerFavoritesBlock() {
        val raw = Preferences.getString(PreferenceManager.getDefaultSharedPreferences(requireContext()),
                MiscPreferences.WEAR_QUICK_PANEL_BLOCKS)
        if (QuickPanelStack.resolve(raw).any { it.type == QuickPanelBlockType.FAVORITES }) return
        Notice.info(requireContext(), getString(R.string.actions_favorites_hint),
                action = Notice.Action(R.string.quick_panel_editor_add_block) {
                    it.startActivity(QuickPanelEditorActivity.createIntent(it, showBlocks = true))
                })
    }

    private fun buzz() {
        if (isHapticEnabled()) {
            VibratorCompat.vibrate(vibrator, 25)
        }
    }

    private fun isHapticEnabled(): Boolean {
        val contentResolver = requireActivity().contentResolver

        val setting = Settings.System.getInt(contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED, 0)
        return setting != 0
    }

    override fun onItemDragStarted(position: Int) {
        buzz()
    }

    override fun onItemDragPositionChanged(fromPosition: Int, toPosition: Int) = Unit

    override fun onItemDragFinished(fromPosition: Int, toPosition: Int, result: Boolean) {
        buzz()
    }

    override fun onItemDragMoveDistanceUpdated(offsetX: Int, offsetY: Int) = Unit

    /** Moves an action without requiring a drag gesture. TalkBack exposes this through the
     *  custom "Move up/down" actions below; hardware keyboards use Ctrl+Up/Down. */
    private fun moveItemAccessibly(holder: ListItemHolder, offset: Int): Boolean {
        val fromPosition = holder.bindingAdapterPosition
        val toPosition = fromPosition + offset
        if (fromPosition == RecyclerView.NO_POSITION || toPosition !in actions.indices) {
            return false
        }

        val actionTitle = holder.text.text
        ignoreNextUpdate = true
        viewModel.moveItem(fromPosition, toPosition)
        listItemAdapter.notifyItemMoved(fromPosition, toPosition)

        holder.itemView.post {
            holder.itemView.requestFocus()
            holder.itemView.announceForAccessibility(
                    getString(
                            R.string.actions_moved_to_position,
                            actionTitle,
                            toPosition + 1,
                            actions.size
                    )
            )
        }
        return true
    }


    /** Before Android 13 AppCompat applies the in-app language to activities. Actions loaded
     * from disk use the application context, which can still be in the system language. */
    private fun displayTitle(action: PhoneAction): String {
        val context = requireContext()
        if (action.customTitle != null || ConfigurationCompat.getLocales(resources.configuration) ==
                ConfigurationCompat.getLocales(context.applicationContext.resources.configuration)) {
            return action.title
        }
        return PhoneAction.deserialize<PhoneAction>(context, action.serialize())?.title ?: action.title
    }

    private inner class ListItemAdapter : RecyclerView.Adapter<ListItemHolder>(),
            DraggableItemAdapter<ListItemHolder> {
        init {
            setHasStableIds(true)
        }

        override fun onBindViewHolder(holder: ListItemHolder, position: Int) {
            val phoneAction = actions[position].item

            holder.text.text = displayTitle(phoneAction)
            val detail = when (phoneAction) {
                is OpenPlaylistShortcutsAction -> getString(R.string.action_show_streaming_library)
                is PlayPlaylistShortcutAction -> PlaylistShortcutStorage.describe(requireContext(),
                        PlaylistShortcut(phoneAction.playlistName, phoneAction.link))
                else -> null
            }
            holder.detail.text = detail
            holder.detail.visibility = if (detail.isNullOrBlank() || detail == holder.text.text)
                View.GONE else View.VISIBLE
            bindQuickPin(holder, phoneAction.inQuickPanel)

            // A streaming destination is listed with its cover, as the watch's menu lists it -
            // this screen *is* that menu, edited from the phone.
            customIconStorage.listCover(phoneAction)?.let {
                holder.icon.showRoundCover(it)
                return
            }
            holder.icon.scaleType = ImageView.ScaleType.FIT_CENTER

            val icon = customIconStorage[phoneAction]
            if (phoneAction.iconTintable) {
                // Theme-aware, not Color.BLACK: a hardcoded black icon disappears against
                // the dark theme's circle background.
                holder.icon.setColorFilter(phoneAction.iconInk.over(
                        ContextCompat.getColor(requireContext(), R.color.svtfs_on_surface)))
            } else {
                holder.icon.clearColorFilter()
            }
            holder.icon.setImageDrawable(icon)

            // App launcher icons already carry their own shape - the circle backdrop makes
            // them read as an icon-in-a-dish, so it stays reserved for glyph-style icons.
            if (phoneAction is AppPlayAction && phoneAction.customIconUri == null) {
                holder.icon.background = null
                holder.icon.setPadding(0, 0, 0, 0)
            } else {
                holder.icon.setBackgroundResource(R.drawable.circle_icon_bg)
                val pad = resources.getDimensionPixelSize(R.dimen.list_disc_inset)
                holder.icon.setPadding(pad, pad, pad, pad)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListItemHolder {
            val view = layoutInflater.inflate(R.layout.item_action_list, parent, false)
            return ListItemHolder(view)
        }

        /** The star that puts this entry on the quick panel's favourites block. */
        private fun bindQuickPin(holder: ListItemHolder, pinned: Boolean) {
            val context = requireContext()
            val tint = if (pinned) {
                com.svartifoss.snfell.view.SvtfsAccent.contrastSafe(
                        context, com.svartifoss.snfell.view.SvtfsAccent.resolve(context))
            } else {
                ContextCompat.getColor(context, R.color.svtfs_text_secondary)
            }
            holder.quickPin.setColorFilter(tint)
            holder.quickPin.setImageResource(if (pinned) R.drawable.ic_bolt_filled else R.drawable.ic_bolt)
            holder.quickPin.isSelected = pinned
            val label = getString(if (pinned) R.string.actions_quick_pin_remove
                    else R.string.actions_quick_pin_add)
            holder.quickPin.contentDescription = getString(R.string.playlist_subtitle_format,
                    holder.text.text, label)
        }

        override fun getItemCount(): Int = actions.size

        override fun getItemId(position: Int): Long = actions[position].id.toLong()

        override fun onGetItemDraggableRange(holder: ListItemHolder, position: Int): ItemDraggableRange? = null

        override fun onCheckCanDrop(draggingPosition: Int, dropPosition: Int): Boolean = true

        override fun onCheckCanStartDrag(holder: ListItemHolder, position: Int, x: Int, y: Int): Boolean {
            return true
        }

        override fun onMoveItem(fromPosition: Int, toPosition: Int) {
            ignoreNextUpdate = true
            viewModel.moveItem(fromPosition, toPosition)
        }

        override fun onItemDragStarted(position: Int) = Unit

        override fun onItemDragFinished(fromPosition: Int, toPosition: Int, result: Boolean) = Unit
    }

    private inner class ListItemHolder(itemView: View) : AbstractDraggableItemViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.icon)
        val text: TextView = itemView.findViewById(R.id.text)
        val detail: TextView = itemView.findViewById(R.id.action_detail)
        val quickPin: ImageView = itemView.findViewById(R.id.quick_pin)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) viewModel.editAction(position)
            }
            quickPin.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    buzz()
                    val pinned = !actions[position].item.inQuickPanel
                    viewModel.setInQuickPanel(position, pinned)
                    if (pinned) offerFavoritesBlock()
                }
            }

            ViewCompat.setAccessibilityDelegate(itemView, object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfoCompat
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    val position = bindingAdapterPosition
                    if (position == RecyclerView.NO_POSITION) return

                    if (position > 0) {
                        info.addAction(
                                AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                        R.id.accessibility_action_move_up,
                                        getString(R.string.actions_move_up)
                                )
                        )
                    }
                    if (position < actions.lastIndex) {
                        info.addAction(
                                AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                        R.id.accessibility_action_move_down,
                                        getString(R.string.actions_move_down)
                                )
                        )
                    }
                }

                override fun performAccessibilityAction(
                    host: View,
                    action: Int,
                    args: Bundle?
                ): Boolean = when (action) {
                    R.id.accessibility_action_move_up -> moveItemAccessibly(this@ListItemHolder, -1)
                    R.id.accessibility_action_move_down -> moveItemAccessibly(this@ListItemHolder, 1)
                    else -> super.performAccessibilityAction(host, action, args)
                }
            })

            itemView.setOnKeyListener { _, keyCode, event ->
                val reorderKey = keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                        keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                if (!event.isCtrlPressed || !reorderKey) {
                    false
                } else {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        moveItemAccessibly(
                                this@ListItemHolder,
                                if (keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1
                        )
                    }
                    true
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_CODE_EDIT_WINDOW &&
                resultCode == Activity.RESULT_OK &&
                data != null) {
            if (data.getBooleanExtra(ActionEditorActivity.EXTRA_DELETING, false) && lastEditedActionPosition >= 0) {
                viewModel.deleteAction(lastEditedActionPosition)
                lastEditedActionPosition = -1
                return
            }

            val actionBundle = data.getParcelableExtra<PersistableBundle>(
                    ActionEditorActivity.EXTRA_ACTION) ?: return

            val newAction = PhoneAction.deserialize<PhoneAction>(requireContext(), actionBundle) ?: return

            val otherLinks = viewModel.actions.value.orEmpty().mapIndexedNotNull { index, row ->
                if (index == lastEditedActionPosition) null else (row.item as? PlayPlaylistShortcutAction)?.link
            }
            if (newAction is PlayPlaylistShortcutAction &&
                    ShortcutMenuPlanner.isInMenu(otherLinks, newAction.link)) {
                Notice.info(requireContext(), getString(R.string.add_menu_already, newAction.title))
            } else if (lastEditedActionPosition < 0) {
                viewModel.addAction(newAction)
                _binding?.recycler?.scrollToPosition(viewModel.actions.value.orEmpty().lastIndex)
            } else {
                viewModel.actionEditFinished(newAction, lastEditedActionPosition)
            }

            lastEditedActionPosition = -1
        }

        super.onActivityResult(requestCode, resultCode, data)
    }
}
