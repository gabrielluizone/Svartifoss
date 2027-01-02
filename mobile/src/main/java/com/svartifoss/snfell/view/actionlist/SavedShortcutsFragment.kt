package com.svartifoss.snfell.view.actionlist

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.NinePatchDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Vibrator
import android.provider.Settings
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.h6ah4i.android.widget.advrecyclerview.animator.DraggableItemAnimator
import com.h6ah4i.android.widget.advrecyclerview.draggable.DraggableItemAdapter
import com.h6ah4i.android.widget.advrecyclerview.draggable.ItemDraggableRange
import com.h6ah4i.android.widget.advrecyclerview.draggable.RecyclerViewDragDropManager
import com.h6ah4i.android.widget.advrecyclerview.utils.AbstractDraggableItemViewHolder
import com.matejdro.wearutils.miscutils.VibratorCompat
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.PlayPlaylistShortcutAction
import com.svartifoss.snfell.actions.PlaylistShortcutActionSync
import com.svartifoss.snfell.actions.ShortcutMenuPlanner
import com.svartifoss.snfell.common.QueueShortcutImport
import com.svartifoss.snfell.common.QueueShortcutLink
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.databinding.FragmentSavedShortcutsBinding
import com.svartifoss.snfell.di.GlobalConfig
import com.svartifoss.snfell.music.ChosenCover
import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.music.PlaylistShortcutStorage
import com.svartifoss.snfell.music.PublicLinkMetadata
import com.svartifoss.snfell.music.ShortcutArtworkFetcher
import com.svartifoss.snfell.music.ShortcutArtworkStore
import com.svartifoss.snfell.music.ShortcutCovers
import com.svartifoss.snfell.music.StreamingService
import com.svartifoss.snfell.music.StreamingShortcutLinks
import com.svartifoss.snfell.music.StreamingShortcutRoutes
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.lookup.OnlineLookup
import com.svartifoss.snfell.view.lookup.OnlineLookupOffer
import com.svartifoss.snfell.view.showRoundCover
import com.svartifoss.snfell.view.styleAsBetaBadge
import dagger.android.support.AndroidSupportInjection
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The same library backs the Actions page and the standalone Android share target. */
@SuppressLint("NotifyDataSetChanged")
class SavedShortcutsFragment : Fragment(R.layout.fragment_saved_shortcuts),
        RecyclerViewDragDropManager.OnItemDragEventListener {

    @Inject
    @GlobalConfig
    lateinit var actionConfig: ActionConfig

    private var _binding: FragmentSavedShortcutsBinding? = null
    private val binding get() = _binding!!
    private var editor: BottomSheetDialog? = null
    private val shortcuts = mutableListOf<PlaylistShortcut>()
    private var menuLinks = emptySet<String>()
    private lateinit var listAdapter: ShortcutsAdapter
    private lateinit var dragDropManager: RecyclerViewDragDropManager
    private lateinit var vibrator: Vibrator
    private var synced = false
    private var artworkJob: Job? = null

    /** Where the picked picture goes, for as long as the system's picker is open. */
    private var onCoverPicked: ((ByteArray) -> Unit)? = null
    private val coverPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val receiver = onCoverPicked.also { onCoverPicked = null }
        if (uri == null || receiver == null || view == null) return@registerForActivityResult
        val appContext = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val png = withContext(Dispatchers.IO) { ChosenCover.read(appContext, uri) }
            if (png != null) receiver(png)
            else Notice.error(appContext, R.string.shortcut_cover_unreadable)
        }
    }

    private fun pickCover(onPicked: (ByteArray) -> Unit) {
        onCoverPicked = onPicked
        try {
            coverPicker.launch("image/*")
        } catch (_: ActivityNotFoundException) {
            Notice.error(requireContext(), R.string.shortcut_cover_unreadable)
        }
    }

    override fun onAttach(context: Context) {
        AndroidSupportInjection.inject(this)
        super.onAttach(context)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentSavedShortcutsBinding.bind(view)
        vibrator = requireContext().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        val recycler = binding.recycler
        dragDropManager = RecyclerViewDragDropManager().apply {
            setInitiateOnLongPress(true)
            setInitiateOnMove(false)
            setInitiateOnTouch(false)
            onItemDragEventListener = this@SavedShortcutsFragment
            setDraggingItemShadowDrawable(ResourcesCompat.getDrawable(
                    resources, R.drawable.material_shadow_z3, null) as NinePatchDrawable)
        }
        listAdapter = ShortcutsAdapter()
        recycler.adapter = dragDropManager.createWrappedAdapter(listAdapter)
        recycler.itemAnimator = DraggableItemAnimator()
        recycler.layoutManager = LinearLayoutManager(requireContext())
        if (!RowBlocks.group(recycler)) {
            recycler.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        }
        dragDropManager.attachRecyclerView(recycler)

        val accent = SvtfsAccent.resolve(requireContext())
        val foreground = SvtfsAccent.contrastSafe(requireContext(), accent)
        binding.betaBadge.styleAsBetaBadge()
        binding.buttonReloadCovers.setOnClickListener { onReloadCovers() }
        binding.buttonPaste.apply {
            setTextColor(foreground)
            iconTint = ColorStateList.valueOf(foreground)
            setOnClickListener { pasteShortcutFromClipboard() }
        }
        reloadLibrary()
    }

    override fun onResume() {
        super.onResume()
        // A picker can save a shortcut while the pager keeps this page alive.
        reloadLibrary()
        if (!synced) {
            PlaylistShortcutStorage.syncToWatch(requireContext(), shortcuts.toList())
            synced = true
        }
        refreshArtwork()
    }

    private fun reloadLibrary() {
        val latest = PlaylistShortcutStorage.load(requireContext())
        if (shortcuts != latest) {
            shortcuts.clear()
            shortcuts.addAll(latest)
        }
        updateLibraryState()
        listAdapter.notifyDataSetChanged()
    }

    override fun onDestroyView() {
        editor?.dismiss()
        editor = null
        artworkJob = null
        dragDropManager.release()
        binding.recycler.adapter = null
        _binding = null
        super.onDestroyView()
    }

    fun importShortcut(intent: Intent) {
        if (!handleIncomingQueueShortcut(intent)) handleIncomingShare(intent)
    }

    fun addShortcut() = showShortcutDialog()

    private fun buzz() {
        if (isHapticEnabled()) {
            VibratorCompat.vibrate(vibrator, 25)
        }
    }

    private fun isHapticEnabled(): Boolean {
        val setting = Settings.System.getInt(
                requireContext().contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 0)
        return setting != 0
    }

    /** Opens the editor from a long-pressed queue row on the watch. */
    private fun handleIncomingQueueShortcut(incomingIntent: Intent): Boolean {
        if (incomingIntent.action != QueueShortcutImport.ACTION) return false

        val link = QueueShortcutLink.candidate(
                incomingIntent.getStringExtra(QueueShortcutImport.EXTRA_LINK))
        if (link == null) {
            Notice.error(requireContext(), R.string.playlist_shortcut_queue_link_unavailable)
            return true
        }

        showShortcutDialog(
                initialName = incomingIntent.getStringExtra(QueueShortcutImport.EXTRA_NAME)
                        ?.trim().orEmpty(),
                initialLink = link
        )
        return true
    }

    override fun onItemDragStarted(position: Int) = buzz()
    override fun onItemDragPositionChanged(fromPosition: Int, toPosition: Int) = Unit
    override fun onItemDragFinished(fromPosition: Int, toPosition: Int, result: Boolean) = buzz()
    override fun onItemDragMoveDistanceUpdated(offsetX: Int, offsetY: Int) = Unit

    /** Accepts the standard text payload emitted by music apps' Share buttons. The editor remains
     * the confirmation boundary: receiving a link never saves or opens it automatically. */
    private fun handleIncomingShare(incomingIntent: Intent) {
        if (incomingIntent.action != Intent.ACTION_SEND ||
                incomingIntent.type?.startsWith("text/") != true) return

        val sharedText = incomingIntent.getCharSequenceExtra(Intent.EXTRA_TEXT)
                ?.toString().orEmpty()
        val link = StreamingShortcutLinks.extractSharedLink(sharedText)
        if (link == null) {
            Notice.error(requireContext(), R.string.playlist_shortcut_import_invalid)
            return
        }
        showShortcutDialog(
                initialName = StreamingShortcutLinks.suggestedName(
                        sharedText,
                        incomingIntent.getStringExtra(Intent.EXTRA_SUBJECT)
                ),
                initialLink = link
        )
    }

    private fun pasteShortcutFromClipboard() {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.coerceToText(requireContext())?.toString().orEmpty()
        val link = StreamingShortcutLinks.extractSharedLink(text)
        if (link == null) {
            Notice.error(requireContext(), R.string.playlist_shortcut_clipboard_invalid)
            return
        }
        showShortcutDialog(
                initialName = StreamingShortcutLinks.suggestedName(text),
                initialLink = link
        )
    }

    /** Moves a shortcut without requiring a drag gesture. TalkBack exposes this through the
     *  custom "Move up/down" actions below; hardware keyboards use Ctrl+Up/Down. */
    private fun moveItemAccessibly(holder: ShortcutViewHolder, offset: Int): Boolean {
        val fromPosition = holder.bindingAdapterPosition
        val toPosition = fromPosition + offset
        if (fromPosition == RecyclerView.NO_POSITION || toPosition !in shortcuts.indices) {
            return false
        }

        val name = shortcuts[fromPosition].name
        val moved = shortcuts.removeAt(fromPosition)
        shortcuts.add(toPosition, moved)
        persist()
        listAdapter.notifyItemMoved(fromPosition, toPosition)

        holder.itemView.post {
            holder.itemView.requestFocus()
            holder.itemView.announceForAccessibility(
                    getString(
                            R.string.actions_moved_to_position,
                            name,
                            toPosition + 1,
                            shortcuts.size
                    )
            )
        }
        return true
    }

    private fun showShortcutDialog(
            editIndex: Int? = null,
            initialName: String = "",
            initialLink: String = ""
    ) {
        editor?.dismiss()
        val existing = editIndex?.let { shortcuts.getOrNull(it) ?: return }
        editor = StreamingLinkSheet(requireContext(), existing = existing, menuLinks = menuLinks,
                pickCover = ::pickCover) { shortcut, add, cover ->
            if (editIndex != null) {
                val previous = shortcuts.getOrNull(editIndex) ?: return@StreamingLinkSheet
                val updated = ShortcutMenuPlanner.edited(previous, shortcut.name, shortcut.link)
                shortcuts[editIndex] = updated
                // Before the lists go to the watch below. A picture the user chose belongs to the
                // shortcut and not to its link, so it also stays when the link changes.
                if (cover != null || updated.link != previous.link) {
                    ShortcutArtworkStore.setChosen(requireContext(), updated.link,
                            if (cover != null) cover.png
                            else ShortcutArtworkStore.getChosen(requireContext(), previous.link))
                }
                persist()
                PlaylistShortcutActionSync.propagateEdit(requireContext().applicationContext, actionConfig,
                        previous.link, updated.name, updated.link, newCover = cover != null)
            } else {
                val plan = ShortcutMenuPlanner.plan(shortcuts, menuLinks, shortcut.name, shortcut.link)
                if (plan.addedToLibrary) {
                    shortcuts.add(plan.shortcut)
                    persist()
                }
                if (add && plan.addedToMenu) {
                    appendToMenu(listOf(plan.shortcut))
                } else if (!plan.addedToLibrary) {
                    Notice.info(requireContext(), getString(R.string.shortcut_already_saved, plan.shortcut.name),
                            picture = coverOf(plan.shortcut))
                }
                binding.recycler.scrollToPosition(shortcuts.indexOf(plan.shortcut))
            }
            updateLibraryState()
            listAdapter.notifyDataSetChanged()
            refreshArtwork()
            // Last, because it reads the menu as the edit left it.
            if (editIndex != null && add != ShortcutMenuPlanner.isInMenu(menuLinks, shortcut.link)) {
                toggleInMenu(shortcuts[editIndex])
            }
        }.show(initialName, initialLink)
    }

    /** Puts [shortcut] in the watch menu or takes it out, as the bolt does for the quick panel. */
    private fun toggleInMenu(shortcut: PlaylistShortcut) {
        buzz()
        val key = StreamingShortcutLinks.canonicalize(shortcut.link)
        if (key !in menuLinks) {
            appendToMenu(listOf(shortcut))
            return
        }
        val menu = actionConfig.getActionList()
        val removed = menu.actions.withIndex().filter { (_, action) ->
            action is PlayPlaylistShortcutAction && StreamingShortcutLinks.canonicalize(action.link) == key
        }
        val rows = removed.map { it.value }
        menu.actions = menu.actions - rows.toSet()
        menu.commit()
        updateLibraryState()
        listAdapter.notifyDataSetChanged()
        Notice.done(requireContext(), getString(R.string.shortcut_removed_from_menu), shortcut.name, coverOf(shortcut),
                Notice.Action(R.string.playlist_shortcut_undo) {
                    // The same rows at the same places, with the name, the picture and the bolt they had.
                    menu.actions = ShortcutMenuPlanner.putBack(menu.actions, removed)
                    menu.commit()
                    showUndone()
                })
    }

    /** Undo can be pressed on another tab, where this page is gone and there is nothing to draw,
     *  or on the page beside this one, which shows the menu. */
    private fun showUndone() {
        if (_binding == null) return
        reloadLibrary()
        parentFragmentManager.fragments.filterIsInstance<ActionListFragment>()
                .forEach { it.onMenuChangedElsewhere() }
    }

    private fun coverOf(shortcut: PlaylistShortcut): Drawable? =
            ShortcutCovers.forLink(requireContext(), shortcut.link)?.let { BitmapDrawable(resources, it) }

    /** Menu order is independent of library order. */
    private fun appendToMenu(additions: List<PlaylistShortcut>) {
        if (additions.isEmpty()) return
        val menu = actionConfig.getActionList()
        menu.actions = menu.actions + additions.map {
            PlayPlaylistShortcutAction(requireContext().applicationContext, it.name, it.link)
        }
        menu.commit()
        updateLibraryState()
        listAdapter.notifyDataSetChanged()
        Notice.done(requireContext(), getString(R.string.shortcut_added_to_menu), additions.joinToString { it.name },
                coverOf(additions.first()))
    }

    private fun openShortcutMenu(anchor: View, position: Int) {
        val shortcut = shortcuts.getOrNull(position) ?: return
        val popup = PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.playlist_shortcut_options, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.shortcut_edit -> showShortcutDialog(position)
                R.id.shortcut_open -> openShortcutLink(shortcut)
                R.id.shortcut_copy -> copyShortcutLink(shortcut)
                R.id.shortcut_duplicate -> duplicateShortcut(position)
                R.id.shortcut_share -> shareShortcut(shortcut)
                R.id.shortcut_delete -> removeShortcut(position)
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        popup.show()
    }

    /** Uses the same app/default/chooser policy as a launch requested from the watch. */
    private fun openShortcutLink(shortcut: PlaylistShortcut) {
        if (!StreamingShortcutLinks.isSafeLink(shortcut.link)) {
            Notice.error(requireContext(), R.string.playlist_shortcut_open_failed)
            return
        }

        val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
        val openMode = preferences.getString(StreamingShortcutLinks.OPEN_MODE_KEY, null)
                ?: if (preferences.getBoolean(
                                StreamingShortcutLinks.PREFER_INSTALLED_APP_KEY,
                                true
                        )) StreamingShortcutLinks.OPEN_MODE_APP
                else StreamingShortcutLinks.OPEN_MODE_DEFAULT
        val browserLink = StreamingShortcutLinks.forBrowser(shortcut.link)
        if (openMode == StreamingShortcutLinks.OPEN_MODE_CHOOSER) {
            val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_VIEW, Uri.parse(browserLink)),
                    getString(R.string.streaming_shortcut_choose_app)
            )
            try {
                startActivity(chooser)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall through to the regular error below.
            } catch (_: SecurityException) {
                // Fall through to the regular error below.
            }
        } else {
            val service = StreamingShortcutLinks.detect(shortcut.link)
            val targetPackage = StreamingShortcutRoutes.targetPackage(
                    requireContext(), preferences, service, openMode, shortcut.link)
            val primaryLink = StreamingShortcutRoutes.linkForTarget(
                    shortcut.link, service, targetPackage)
            if (startStreamingLink(primaryLink, targetPackage)) return
            if (targetPackage != null && startStreamingLink(browserLink, null)) return
        }

        Notice.error(requireContext(), R.string.playlist_shortcut_open_failed)
    }

    private fun startStreamingLink(link: String, targetPackage: String?): Boolean = try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).apply {
            setPackage(targetPackage)
        })
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun copyShortcutLink(shortcut: PlaylistShortcut) {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(shortcut.name, shortcut.link))
        Notice.done(requireContext(), R.string.playlist_shortcut_link_copied)
    }

    private fun duplicateShortcut(position: Int) {
        val source = shortcuts.getOrNull(position) ?: return
        var copyName = getString(R.string.playlist_shortcut_copy_name, source.name)
        var suffix = 2
        while (shortcuts.any { it.name.equals(copyName, ignoreCase = true) }) {
            copyName = getString(R.string.playlist_shortcut_copy_name_numbered, source.name, suffix++)
        }
        val insertAt = (position + 1).coerceAtMost(shortcuts.size)
        shortcuts.add(insertAt, source.copy(name = copyName))
        persist()
        listAdapter.notifyItemInserted(insertAt)
        updateLibraryState()
        Notice.done(requireContext(), getString(R.string.playlist_shortcut_duplicated, copyName),
                picture = coverOf(source))
    }

    private fun shareShortcut(shortcut: PlaylistShortcut) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, shortcut.name)
            putExtra(Intent.EXTRA_TEXT, "${shortcut.name}\n${shortcut.link}")
        }
        try {
            startActivity(Intent.createChooser(
                    sendIntent,
                    getString(R.string.playlist_shortcut_share_title)
            ))
        } catch (_: ActivityNotFoundException) {
            Notice.error(requireContext(), R.string.playlist_shortcut_share_failed)
        } catch (_: SecurityException) {
            Notice.error(requireContext(), R.string.playlist_shortcut_share_failed)
        }
    }

    private fun removeShortcut(position: Int) {
        if (position !in shortcuts.indices) {
            return
        }
        val appContext = requireContext().applicationContext
        val removed = shortcuts.removeAt(position)
        // Before the library is saved, which drops the pictures of a shortcut that left it.
        val cover = coverOf(removed)
        val fetched = ShortcutArtworkStore.getFetched(appContext, removed.link)
        val chosen = ShortcutArtworkStore.getChosen(appContext, removed.link)
        persist()
        listAdapter.notifyItemRemoved(position)
        updateLibraryState()

        Notice.done(requireContext(), getString(R.string.shortcut_deleted), removed.name, cover,
                Notice.Action(R.string.playlist_shortcut_undo) {
                    if (fetched != null) ShortcutArtworkStore.put(appContext, removed.link, fetched)
                    if (chosen != null) ShortcutArtworkStore.setChosen(appContext, removed.link, chosen)
                    PlaylistShortcutStorage.save(appContext, ShortcutMenuPlanner.putBack(
                            PlaylistShortcutStorage.load(appContext), listOf(IndexedValue(position, removed))))
                    showUndone()
                })
    }

    /** Resets a recycled source-icon view from the full-bleed thumbnail presentation back to the
     *  padded, centered glyph/app-icon look. */
    private fun restoreGlyphSlot(view: ImageView) {
        val pad = resources.getDimensionPixelSize(R.dimen.list_disc_inset)
        view.setPadding(pad, pad, pad, pad)
        view.scaleType = ImageView.ScaleType.FIT_CENTER
    }

    private fun persist() {
        PlaylistShortcutStorage.save(requireContext(), shortcuts.toList())
        // The picture of a removed shortcut goes, unless the menu or a button still shows it.
        ShortcutArtworkStore.retainOnly(requireContext(),
                shortcuts.map { it.link } + PlaylistShortcutActionSync.assignedLinks(actionConfig))
    }

    /** The picker and share target can change the library while a download is in flight.
     * Merge by link into the latest persisted list, never into the snapshot we fetched. */
    private fun refreshArtwork(force: Boolean = false) {
        val appContext = requireContext().applicationContext
        if (shortcuts.isEmpty() || !ShortcutArtworkFetcher.isEnabled(appContext)) return
        if (artworkJob?.isActive == true) return
        if (force) {
            Notice.info(requireContext(), R.string.playlist_shortcuts_reloading_covers)
        }
        val snapshot = shortcuts.distinctBy { it.link }
        artworkJob = viewLifecycleOwner.lifecycleScope.launch {
            val (coversChanged, metadata) = withContext(Dispatchers.IO) {
                val changed = ShortcutArtworkFetcher.ensureCachedAll(appContext, snapshot, force)
                changed to fetchPublicMetadata(snapshot, force)
            }
            if (!ShortcutArtworkFetcher.isEnabled(appContext)) return@launch
            val latest = PlaylistShortcutStorage.load(appContext)
            val updated = ShortcutMenuPlanner.withMetadata(latest, metadata)
            if (updated != latest) {
                PlaylistShortcutStorage.save(appContext, updated)
            } else if (coversChanged) {
                PlaylistShortcutStorage.syncToWatch(appContext, latest)
            }
            if (coversChanged || updated != latest) {
                // Assigned rows travel separately from the saved-shortcuts DataItem.
                actionConfig.getActionList().retransmit()
            }
            if (coversChanged || updated != shortcuts) reloadLibrary()
            if (force) {
                Notice.done(requireContext(), R.string.playlist_shortcuts_covers_reloaded)
            }
            // A link saved during the fetch still needs its first lookup.
            if (updated.any { entry -> snapshot.none { it.link == entry.link } }) {
                artworkJob = null
                refreshArtwork()
            }
        }
    }

    /** Looks up each link at most once unless the explicit reload button asks for a refresh. */
    private fun fetchPublicMetadata(
            shortcuts: List<PlaylistShortcut>,
            force: Boolean = false
    ): Map<String, PublicLinkMetadata?> = shortcuts
            .filter { force || !it.metadataChecked }
            .associate { shortcut ->
                shortcut.link to ShortcutArtworkFetcher
                        .lookupPublicMetadata(shortcut.link)
            }

    private fun updateLibraryState() {
        val count = shortcuts.size
        binding.emptyContainer.isVisible = count == 0
        binding.recycler.isVisible = count != 0
        binding.listSummary.visibility = if (count == 0) View.INVISIBLE else View.VISIBLE
        binding.listSummary.text = resources.getQuantityString(R.plurals.playlist_shortcuts_summary, count, count)
        binding.buttonReloadCovers.isVisible = count != 0
        menuLinks = actionConfig.getActionList().actions.filterIsInstance<PlayPlaylistShortcutAction>()
                .mapTo(mutableSetOf()) { StreamingShortcutLinks.canonicalize(it.link) }
        OnlineLookupOffer.bindCard(binding.onlineLookupOffer.root, OnlineLookup.SHORTCUT_DETAILS,
                useful = count != 0) { turnedOn ->
            if (turnedOn) refreshArtwork()
        }
    }

    private fun onReloadCovers() {
        if (OnlineLookup.SHORTCUT_DETAILS.isOn(requireContext())) {
            refreshArtwork(force = true)
            return
        }
        OnlineLookupOffer.ask(requireContext(), OnlineLookup.SHORTCUT_DETAILS) {
            updateLibraryState()
            refreshArtwork(force = true)
        }
    }

    private inner class ShortcutsAdapter : RecyclerView.Adapter<ShortcutViewHolder>(),
            DraggableItemAdapter<ShortcutViewHolder> {
        init {
            setHasStableIds(true)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShortcutViewHolder {
            val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_playlist_shortcut, parent, false)
            return ShortcutViewHolder(view)
        }

        override fun onBindViewHolder(holder: ShortcutViewHolder, position: Int) {
            val shortcut = shortcuts[position]
            holder.name.text = shortcut.name
            holder.subtitle.text = PlaylistShortcutStorage.describe(
                    requireContext(), shortcut)
            val service = StreamingShortcutLinks.detect(shortcut.link)
            // The cover the watch shows for it: the fetched one (opt-in), else the drawn one in
            // the service's colours with the player's mark - see ShortcutCovers.
            val cover = com.svartifoss.snfell.music.ShortcutCovers.forLink(
                    requireContext(), shortcut.link)
            if (cover != null) {
                holder.sourceIcon.showRoundCover(BitmapDrawable(resources, cover))
            } else {
                restoreGlyphSlot(holder.sourceIcon)
                holder.sourceIcon.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.svtfs_on_surface
                    )
                )
                holder.sourceIcon.setImageResource(
                    if (service == StreamingService.YOUTUBE_MUSIC) R.drawable.ic_yt_music
                    else R.drawable.ic_music_note
                )
            }
            val key = StreamingShortcutLinks.canonicalize(shortcut.link)
            val inMenu = key in menuLinks
            holder.inMenu.apply {
                setImageResource(if (inMenu) R.drawable.ic_playlist_add_check else R.drawable.ic_playlist_add)
                imageTintList = ColorStateList.valueOf(if (inMenu) holder.accent
                        else ContextCompat.getColor(context, R.color.svtfs_text_secondary))
                isSelected = inMenu
                val label = getString(if (inMenu) R.string.add_menu_remove else R.string.add_menu_title)
                contentDescription = getString(R.string.playlist_subtitle_format, shortcut.name, label)
                androidx.appcompat.widget.TooltipCompat.setTooltipText(this, label)
                setOnClickListener {
                    shortcuts.getOrNull(holder.bindingAdapterPosition)?.let(::toggleInMenu)
                }
            }
            holder.moreOptions.contentDescription =
                    getString(R.string.playlist_shortcut_more_options, shortcut.name)
            holder.moreOptions.setOnClickListener {
                openShortcutMenu(holder.moreOptions, holder.bindingAdapterPosition)
            }
            holder.itemView.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index == RecyclerView.NO_POSITION) {
                    return@setOnClickListener
                }

                showShortcutDialog(index)
            }
        }

        override fun getItemCount(): Int = shortcuts.size

        override fun getItemId(position: Int): Long =
                System.identityHashCode(shortcuts[position]).toLong()

        override fun onGetItemDraggableRange(holder: ShortcutViewHolder, position: Int): ItemDraggableRange? = null

        override fun onCheckCanDrop(draggingPosition: Int, dropPosition: Int): Boolean = true

        override fun onCheckCanStartDrag(holder: ShortcutViewHolder, position: Int, x: Int, y: Int): Boolean = true

        override fun onMoveItem(fromPosition: Int, toPosition: Int) {
            val moved = shortcuts.removeAt(fromPosition)
            shortcuts.add(toPosition, moved)
            persist()
        }

        override fun onItemDragStarted(position: Int) = Unit
        override fun onItemDragFinished(fromPosition: Int, toPosition: Int, result: Boolean) = Unit
    }

    private inner class ShortcutViewHolder(itemView: View) : AbstractDraggableItemViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.name)
        val subtitle: TextView = itemView.findViewById(R.id.subtitle)
        val sourceIcon: ImageView = itemView.findViewById(R.id.source_icon)
        val inMenu: ImageButton = itemView.findViewById(R.id.shortcut_in_menu)
        val moreOptions: ImageButton = itemView.findViewById(R.id.more_options)
        val accent = SvtfsAccent.contrastSafe(itemView.context, SvtfsAccent.resolve(itemView.context))

        init {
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
                    if (position < shortcuts.lastIndex) {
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
                    R.id.accessibility_action_move_up -> moveItemAccessibly(this@ShortcutViewHolder, -1)
                    R.id.accessibility_action_move_down -> moveItemAccessibly(this@ShortcutViewHolder, 1)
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
                                this@ShortcutViewHolder,
                                if (keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1
                        )
                    }
                    true
                }
            }
        }
    }

}
