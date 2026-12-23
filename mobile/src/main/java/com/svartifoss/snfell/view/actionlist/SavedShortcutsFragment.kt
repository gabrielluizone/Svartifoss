package com.svartifoss.snfell.view.actionlist

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.NinePatchDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Vibrator
import android.provider.Settings
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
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
import com.google.android.material.snackbar.Snackbar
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
import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.music.PlaylistShortcutStorage
import com.svartifoss.snfell.music.PublicLinkMetadata
import com.svartifoss.snfell.music.ShortcutArtworkFetcher
import com.svartifoss.snfell.music.ShortcutArtworkStore
import com.svartifoss.snfell.music.StreamingService
import com.svartifoss.snfell.music.StreamingShortcutLinks
import com.svartifoss.snfell.music.StreamingShortcutRoutes
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.lookup.OnlineLookup
import com.svartifoss.snfell.view.lookup.OnlineLookupOffer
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
    private val selected = mutableSetOf<String>()
    private var menuLinks = emptySet<String>()
    private lateinit var listAdapter: ShortcutsAdapter
    private lateinit var dragDropManager: RecyclerViewDragDropManager
    private lateinit var vibrator: Vibrator
    private var synced = false
    private var artworkJob: Job? = null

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
        recycler.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        dragDropManager.attachRecyclerView(recycler)

        val accent = LyraAccent.resolve(requireContext())
        val foreground = LyraAccent.contrastSafe(requireContext(), accent)
        binding.betaBadge.styleAsBetaBadge()
        binding.buttonReloadCovers.setOnClickListener { onReloadCovers() }
        binding.buttonPaste.apply {
            setTextColor(foreground)
            iconTint = ColorStateList.valueOf(foreground)
            setOnClickListener { pasteShortcutFromClipboard() }
        }
        binding.addSelected.apply {
            backgroundTintList = ColorStateList.valueOf(accent)
            setTextColor(LyraAccent.foregroundFor(accent))
            setOnClickListener {
                appendToMenu(ShortcutMenuPlanner.additions(shortcuts, menuLinks, selected))
            }
        }
        savedInstanceState?.getStringArrayList(SELECTED)?.let(selected::addAll)
        reloadLibrary()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList(SELECTED, ArrayList(selected))
        super.onSaveInstanceState(outState)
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
            Toast.makeText(requireContext(), R.string.playlist_shortcut_queue_link_unavailable,
                    Toast.LENGTH_LONG).show()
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
            Toast.makeText(requireContext(), R.string.playlist_shortcut_import_invalid, Toast.LENGTH_LONG).show()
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
            Toast.makeText(requireContext(), R.string.playlist_shortcut_clipboard_invalid, Toast.LENGTH_LONG)
                    .show()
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
        editor = StreamingLinkSheet(requireContext(), existing = existing, menuLinks = menuLinks) { shortcut, add ->
            if (editIndex != null) {
                val previous = shortcuts.getOrNull(editIndex) ?: return@StreamingLinkSheet
                val updated = ShortcutMenuPlanner.edited(previous, shortcut.name, shortcut.link)
                shortcuts[editIndex] = updated
                persist()
                PlaylistShortcutActionSync.propagateEdit(requireContext().applicationContext, actionConfig,
                        previous.link, updated.name, updated.link)
            } else {
                val plan = ShortcutMenuPlanner.plan(shortcuts, menuLinks, shortcut.name, shortcut.link)
                if (plan.addedToLibrary) {
                    shortcuts.add(plan.shortcut)
                    persist()
                }
                if (add && plan.addedToMenu) {
                    appendToMenu(listOf(plan.shortcut))
                } else if (!plan.addedToLibrary) {
                    actionsSnackbar(getString(R.string.shortcut_already_saved,
                            plan.shortcut.name), Snackbar.LENGTH_SHORT).show()
                }
                binding.recycler.scrollToPosition(shortcuts.indexOf(plan.shortcut))
            }
            updateLibraryState()
            listAdapter.notifyDataSetChanged()
            refreshArtwork()
        }.show(initialName, initialLink)
    }

    /** One commit even when several links are selected. Menu order is independent of library order. */
    private fun appendToMenu(additions: List<PlaylistShortcut>) {
        if (additions.isEmpty()) return
        val menu = actionConfig.getActionList()
        menu.actions = menu.actions + additions.map {
            PlayPlaylistShortcutAction(requireContext().applicationContext, it.name, it.link)
        }
        menu.commit()
        updateLibraryState()
        listAdapter.notifyDataSetChanged()
        val names = additions.joinToString { it.name }
        actionsSnackbar(getString(R.string.add_menu_added, names),
                Snackbar.LENGTH_SHORT).show()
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
            Toast.makeText(requireContext(), R.string.playlist_shortcut_open_failed, Toast.LENGTH_SHORT).show()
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

        Toast.makeText(requireContext(), R.string.playlist_shortcut_open_failed, Toast.LENGTH_SHORT).show()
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
        Toast.makeText(requireContext(), R.string.playlist_shortcut_link_copied, Toast.LENGTH_SHORT).show()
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
        actionsSnackbar(
                getString(R.string.playlist_shortcut_duplicated, copyName),
                Snackbar.LENGTH_SHORT
        ).show()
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
            Toast.makeText(requireContext(), R.string.playlist_shortcut_share_failed, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(requireContext(), R.string.playlist_shortcut_share_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun removeShortcut(position: Int) {
        if (position !in shortcuts.indices) {
            return
        }
        val removed = shortcuts.removeAt(position)
        persist()
        listAdapter.notifyItemRemoved(position)
        updateLibraryState()

        actionsSnackbar(
                getString(R.string.playlist_shortcut_deleted, removed.name),
                Snackbar.LENGTH_LONG
        ).setAction(R.string.playlist_shortcut_undo) {
            if (_binding == null) return@setAction
            reloadLibrary()
            val restoreAt = position.coerceAtMost(shortcuts.size)
            shortcuts.add(restoreAt, removed)
            persist()
            listAdapter.notifyItemInserted(restoreAt)
            updateLibraryState()
        }.show()
    }

    /** Resets a recycled source-icon view from the full-bleed thumbnail presentation back to the
     *  padded, centered glyph/app-icon look. */
    private fun restoreGlyphSlot(view: ImageView) {
        val pad = (10 * resources.displayMetrics.density).toInt()
        view.setPadding(pad, pad, pad, pad)
        view.scaleType = ImageView.ScaleType.FIT_CENTER
        view.clipToOutline = false
    }

    private fun persist() {
        PlaylistShortcutStorage.save(requireContext(), shortcuts.toList())
        // A removed shortcut's cached thumbnail is no longer needed.
        ShortcutArtworkStore.retainOnly(
                requireContext(), shortcuts.map { it.link })
    }

    /** The picker and share target can change the library while a download is in flight.
     * Merge by link into the latest persisted list, never into the snapshot we fetched. */
    private fun refreshArtwork(force: Boolean = false) {
        val appContext = requireContext().applicationContext
        if (shortcuts.isEmpty() || !ShortcutArtworkFetcher.isEnabled(appContext)) return
        if (artworkJob?.isActive == true) return
        if (force) {
            Toast.makeText(requireContext(), R.string.playlist_shortcuts_reloading_covers,
                    Toast.LENGTH_SHORT).show()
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
                Toast.makeText(requireContext(), R.string.playlist_shortcuts_covers_reloaded,
                        Toast.LENGTH_SHORT).show()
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
        selected.retainAll(shortcuts.map { StreamingShortcutLinks.canonicalize(it.link) }.toSet())
        selected.removeAll(menuLinks)
        updateSelection()
        OnlineLookupOffer.bindCard(binding.onlineLookupOffer.root, OnlineLookup.SHORTCUT_DETAILS,
                useful = count != 0) { turnedOn ->
            if (turnedOn) refreshArtwork()
        }
    }

    private fun updateSelection() {
        binding.addSelected.isVisible = selected.isNotEmpty()
        binding.selectHint.isVisible = selected.isEmpty() &&
                shortcuts.any { StreamingShortcutLinks.canonicalize(it.link) !in menuLinks }
        binding.addSelected.text = resources.getQuantityString(
                R.plurals.add_menu_add_selected, selected.size, selected.size)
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
                // Full colour, filling the circular slot (the oval background clips it via
                // clipToOutline), never tinted or padded.
                holder.sourceIcon.imageTintList = null
                holder.sourceIcon.setPadding(0, 0, 0, 0)
                holder.sourceIcon.scaleType = ImageView.ScaleType.CENTER_CROP
                holder.sourceIcon.clipToOutline = true
                holder.sourceIcon.setImageBitmap(cover)
            } else {
                restoreGlyphSlot(holder.sourceIcon)
                holder.sourceIcon.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.lyra_on_surface
                    )
                )
                holder.sourceIcon.setImageResource(
                    if (service == StreamingService.YOUTUBE_MUSIC) R.drawable.ic_yt_music
                    else R.drawable.ic_music_note
                )
            }
            val key = StreamingShortcutLinks.canonicalize(shortcut.link)
            val inMenu = key in menuLinks
            holder.inMenu.isVisible = inMenu
            if (inMenu) {
                val status = getString(R.string.add_menu_in_menu)
                holder.inMenu.contentDescription = getString(R.string.playlist_subtitle_format,
                        shortcut.name, status)
                androidx.appcompat.widget.TooltipCompat.setTooltipText(holder.inMenu, status)
            }
            holder.check.apply {
                isVisible = !inMenu
                isChecked = key in selected
                contentDescription = getString(R.string.playlist_subtitle_format, shortcut.name,
                        getString(R.string.add_menu_title))
                setOnClickListener {
                    if (isChecked) selected.add(key) else selected.remove(key)
                    updateSelection()
                    // Intentional copies of a link share one menu destination.
                    listAdapter.notifyDataSetChanged()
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
        val inMenu: ImageView = itemView.findViewById(R.id.shortcut_in_menu)
        val check: CheckBox = itemView.findViewById(R.id.add_to_menu)
        val moreOptions: ImageButton = itemView.findViewById(R.id.more_options)

        init {
            val context = itemView.context
            val accent = LyraAccent.contrastSafe(context, LyraAccent.resolve(context))
            inMenu.imageTintList = ColorStateList.valueOf(accent)
            check.buttonTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(accent, ContextCompat.getColor(context, R.color.lyra_text_secondary)))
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

    private companion object {
        const val SELECTED = "selected_shortcuts"
    }
}
