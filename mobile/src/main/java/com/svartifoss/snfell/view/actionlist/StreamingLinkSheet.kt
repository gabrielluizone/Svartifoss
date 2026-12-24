package com.svartifoss.snfell.view.actionlist

import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.CompoundButton
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.doOnLayout
import androidx.core.widget.doAfterTextChanged
import androidx.preference.PreferenceManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.ShortcutMenuAddition
import com.svartifoss.snfell.actions.ShortcutMenuPlanner
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.music.ChosenCover
import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.music.PlaylistShortcutStorage
import com.svartifoss.snfell.music.ShortcutArtworkFetcher
import com.svartifoss.snfell.music.ShortcutArtworkStore
import com.svartifoss.snfell.music.ShortcutCovers
import com.svartifoss.snfell.music.StreamingShortcutLinks
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.MusicLoadingBarsView
import com.svartifoss.snfell.view.lookup.OnlineLookup
import com.svartifoss.snfell.view.lookup.OnlineLookupOffer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * One editor for the saved library, Android shares, watch queue imports and Pick action.
 * The picker saves and uses a link immediately. The library leaves menu placement up to the
 * user. Opening the sheet never reads the clipboard or raises the keyboard.
 */
class StreamingLinkSheet(
        private val context: Context,
        private val picking: Boolean = false,
        private val existing: PlaylistShortcut? = null,
        private val menuLinks: Collection<String> = emptyList(),
        /** Opens the phone's pictures. Null where the cover cannot be changed. */
        private val pickCover: ((onPicked: (ByteArray) -> Unit) -> Unit)? = null,
        private val onConfirmed: (shortcut: PlaylistShortcut, addToMenu: Boolean, cover: Cover?) -> Unit
) {
    /** What to do with the cover on saving: use [png], or the service's own again when it is null. */
    class Cover(val png: ByteArray?)

    private var newCover: Cover? = null
    private var coverView: CoverBannerView? = null
    /** The link whose cover is on screen while editing. Null before the first one is. */
    private var coverLink: String? = null
    private var largeCoverJob: Job? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val accent = LyraAccent.resolve(context)

    private lateinit var dialog: BottomSheetDialog
    private lateinit var rootView: View
    private lateinit var placeInMenu: CompoundButton
    /** Null while editing, where the switch itself says whether the shortcut is in the menu. */
    private var inMenuIcon: ImageView? = null
    private lateinit var linkLayout: TextInputLayout
    private lateinit var linkInput: TextInputEditText
    private lateinit var nameLayout: TextInputLayout
    private lateinit var nameInput: TextInputEditText
    private lateinit var detectedView: TextView
    private lateinit var lookupRow: View
    private lateinit var lookupBars: MusicLoadingBarsView
    private lateinit var lookupButton: MaterialButton
    private lateinit var lookupStatus: TextView
    private lateinit var lookupOffer: View
    private lateinit var shuffleHint: View
    private lateinit var addButton: MaterialButton
    private var library: List<PlaylistShortcut> = emptyList()

    /** The normalized link in the field, or null while what is typed is not a usable link. */
    private var currentLink: String? = null
    private var savedShortcut: PlaylistShortcut? = null

    /** True once the person has typed or edited the name, so a lookup never overwrites it. */
    private var nameTouchedByUser = false
    private var settingNameFromCode = false

    /** The link the name in the field was filled in for, when the name is not the person's own.
     *  A different link must not inherit it - a service with no lookup would otherwise leave the
     *  previous link's name on the next one, ready to be saved under the wrong title. */
    private var autoNameLink: String? = null
    private var lookupJob: Job? = null

    fun show(initialName: String = "", initialLink: String = ""): BottomSheetDialog {
        library = PlaylistShortcutStorage.load(context)

        val view = LayoutInflater.from(context).inflate(
                if (existing != null) R.layout.sheet_edit_shortcut else R.layout.sheet_streaming_link, null)
        roundTop(view)
        dialog = BottomSheetDialog(context)
        dialog.setContentView(view)
        dialog.window?.apply {
            // The sheet paints its own background; the window behind it must not show a second one.
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            // Hidden, not unspecified: with a text field in the window the system would otherwise
            // raise the keyboard the moment the sheet opens.
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        dialog.setOnDismissListener {
            lookupJob?.cancel()
            scope.cancel()
        }

        bindViews(view)
        applyMode(view)
        styleForAccent(view)
        wireLinkField()
        wireNameField()
        wireButtons(view)
        val name = existing?.name ?: initialName
        if (name.isNotBlank()) nameInput.setText(name)
        val link = existing?.link ?: initialLink
        if (link.isNotBlank()) linkInput.setText(StreamingShortcutLinks.stripShuffle(link))
        updateAddEnabled()
        setUpCover()

        dialog.show()
        dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
            sheet.background = ColorDrawable(Color.TRANSPARENT)
            BottomSheetBehavior.from(sheet).apply {
                skipCollapsed = true
                state = BottomSheetBehavior.STATE_EXPANDED
            }
        }
        return dialog
    }

    private fun setUpCover() {
        val shortcut = existing ?: return
        val coverView = coverView ?: return
        if (hasOwnPicture()) {
            coverLink = shortcut.link
            showCover(ShortcutCovers.forLink(context, shortcut.link))
        } else {
            showServiceCover(shortcut.link)
        }
        val pick = pickCover ?: return
        fun pickOne() = pick { png ->
            newCover = Cover(png)
            showCover(SampledBitmaps.decode(png, ChosenCover.SIZE_PX))
        }
        val coverButton = rootView.findViewById<View>(R.id.sheet_cover_button)
        coverButton.visibility = View.VISIBLE
        coverView.setOnClickListener {
            if (!hasOwnPicture()) {
                pickOne()
                return@setOnClickListener
            }
            PopupMenu(context, coverButton).apply {
                menu.add(R.string.shortcut_cover_pick).setOnMenuItemClickListener { pickOne(); true }
                menu.add(R.string.shortcut_cover_original).setOnMenuItemClickListener {
                    newCover = Cover(null)
                    showServiceCover(coverLink ?: shortcut.link)
                    true
                }
            }.show()
        }
    }

    private fun showCover(cover: Bitmap?) {
        val coverView = coverView ?: return
        if (cover == null) return
        coverView.setImageBitmap(cover)
        coverView.doOnLayout { tintHandle() }
    }

    /** The handle lies on the cover, so it is dark on a light one and light on a dark one. */
    private fun tintHandle() {
        val handle = rootView.findViewById<View>(R.id.sheet_handle) ?: return
        val behind = coverView?.colorBehind(handle) ?: return
        handle.backgroundTintList = ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(Legibility.ink(behind), HANDLE_ALPHA))
    }

    /** Whether the shortcut has a picture that the user chose, now or before. */
    private fun hasOwnPicture(): Boolean = newCover?.let { it.png != null }
            ?: (existing != null && ShortcutArtworkStore.getChosen(context, existing.link) != null)

    /** The cover [link] has without the user. The one kept for the lists is made for a watch and
     *  looks soft at the width of a phone, so a larger copy takes its place when there is one. */
    private fun showServiceCover(link: String) {
        coverLink = link
        showCover(ShortcutCovers.forLink(context, link, chosen = false))
        largeCoverJob?.cancel()
        largeCoverJob = scope.launch {
            // A link typed by hand changes with every key.
            if (link != existing?.link) delay(LOOKUP_DEBOUNCE_MS)
            val large = withContext(Dispatchers.IO) { ShortcutCovers.largeForLink(context, link) }
            if (large != null && !hasOwnPicture()) showCover(large)
        }
    }

    /** The cover reaches the top corners of the sheet, so they are cut here and not only painted. */
    private fun roundTop(sheet: View) {
        val radius = SHEET_CORNER_DP * context.resources.displayMetrics.density
        sheet.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                    outline.setRoundRect(0, 0, view.width, view.height + radius.toInt(), radius)
        }
        sheet.clipToOutline = true
    }

    private fun bindViews(view: View) {
        coverView = view.findViewById(R.id.sheet_cover)
        rootView = view.findViewById(R.id.sheet_root)
        placeInMenu = view.findViewById(R.id.sheet_place_in_menu)
        inMenuIcon = view.findViewById(R.id.sheet_in_menu)
        linkLayout = view.findViewById(R.id.sheet_link_layout)
        linkInput = view.findViewById(R.id.sheet_link_input)
        nameLayout = view.findViewById(R.id.sheet_name_layout)
        nameInput = view.findViewById(R.id.sheet_name_input)
        detectedView = view.findViewById(R.id.sheet_detected)
        lookupRow = view.findViewById(R.id.sheet_lookup_row)
        lookupBars = view.findViewById(R.id.sheet_lookup_bars)
        lookupButton = view.findViewById(R.id.sheet_lookup_button)
        lookupStatus = view.findViewById(R.id.sheet_lookup_status)
        lookupOffer = view.findViewById(R.id.sheet_lookup_offer)
        shuffleHint = view.findViewById(R.id.sheet_shuffle_hint)
        addButton = view.findViewById(R.id.sheet_add)
    }

    private fun applyMode(view: View) {
        if (existing != null) {
            ViewCompat.setAccessibilityPaneTitle(view, context.getString(R.string.playlist_shortcuts_edit))
            placeInMenu.isChecked = ShortcutMenuPlanner.isInMenu(menuLinks, existing.link)
            view.findViewById<View>(R.id.sheet_menu_row).setOnClickListener { placeInMenu.toggle() }
            // A long name takes a second line. The keyboard keeps its Done key, which a field
            // declared as multiline would lose.
            nameInput.setHorizontallyScrolling(false)
            nameInput.maxLines = 2
            view.findViewById<View>(R.id.sheet_name_edit).setOnClickListener {
                nameInput.requestFocus()
                nameInput.setSelection(nameInput.text?.length ?: 0)
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .showSoftInput(nameInput, InputMethodManager.SHOW_IMPLICIT)
            }
            return
        }
        view.findViewById<TextView>(R.id.sheet_title)
                .setText(if (picking) R.string.add_link_title else R.string.playlist_shortcuts_add)
        view.findViewById<TextView>(R.id.sheet_subtitle)
                .setText(if (picking) R.string.add_link_subtitle else R.string.playlist_shortcut_editor_hint)
        placeInMenu.visibility = if (picking) View.GONE else View.VISIBLE
        placeInMenu.setOnCheckedChangeListener { _, _ -> updateAddEnabled() }
    }

    /** The sheet is inflated from the static theme, so everything that should follow the accent
     *  the rest of the app is showing (which may be picked or taken from the album) is set here. */
    private fun styleForAccent(view: View) {
        val secondary = ContextCompat.getColor(context, R.color.lyra_text_secondary)
        val divider = ContextCompat.getColor(context, R.color.lyra_divider)
        val accentForeground = LyraAccent.contrastSafe(context, accent)
        val onAccent = LyraAccent.foregroundFor(accent)

        // A single stroke colour only affects the focused field. Keep the unfocused
        // outlines visible on the dark sheet too.
        val outline = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf()),
                intArrayOf(accentForeground, secondary))
        linkLayout.setBoxStrokeColorStateList(outline)
        nameLayout.setBoxStrokeColorStateList(outline)
        LyraAccent.applyToEditText(linkInput, accent)
        LyraAccent.applyToEditText(nameInput, accent)
        lookupBars.setBarsColor(accent)
        when (val paste = view.findViewById<View>(R.id.sheet_paste)) {
            is MaterialButton -> paste.setTextColor(accentForeground)
            is ImageButton -> {
                paste.imageTintList = ColorStateList.valueOf(accentForeground)
                TooltipCompat.setTooltipText(paste, paste.contentDescription)
                view.findViewById<ImageButton>(R.id.sheet_name_edit).imageTintList =
                        ColorStateList.valueOf(accentForeground)
            }
        }
        lookupButton.setTextColor(accentForeground)
        when (val control = placeInMenu) {
            is SwitchCompat -> {
                control.thumbTintList = accentCheckTint(secondary)
                control.trackTintList = ColorStateList(
                        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                        intArrayOf(ColorUtils.setAlphaComponent(accent, 0x80), divider))
            }
            else -> control.buttonTintList = accentCheckTint(secondary)
        }
        inMenuIcon?.let {
            it.imageTintList = ColorStateList.valueOf(accentForeground)
            TooltipCompat.setTooltipText(it, it.contentDescription)
        }

        // A tinted button shows no disabled state of its own: without the extra state the
        // unavailable "Add" would be indistinguishable from the ready one.
        val enabledStates = arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf())
        addButton.backgroundTintList = ColorStateList(enabledStates, intArrayOf(divider, accent))
        addButton.setTextColor(ColorStateList(enabledStates, intArrayOf(secondary, onAccent)))
    }

    private fun accentCheckTint(unchecked: Int) = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(accent, unchecked)
    )

    private fun wireLinkField() {
        linkInput.doAfterTextChanged { onLinkChanged(it?.toString().orEmpty()) }
    }

    private fun wireNameField() {
        nameInput.doAfterTextChanged {
            if (!settingNameFromCode) {
                // Emptying the field hands the name back to the lookup; anything typed keeps it.
                nameTouchedByUser = !it.isNullOrBlank()
            }
            nameLayout.error = null
            updateAddEnabled()
        }
        nameInput.setOnEditorActionListener { _, _, _ ->
            if (addButton.isEnabled) addTypedLink()
            true
        }
    }

    private fun wireButtons(root: View) {
        root.findViewById<View>(R.id.sheet_paste).setOnClickListener { pasteFromClipboard() }
        lookupButton.setOnClickListener { currentLink?.let { startLookup(it, debounce = false) } }
        addButton.setOnClickListener { addTypedLink() }
        linkInput.setOnFocusChangeListener { _, focused ->
            if (!focused && currentLink == null && linkLayout.error == null && !linkInput.text.isNullOrBlank()) {
                linkLayout.error = context.getString(R.string.playlist_shortcut_link_invalid)
            }
        }
    }

    private fun normalized(raw: String): String =
            StreamingShortcutLinks.extractSharedLink(raw) ?: StreamingShortcutLinks.canonicalize(raw)

    private fun pasteFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        val link = StreamingShortcutLinks.extractSharedLink(text)
                ?: StreamingShortcutLinks.canonicalize(text).takeIf(StreamingShortcutLinks::isSafeLink)
        if (link == null) {
            linkLayout.error = context.getString(R.string.playlist_shortcut_clipboard_invalid)
            return
        }
        // Share sheets hand over "<title> <link>"; keep the title as a starting name and leave
        // only the link in the field. A looked-up name replaces it if the lookup finds one.
        val guess = StreamingShortcutLinks.suggestedName(text)
        if (guess.isNotEmpty() && (!nameTouchedByUser || nameInput.text.isNullOrBlank())) {
            // Keyed the way onLinkChanged will see the link, or it would take the guess for a name
            // that belongs to some other link and clear it.
            setAutoName(guess, normalized(link))
        }
        linkInput.setText(link)
        linkInput.setSelection(linkInput.text?.length ?: 0)
    }

    private fun onLinkChanged(raw: String) {
        linkLayout.error = null
        val candidate = normalized(raw)
        val usable = raw.isNotBlank() && StreamingShortcutLinks.isSafeLink(candidate)
        lookupJob?.cancel()
        val destination = StreamingShortcutLinks.stripShuffle(candidate)
        val sameDestination = existing != null &&
                StreamingShortcutLinks.stripShuffle(existing.link) == destination
        val inMenu = usable && ShortcutMenuPlanner.isInMenu(menuLinks, destination)
        val saved = if (!usable || sameDestination) null else library.firstOrNull {
            StreamingShortcutLinks.canonicalize(it.link) == destination
        }
        val conflict = existing != null && !sameDestination && (saved != null || inMenu)
        currentLink = candidate.takeIf { usable && !conflict }
        if (conflict) {
            // Changing this destination would also rewrite the assigned actions.
            linkLayout.error = if (saved != null) context.getString(R.string.shortcut_already_saved, saved.name)
                    else context.getString(R.string.add_menu_in_menu)
        }
        // Another link brings its own cover. A picture the user chose stays with the shortcut.
        val coverFor = if (sameDestination) existing?.link else currentLink
        if (coverLink != null && coverFor != null && coverFor != coverLink && !hasOwnPicture()) {
            showServiceCover(coverFor)
        }
        // The planner always reuses the saved name. Do not invite edits that would be ignored.
        savedShortcut = saved.takeIf { existing == null }
        nameLayout.visibility = if (savedShortcut == null) View.VISIBLE else View.GONE
        if (!picking && existing == null) {
            placeInMenu.visibility = if (inMenu) View.GONE else View.VISIBLE
            inMenuIcon?.visibility = if (inMenu) View.VISIBLE else View.GONE
        }
        updateLookupOffer()

        if (currentLink == null) {
            detectedView.visibility = View.GONE
            shuffleHint.visibility = View.GONE
            lookupRow.visibility = View.GONE
            updateAddEnabled()
            return
        }

        if (!nameTouchedByUser && candidate != autoNameLink && !nameInput.text.isNullOrBlank()) {
            setAutoName("", null)
        }

        val description = PlaylistShortcutStorage.describe(context, PlaylistShortcut("", candidate))
        val app = StreamingShortcutLinks.detect(candidate).packageName
        detectedView.text = when {
            saved != null -> context.getString(R.string.shortcut_already_saved, saved.name)
            app == null || context.packageManager.getLaunchIntentForPackage(app) != null -> description
            else -> description + "\n" + context.getString(R.string.playlist_shortcut_service_not_installed,
                    PlaylistShortcutStorage.sourceName(context, candidate))
        }
        detectedView.visibility = View.VISIBLE
        // Only where the watch will actually offer the choice: a collection, with the watch set
        // to ask, and not while picking for a button - a button assigned to one link starts it at
        // once, so there is no screen for the choice to be made on. Telling someone saving a single
        // track that they will pick a shuffle later would promise a button that never appears.
        val offersShuffle = !picking && saved == null &&
                StreamingShortcutLinks.detectContentType(candidate).offersShuffle &&
                Preferences.getBoolean(
                        PreferenceManager.getDefaultSharedPreferences(context),
                        MiscPreferences.WEAR_SHORTCUT_DETAILS)
        shuffleHint.visibility = if (offersShuffle) View.VISIBLE else View.GONE

        if (saved != null) {
            lookupRow.visibility = View.GONE
        } else {
            refreshLookup(candidate)
        }
        updateAddEnabled()
    }

    // region Name lookup

    private fun refreshLookup(link: String) {
        if (nameTouchedByUser && !nameInput.text.isNullOrBlank()) {
            lookupRow.visibility = View.GONE
            return
        }
        when {
            !ShortcutArtworkFetcher.supportsLookup(link) -> {
                showLookup(bars = false, button = false, status = R.string.add_menu_lookup_unsupported)
            }
            ShortcutArtworkFetcher.isEnabled(context) -> startLookup(link, debounce = true)
            else -> showLookup(bars = false, button = true, status = null)
        }
    }

    /** Offers the lookup for good, while the link in the field is one it could answer for. */
    private fun updateLookupOffer() {
        OnlineLookupOffer.bindCard(
                lookupOffer,
                OnlineLookup.SHORTCUT_DETAILS,
                useful = savedShortcut == null && currentLink?.let(ShortcutArtworkFetcher::supportsLookup) == true) { turnedOn ->
            if (turnedOn) currentLink?.let(::refreshLookup)
        }
    }

    private fun startLookup(link: String, debounce: Boolean) {
        lookupJob?.cancel()
        lookupJob = scope.launch {
            // A link typed by hand changes on every keystroke; only the one that stays put is asked about.
            if (debounce) delay(LOOKUP_DEBOUNCE_MS)
            showLookup(bars = true, button = false, status = R.string.add_menu_looking_up)
            val title = withContext(Dispatchers.IO) { ShortcutArtworkFetcher.lookupInfo(link)?.title }
            // The link may have changed, or been cleared, while the request was out.
            if (currentLink != link) return@launch
            if (title == null) {
                showLookup(bars = false, button = true, status = R.string.add_menu_lookup_failed)
                return@launch
            }
            if (!nameTouchedByUser || nameInput.text.isNullOrBlank()) setAutoName(title, link)
            lookupRow.visibility = View.GONE
        }
    }

    private fun showLookup(bars: Boolean, button: Boolean, status: Int?) {
        lookupRow.visibility = View.VISIBLE
        lookupBars.visibility = if (bars) View.VISIBLE else View.GONE
        lookupButton.visibility = if (button) View.VISIBLE else View.GONE
        lookupStatus.visibility = if (status != null) View.VISIBLE else View.GONE
        if (status != null) lookupStatus.setText(status)
    }

    private fun setAutoName(name: String, forLink: String?) {
        settingNameFromCode = true
        nameInput.setText(name)
        nameInput.setSelection(name.length)
        settingNameFromCode = false
        autoNameLink = forLink
        updateAddEnabled()
    }

    // endregion

    // region Adding

    private fun updateAddEnabled() {
        if (!::addButton.isInitialized) return
        addButton.isEnabled = currentLink != null && (savedShortcut != null || !nameInput.text.isNullOrBlank())
        addButton.setText(when {
            picking -> R.string.add_link_use
            savedShortcut == null -> R.string.playlist_shortcut_save
            placeInMenu.visibility == View.VISIBLE && placeInMenu.isChecked -> R.string.add_menu_add
            else -> android.R.string.ok
        })
    }

    private fun addTypedLink() {
        val candidate = currentLink ?: return
        val name = savedShortcut?.name ?: nameInput.text?.toString().orEmpty().trim()
        if (name.isEmpty()) {
            nameLayout.error = context.getString(R.string.playlist_shortcut_name_required)
            return
        }

        if (existing != null) {
            onConfirmed(PlaylistShortcut(name, candidate), placeInMenu.isChecked, newCover)
            dialog.dismiss()
            return
        }

        val link = StreamingShortcutLinks.stripShuffle(candidate)
        if (!picking) {
            onConfirmed(PlaylistShortcut(name, link), placeInMenu.visibility == View.VISIBLE && placeInMenu.isChecked, null)
            dialog.dismiss()
            return
        }

        val plan = ShortcutMenuPlanner.plan(PlaylistShortcutStorage.load(context), emptyList(), name, link)
        if (plan.addedToLibrary) PlaylistShortcutStorage.save(context, plan.library)
        useShortcut(plan)
    }

    /**
     * Hands the shortcut back as the chosen action. A cover is fetched first when
     * online artwork is on, because the caller writes the action into a config that is sent to the
     * watch at once, with the icon rasterized then - a cover that arrives afterwards would never
     * reach it. The wait is short and bounded: past it the shortcut is used without, and the
     * download still finishes and is stored for the next time the config is sent.
     */
    private fun useShortcut(plan: ShortcutMenuAddition) {
        releaseFocus()
        if (!plan.addedToLibrary || !ShortcutArtworkFetcher.isEnabled(context)) {
            onConfirmed(plan.shortcut, false, null)
            dialog.dismiss()
            return
        }
        addButton.isEnabled = false
        val appContext = context.applicationContext
        scope.launch {
            withTimeoutOrNull(COVER_WAIT_MS) {
                withContext(Dispatchers.IO) {
                    ShortcutArtworkFetcher.ensureCachedAll(appContext, listOf(plan.shortcut))
                }
            }
            onConfirmed(plan.shortcut, false, null)
            dialog.dismiss()
        }
    }

    /** Puts the keyboard away and takes focus off the field, so what was just confirmed is not
     *  left half covered and the next tap on the field raises it deliberately. */
    private fun releaseFocus() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(rootView.windowToken, 0)
        rootView.requestFocus()
    }

    private companion object {
        const val LOOKUP_DEBOUNCE_MS = 400L
        const val COVER_WAIT_MS = 4_000L
        const val SHEET_CORNER_DP = 28f
        const val HANDLE_ALPHA = 0xA6
    }
}
