package com.svartifoss.snfell.view.watchface.theme

import android.content.SharedPreferences
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.ColorUtils
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.svartifoss.snfell.view.Notice
import kotlinx.coroutines.launch
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.FavoriteThemes
import com.svartifoss.snfell.common.FavoriteThemesOrder
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.ThemeKey
import com.svartifoss.snfell.common.ThemeSections
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.home.WatchLookThumbnailer
import kotlin.math.roundToInt

/** Moved to `common` so the on-watch picker shares one list - see
 *  [com.svartifoss.snfell.common.ArchivedFaces]. Kept as an alias so the phone's call sites and
 *  their history stay put. */
typealias ArchivedFaces = com.svartifoss.snfell.common.ArchivedFaces

/** Full-screen catalog for built-in presets and phone-local user themes. Tapping a row is an
 * explicit apply action; the repository performs one atomic preference materialization and the
 * application-level sync coordinator delivers it independently of this Activity's lifecycle. */
class WatchThemesActivity : SvtfsActivity() {

    private lateinit var repository: WatchThemeRepository
    private lateinit var defaultPrefs: SharedPreferences
    private lateinit var adapter: ThemeAdapter
    private lateinit var preview: WatchPreviewView
    private lateinit var activeName: TextView
    private lateinit var activeLayout: TextView
    private lateinit var themeList: RecyclerView
    private lateinit var favorites: ThemeFavorites
    /** When each theme was last worn, as it stood when this screen came to the front: a favorite
     *  that jumped to the top the moment it was tapped would move the list under the finger. */
    private var lastUsed: Map<String, Long> = emptyMap()
    private var accentColor: Int = Color.WHITE
    private val accountRepository = CommunityThemeAccountRepository()

    /**
     * This device's reserved community author name, once loaded - `null` until the fetch resolves
     * or when nobody is Google-signed-in / hasn't claimed one. A local theme was never signed, so
     * showing this here rather than any Firestore-stored provenance is what lets every local theme
     * carry a name at all, published or not.
     */
    private var communityAuthorName: String? = null

    /**
     * Draws each row's theme as the watch it is, in place of the generic palette glyph every row
     * used to share - the same pictures the Watch tab's theme strip shows.
     */
    private var pictures: WatchLookThumbnailer? = null
    private val onlineThemesLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            // The gallery performs the actual install/apply, but this parent remains the route
            // back to the Watch tab. Forward the result so its active-theme card and live preview
            // are refreshed when the user returns there.
            setResult(RESULT_OK)
            refreshScreen()
        }
    }
    private val communitySubmissionLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            // A successful queueing leaves the saved profile intact, but refresh the list in case
            // the user captured edits immediately before opening the submission screen.
            refreshScreen()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_watch_themes)

        repository = WatchThemeRepository(this)
        defaultPrefs = PreferenceManager.getDefaultSharedPreferences(this)
        favorites = ThemeFavorites(defaultPrefs)
        lastUsed = ThemeRecency.timestamps(this)
        accentColor = SvtfsAccent.contrastSafe(this, SvtfsAccent.resolve(this))

        preview = findViewById(R.id.theme_preview)
        activeName = findViewById(R.id.active_theme_name)
        activeLayout = findViewById(R.id.active_theme_layout)
        findViewById<View>(R.id.button_back).setOnClickListener { finish() }

        findViewById<MaterialButton>(R.id.button_create_theme).apply {
            backgroundTintList = ColorStateList.valueOf(SvtfsAccent.resolve(this@WatchThemesActivity))
            setTextColor(onAccentColor(SvtfsAccent.resolve(this@WatchThemesActivity)))
            iconTint = ColorStateList.valueOf(onAccentColor(SvtfsAccent.resolve(this@WatchThemesActivity)))
            setOnClickListener { showCreateDialog() }
        }
        findViewById<ImageView>(R.id.community_themes_icon).imageTintList =
                ColorStateList.valueOf(SvtfsAccent.resolve(this))
        findViewById<MaterialCardView>(R.id.button_browse_community_themes).apply {
            setOnClickListener {
                onlineThemesLauncher.launch(
                        Intent(this@WatchThemesActivity, OnlineThemesActivity::class.java))
            }
        }

        adapter = ThemeAdapter(
                onApplyBuiltIn = ::applyBuiltIn,
                onApplyCustom = ::applyCustom,
                onMoreBuiltIn = ::showBuiltInMenu,
                onMoreCustom = ::showCustomMenu,
                onFavorite = ::toggleFavorite,
                onOrder = ::showFavoritesOrderDialog)
        pictures = WatchLookThumbnailer(this).also { renderer ->
            renderer.listener = WatchLookThumbnailer.Listener { key, _ -> adapter.redraw(key) }
        }
        themeList = findViewById(R.id.theme_list)
        SystemBars.runBehind(this, themeList)
        themeList.apply {
            layoutManager = LinearLayoutManager(this@WatchThemesActivity)
            adapter = this@WatchThemesActivity.adapter
        }
        pictures?.trackScroll(themeList)
        (themeList.itemAnimator as? androidx.recyclerview.widget.SimpleItemAnimator)
                ?.supportsChangeAnimations = false
        ItemTouchHelper(FavoriteDrag()).attachToRecyclerView(themeList)
        // onResume reads the library on the first visit as well as after editing.
        // Fetched once per screen visit, not per row: this is a Firestore read, and every custom
        // row shares the same name. Rows show "Custom theme" until it resolves (or forever, if
        // nobody is signed in or hasn't claimed a name), then refreshScreen() re-binds them.
        lifecycleScope.launch { loadCommunityAuthorName() }
    }

    private suspend fun loadCommunityAuthorName() {
        val result = accountRepository.publicAuthorIdentity()
        val name = (result as? CommunityThemeAuthorIdentityLoadResult.Claimed)?.identity?.authorName
        if (name == communityAuthorName) return
        communityAuthorName = name
        refreshScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized) {
            pictures?.pause(false)
            repository.captureActive(defaultPrefs)
            lastUsed = ThemeRecency.timestamps(this)
            // Anything can have been edited while another screen was in front; the old pictures
            // stay up until each new one is drawn.
            pictures?.invalidateAll()
            refreshScreen()
        }
    }

    override fun onStop() {
        pictures?.pause(true)
        pictures?.trim()
        super.onStop()
    }

    override fun onDestroy() {
        pictures?.stopTracking(themeList)
        pictures?.release()
        pictures = null
        super.onDestroy()
    }

    /** [keepPlace] keeps the rows on screen where they are and moves only the ones that changed. */
    private fun refreshScreen(keepPlace: Boolean = false) {
        val appearance = ThemeAppearance.resolve(defaultPrefs)
        val profiles = repository.load()
        val activeProfile = (appearance as? AppearanceContext.Custom)?.let { custom ->
            profiles.firstOrNull { it.id == custom.themeId }
        }
        val displayName = when (appearance) {
            is AppearanceContext.Custom ->
                activeProfile?.name ?: getString(R.string.watch_theme_unknown_name)
            is AppearanceContext.BuiltIn ->
                WatchThemeRepository.displayNameForFace(this, appearance.baseFace)
        }
        val layoutName = WatchThemeRepository.displayNameForFace(this, appearance.baseFace)
        activeName.text = displayName
        activeLayout.text = getString(R.string.watch_theme_active_layout, layoutName)
        preview.contentDescription = getString(
                R.string.watch_theme_preview_description) + ". " + displayName
        preview.refresh()

        val favoriteKeys = favorites.ordered(lastUsed)
        val sections = ThemeSections.of<ThemeRow.Theme>(
                favorites = favoriteKeys,
                custom = profiles.map { ThemeRow.Custom(it) },
                builtIn = listedBuiltInFaces(
                        allowedFaces = ThemeAppearance.ALLOWED_BASE_FACES,
                        archivedFaces = ArchivedFaces.KEYS,
                        showArchived = defaultPrefs.getBoolean(
                                QuickThemeSwitch.SHOW_ARCHIVED_PREF, false),
                        activeFace = appearance.baseFace,
                        favorites = favoriteKeys)
                        .map { ThemeRow.BuiltIn(it) },
                keyOf = ThemeRow.Theme::key)
        val rows = buildList<ThemeRow> {
            // Favorites lead, then the user's own themes, ahead of the built-in faces, matching the
            // on-watch picker. Someone who has saved themes is almost always switching between
            // *those*, and behind the whole built-in list they were a scroll away every time.
            // A header is omitted when its section is empty: an empty titled section promises
            // content that never arrives. The Create button above already offers the way in to a
            // theme of one's own, and the star on every row the way in to the favorites.
            if (sections.favorites.isNotEmpty()) {
                add(ThemeRow.FavoritesHeader(favorites.order, sections.favorites.size))
                sections.favorites.forEach { add(it.asFavorite()) }
            }
            if (sections.custom.isNotEmpty()) {
                add(ThemeRow.Header(getString(R.string.watch_theme_custom_section)))
                addAll(sections.custom)
            }
            if (sections.builtIn.isNotEmpty()) {
                add(ThemeRow.Header(getString(R.string.watch_theme_built_in_section)))
                addAll(sections.builtIn)
            }
        }
        // A list resting at its top stays there, or a first favorite would appear above the screen
        // with nothing to say that it did.
        val atTop = !themeList.canScrollVertically(-1)
        adapter.submit(rows, appearance, keepPlace)
        if (keepPlace && atTop) themeList.scrollToPosition(0)
    }

    private fun toggleFavorite(row: ThemeRow.Theme) {
        val name = when (row) {
            is ThemeRow.BuiltIn -> WatchThemeRepository.displayNameForFace(this, row.face)
            is ThemeRow.Custom -> row.profile.name
        }
        favorites.toggle(
                this, row.key, favorite = !row.favorite, name = name,
                picture = pictures?.picture(row.key)) {
            if (!isDestroyed) refreshScreen(keepPlace = true)
        }
        refreshScreen(keepPlace = true)
    }

    /** The same stock single-choice dialog as the community gallery's sort. */
    private fun showFavoritesOrderDialog() {
        val orders = FavoriteThemesOrder.values()
        val dialog = AlertDialog.Builder(this)
                .setTitle(R.string.watch_theme_favorites_order)
                .setSingleChoiceItems(
                        orders.map { getString(orderLabel(it)) }.toTypedArray(),
                        orders.indexOf(favorites.order)) { shown, position ->
                    favorites.order = orders[position]
                    lastUsed = ThemeRecency.timestamps(this)
                    refreshScreen(keepPlace = true)
                    shown.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create()
        dialog.setOnShowListener {
            dialog.applySvtfsDialogStyling(accent = SvtfsAccent.resolve(this))
        }
        dialog.show()
    }

    private fun orderLabel(order: FavoriteThemesOrder): Int = when (order) {
        FavoriteThemesOrder.MANUAL -> R.string.watch_theme_favorites_order_manual
        FavoriteThemesOrder.LAST_USED -> R.string.watch_theme_favorites_order_last_used
    }

    /** Moves the favorite [key] by one place: the way to reorder without dragging. */
    private fun moveFavorite(key: String, steps: Int): Boolean {
        val shown = adapter.favoriteKeys()
        val moved = FavoriteThemes.moved(shown, key, steps)
        if (moved == shown) return false
        favorites.reorder(moved)
        refreshScreen(keepPlace = true)
        themeList.announceForAccessibility(getString(
                R.string.actions_moved_to_position,
                adapter.nameOf(key), moved.indexOf(key) + 1, moved.size))
        return true
    }

    /** Adds Move up and Move down to a favorite's menu while the order is the user's own. */
    private fun PopupMenu.addMoves(key: String) {
        if (favorites.order != FavoriteThemesOrder.MANUAL) return
        val shown = adapter.favoriteKeys()
        val position = shown.indexOf(key)
        if (position > 0) menu.add(0, MENU_MOVE_UP, 10, R.string.actions_move_up)
        if (position in 0 until shown.lastIndex) {
            menu.add(0, MENU_MOVE_DOWN, 11, R.string.actions_move_down)
        }
    }

    /**
     * Touch and hold on a favorite, then drag it to its place among the favorites. Nothing else on
     * the screen moves, and neither does a favorite while the order is the last used one.
     */
    private inner class FavoriteDrag : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {

        private var moved = false

        override fun getDragDirs(list: RecyclerView, holder: RecyclerView.ViewHolder): Int =
                if (adapter.canDrag(holder.bindingAdapterPosition)) super.getDragDirs(list, holder) else 0

        override fun canDropOver(
                list: RecyclerView,
                current: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
        ): Boolean = adapter.canDrag(target.bindingAdapterPosition)

        override fun onMove(
                list: RecyclerView,
                holder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
        ): Boolean {
            moved = adapter.move(holder.bindingAdapterPosition, target.bindingAdapterPosition) || moved
            return true
        }

        override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) = Unit

        override fun onSelectedChanged(holder: RecyclerView.ViewHolder?, state: Int) {
            super.onSelectedChanged(holder, state)
            // A picture that arrives redraws its row, which would drop the one being dragged.
            pictures?.hold(state == ItemTouchHelper.ACTION_STATE_DRAG)
            if (state == ItemTouchHelper.ACTION_STATE_DRAG) {
                holder?.itemView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }

        override fun clearView(list: RecyclerView, holder: RecyclerView.ViewHolder) {
            super.clearView(list, holder)
            if (!moved) return
            moved = false
            favorites.reorder(adapter.favoriteKeys())
        }
    }

    private fun applyBuiltIn(face: String) {
        val active = ThemeAppearance.resolve(defaultPrefs)
        if (active is AppearanceContext.BuiltIn && active.baseFace == face) return
        if (!repository.applyBuiltIn(defaultPrefs, face)) {
            Notice.error(this, R.string.watch_theme_apply_error)
            return
        }
        val name = WatchThemeRepository.displayNameForFace(this, face)
        afterActiveMutation(name)
    }

    private fun applyCustom(profile: WatchThemeProfile) {
        val active = ThemeAppearance.resolve(defaultPrefs) as? AppearanceContext.Custom
        if (active?.themeId == profile.id) return
        if (!repository.applyProfile(defaultPrefs, profile)) {
            Notice.error(this, R.string.watch_theme_apply_error)
            return
        }
        afterActiveMutation(profile.name)
    }

    private fun afterActiveMutation(name: String) {
        setResult(RESULT_OK)
        refreshScreen()
        findViewById<View>(R.id.theme_list).announceForAccessibility(
                getString(R.string.watch_theme_apply_success, name))
        Notice.done(this, getString(R.string.watch_theme_apply_success, name))
    }

    private fun showCreateDialog() {
        if (repository.profiles.size >= WatchThemeRepository.MAX_PROFILES) {
            Notice.error(this, R.string.watch_theme_limit_reached)
            return
        }
        val baseFace = ThemeAppearance.resolve(defaultPrefs).baseFace
        showThemeDialog(
                title = getString(R.string.watch_theme_create_title),
                initialName = getString(
                        R.string.watch_theme_default_name,
                        WatchThemeRepository.displayNameForFace(this, baseFace)),
                initialBaseFace = baseFace,
                showBaseFace = true,
                excludedProfileId = null
        ) { name, chosenFace ->
            try {
                val created = repository.create(name, chosenFace, defaultPrefs)
                if (repository.applyProfile(defaultPrefs, created)) {
                    afterActiveMutation(created.name)
                    // Creation continues directly in the existing six-section Watch editor,
                    // which now writes to this profile's isolated custom_active namespace.
                    finish()
                } else {
                    Notice.error(this, R.string.watch_theme_apply_error)
                }
            } catch (_: WatchThemeLimitReachedException) {
                Notice.error(this, R.string.watch_theme_limit_reached)
            }
        }
    }

    private fun showCustomMenu(anchor: View, profile: WatchThemeProfile) {
        PopupMenu(this, anchor).apply {
            menu.add(0, MENU_CUSTOMIZE, 0, R.string.watch_theme_customize)
            // A gallery install retains its public source so it cannot be re-submitted unchanged.
            // Duplicating it explicitly creates a user-owned fork, which can later be edited and
            // submitted like any other local theme.
            if (profile.publishedTheme == null) {
                menu.add(0, MENU_SUBMIT, 1, R.string.watch_theme_submit_community)
            }
            menu.add(0, MENU_RENAME, 2, R.string.watch_theme_rename)
            menu.add(0, MENU_DUPLICATE, 3, R.string.watch_theme_duplicate)
            menu.add(0, MENU_DELETE, 4, R.string.watch_theme_delete)
            val key = ThemeKey.custom(profile.id)
            addMoves(key)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    MENU_CUSTOMIZE -> customize(profile)
                    MENU_SUBMIT -> submitToCommunity(profile)
                    MENU_RENAME -> showRenameDialog(profile)
                    MENU_DUPLICATE -> duplicate(profile)
                    MENU_DELETE -> confirmDelete(profile)
                    MENU_MOVE_UP -> moveFavorite(key, -1)
                    MENU_MOVE_DOWN -> moveFavorite(key, 1)
                }
                true
            }
            show()
        }
    }

    private fun showBuiltInMenu(anchor: View, face: String) {
        PopupMenu(this, anchor).apply {
            menu.add(0, MENU_DUPLICATE, 0, R.string.watch_theme_duplicate)
            addMoves(face)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    MENU_DUPLICATE -> duplicateBuiltIn(face)
                    MENU_MOVE_UP -> moveFavorite(face, -1)
                    MENU_MOVE_DOWN -> moveFavorite(face, 1)
                }
                true
            }
            show()
        }
    }

    private fun submitToCommunity(profile: WatchThemeProfile) {
        // Capture any changes made through the normal Watch editor before handing only the local
        // identifier to the submission screen. The profile itself stays private in this Activity;
        // the submission boundary reloads and validates it from the local library.
        repository.captureActive(defaultPrefs)
        // captureActive only refreshes whichever theme is currently active, which is not
        // necessarily this one. A theme saved before a later update added new appearance keys
        // needs the same backfill before it can pass the submission screen's complete-snapshot
        // check.
        repository.ensureCurrentSchema(profile.id, defaultPrefs)
        communitySubmissionLauncher.launch(Intent(
                this, SubmitCommunityThemeActivity::class.java).putExtra(
                SubmitCommunityThemeActivity.EXTRA_PROFILE_ID, profile.id))
    }

    private fun customize(profile: WatchThemeProfile) {
        val activeId = (ThemeAppearance.resolve(defaultPrefs) as? AppearanceContext.Custom)?.themeId
        if (activeId == profile.id) {
            setResult(RESULT_OK)
            finish()
            return
        }
        if (!repository.applyProfile(defaultPrefs, profile)) {
            Notice.error(this, R.string.watch_theme_apply_error)
            return
        }
        afterActiveMutation(profile.name)
        finish()
    }

    private fun showRenameDialog(profile: WatchThemeProfile) {
        showThemeDialog(
                title = getString(R.string.watch_theme_rename_title),
                initialName = profile.name,
                initialBaseFace = profile.baseFace,
                showBaseFace = false,
                excludedProfileId = profile.id
        ) { name, _ ->
            val active = (ThemeAppearance.resolve(defaultPrefs) as? AppearanceContext.Custom)
                    ?.themeId == profile.id
            val renamed = repository.rename(profile, name)
            if (active) {
                if (repository.applyProfile(defaultPrefs, renamed)) {
                    afterActiveMutation(renamed.name)
                } else {
                    Notice.error(this, R.string.watch_theme_apply_error)
                }
            } else {
                refreshScreen()
            }
        }
    }

    private fun duplicate(profile: WatchThemeProfile) {
        try {
            val copy = repository.duplicate(profile)
            refreshScreen()
            Notice.done(this, getString(R.string.watch_theme_duplicated, copy.name))
        } catch (_: WatchThemeLimitReachedException) {
            Notice.error(this, R.string.watch_theme_limit_reached)
        }
    }

    private fun duplicateBuiltIn(face: String) {
        try {
            val copy = repository.duplicateBuiltIn(face, defaultPrefs)
            refreshScreen()
            Notice.done(this, getString(R.string.watch_theme_duplicated, copy.name))
        } catch (_: WatchThemeLimitReachedException) {
            Notice.error(this, R.string.watch_theme_limit_reached)
        }
    }

    private fun confirmDelete(profile: WatchThemeProfile) {
        val dialog = AlertDialog.Builder(this)
                .setTitle(getString(R.string.watch_theme_delete_title, profile.name))
                .setMessage(R.string.watch_theme_delete_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.watch_theme_delete) { _, _ -> delete(profile) }
                .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(accentColor)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(accentColor)
        }
        dialog.show()
    }

    private fun delete(profile: WatchThemeProfile) {
        val active = (ThemeAppearance.resolve(defaultPrefs) as? AppearanceContext.Custom)
                ?.themeId == profile.id
        if (active && !repository.applyBuiltIn(defaultPrefs, profile.baseFace)) {
            Notice.error(this, R.string.watch_theme_apply_error)
            return
        }
        if (!repository.delete(profile)) {
            // The built-in layout was only a step towards deleting the active theme. If the
            // delete itself failed, put the user's theme back rather than report it gone.
            if (active) repository.applyProfile(defaultPrefs, profile)
            refreshScreen()
            Notice.error(this, R.string.watch_theme_apply_error)
            return
        }
        refreshScreen()
        Notice.done(this, R.string.watch_theme_deleted)
        if (active) {
            setResult(RESULT_OK)
        }
    }

    private fun showThemeDialog(
            title: String,
            initialName: String,
            initialBaseFace: String,
            showBaseFace: Boolean,
            excludedProfileId: String?,
            onAccepted: (String, String) -> Unit
    ) {
        val content = layoutInflater.inflate(R.layout.dialog_watch_theme, null)
        val nameLayout = content.findViewById<TextInputLayout>(R.id.theme_name_layout)
        val nameInput = content.findViewById<TextInputEditText>(R.id.theme_name_input)
        // Cursor/handles/highlight otherwise stay the theme's default sage green, not the accent.
        SvtfsAccent.applyToEditText(nameInput, accentColor)
        val baseContainer = content.findViewById<LinearLayout>(R.id.base_face_container)
        val spinner = content.findViewById<androidx.appcompat.widget.AppCompatSpinner>(
                R.id.base_face_spinner)
        // Keep the normal catalog focused, matching WatchFacePrefsFragment. An archived layout
        // remains selectable when it is already active so creating a theme never silently swaps
        // the user's base; developer archived options reveal the complete renderer catalog.
        val showArchived = defaultPrefs.getBoolean("dev_show_archived", false)
        val faces = ThemeAppearance.ALLOWED_BASE_FACES.filter { face ->
            showArchived || face !in ArchivedFaces.KEYS || face == initialBaseFace
        }
        val labels = faces.map { WatchThemeRepository.displayNameForFace(this, it) }
        spinner.adapter = ArrayAdapter(this, R.layout.item_spinner_svtfs, labels).apply {
            // The closed control uses the vertically-centered Svartifoss item; the expanded list keeps
            // the platform dropdown row (checkmark + row height). Passing the dropdown item as the
            // closed view is what left the selected label misaligned against the control.
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinner.setSelection(faces.indexOf(initialBaseFace).coerceAtLeast(0))
        baseContainer.visibility = if (showBaseFace) View.VISIBLE else View.GONE
        nameInput.setText(initialName)
        nameInput.setSelection(initialName.length)

        val dialog = AlertDialog.Builder(this)
                .setTitle(title)
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, null)
                .create()
        dialog.setOnShowListener {
            // Buttons and the name field's box/label otherwise stay the theme's default sage
            // green like the EditText cursor did before SvtfsAccent.applyToEditText above.
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(accentColor)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(accentColor)
            nameLayout.boxStrokeColor = accentColor
            nameLayout.defaultHintTextColor = ColorStateList.valueOf(accentColor)
            // The character counter ("12/48") otherwise stays Material's default sage green too.
            nameLayout.setCounterTextColor(ColorStateList.valueOf(accentColor))

            fun validate(): Boolean {
                val candidate = nameInput.text?.toString()?.trim().orEmpty()
                val error = when {
                    candidate.isBlank() -> getString(R.string.watch_theme_name_required)
                    !isNameAvailable(candidate, excludedProfileId) ->
                        getString(R.string.watch_theme_name_duplicate)
                    else -> null
                }
                nameLayout.error = error
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = error == null
                return error == null
            }
            nameInput.doAfterTextChanged { validate() }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (!validate()) return@setOnClickListener
                val selectedFace = faces.getOrElse(spinner.selectedItemPosition) {
                    ThemeAppearance.DEFAULT_FACE
                }
                onAccepted(nameInput.text?.toString()?.trim().orEmpty(), selectedFace)
                dialog.dismiss()
            }
            validate()
            nameInput.requestFocus()
        }
        dialog.show()
    }

    private fun isNameAvailable(candidate: String, excludedProfileId: String?): Boolean =
            repository.profiles.none { profile ->
                profile.id != excludedProfileId && profile.name.equals(candidate, ignoreCase = true)
            }

    private fun onAccentColor(accent: Int): Int =
            if (ColorUtils.calculateContrast(Color.WHITE, accent) >= 4.5) Color.WHITE else Color.BLACK

    private sealed class ThemeRow {
        data class Header(val title: String) : ThemeRow()

        /** The Favorites heading, with what puts them in order. */
        data class FavoritesHeader(val order: FavoriteThemesOrder, val count: Int) : ThemeRow()

        /** A theme that can be applied, whichever section it is in. */
        sealed class Theme : ThemeRow() {
            /** The theme's name everywhere, which its picture is drawn under too. */
            abstract val key: String
            abstract val favorite: Boolean
            abstract fun asFavorite(): Theme
        }

        data class BuiltIn(val face: String, override val favorite: Boolean = false) : Theme() {
            override val key: String get() = face
            override fun asFavorite() = copy(favorite = true)
        }

        data class Custom(
                val profile: WatchThemeProfile,
                override val favorite: Boolean = false
        ) : Theme() {
            override val key: String get() = ThemeKey.custom(profile.id)
            override fun asFavorite() = copy(favorite = true)
        }
    }

    private inner class ThemeAdapter(
            private val onApplyBuiltIn: (String) -> Unit,
            private val onApplyCustom: (WatchThemeProfile) -> Unit,
            private val onMoreBuiltIn: (View, String) -> Unit,
            private val onMoreCustom: (View, WatchThemeProfile) -> Unit,
            private val onFavorite: (ThemeRow.Theme) -> Unit,
            private val onOrder: () -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private var rows: List<ThemeRow> = emptyList()
        private var active: AppearanceContext = AppearanceContext.BuiltIn(ThemeAppearance.DEFAULT_FACE)

        fun submit(newRows: List<ThemeRow>, newActive: AppearanceContext, keepPlace: Boolean) {
            val oldRows = rows
            rows = newRows
            active = newActive
            if (!keepPlace) {
                notifyDataSetChanged()
                return
            }
            DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                override fun getOldListSize() = oldRows.size
                override fun getNewListSize() = newRows.size

                override fun areItemsTheSame(old: Int, new: Int): Boolean =
                        rowId(oldRows[old]) == rowId(newRows[new])

                // Only a row's star and the favorites' heading change without a full rebind.
                override fun areContentsTheSame(old: Int, new: Int): Boolean {
                    val before = oldRows[old]
                    val after = newRows[new]
                    return if (before is ThemeRow.Theme && after is ThemeRow.Theme) {
                        before.favorite == after.favorite
                    } else {
                        before == after
                    }
                }
            }).dispatchUpdatesTo(this)
        }

        private fun rowId(row: ThemeRow): String = when (row) {
            is ThemeRow.Header -> "heading " + row.title
            is ThemeRow.FavoritesHeader -> "favorites"
            is ThemeRow.Theme -> row.key
        }

        private val pictureUpdate = Any()

        /** A finished thumbnail changes only the image, not the row's listeners and labels. */
        fun redraw(key: String) {
            val index = rows.indexOfFirst { (it as? ThemeRow.Theme)?.key == key }
            if (index >= 0) notifyItemChanged(index, pictureUpdate)
        }

        /** The favorites on screen, in the order on screen. */
        fun favoriteKeys(): List<String> =
                rows.mapNotNull { row -> (row as? ThemeRow.Theme)?.takeIf { it.favorite }?.key }

        fun nameOf(key: String): String = when (
                val row = rows.firstOrNull { (it as? ThemeRow.Theme)?.key == key }) {
            is ThemeRow.Custom -> row.profile.name
            else -> WatchThemeRepository.displayNameForFace(this@WatchThemesActivity, key)
        }

        /** Whether the row at [position] can be dragged, or have another dropped in its place. */
        fun canDrag(position: Int): Boolean =
                (rows.getOrNull(position) as? ThemeRow.Theme)?.favorite == true &&
                        favorites.order == FavoriteThemesOrder.MANUAL

        fun move(from: Int, to: Int): Boolean {
            if (from == to || !canDrag(from) || !canDrag(to)) return false
            rows = rows.toMutableList().apply { add(to, removeAt(from)) }
            notifyItemMoved(from, to)
            return true
        }

        override fun getItemViewType(position: Int): Int = when (rows[position]) {
            is ThemeRow.Header -> VIEW_HEADER
            is ThemeRow.FavoritesHeader -> VIEW_FAVORITES
            is ThemeRow.Theme -> VIEW_THEME
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return when (viewType) {
                VIEW_HEADER ->
                    HeaderHolder(inflater.inflate(R.layout.item_watch_theme_section, parent, false))
                VIEW_FAVORITES -> FavoritesHolder(
                        inflater.inflate(R.layout.item_watch_theme_favorites_header, parent, false))
                else -> ThemeHolder(inflater.inflate(R.layout.item_watch_theme, parent, false))
            }
        }

        override fun getItemCount(): Int = rows.size

        override fun onBindViewHolder(
                holder: RecyclerView.ViewHolder, position: Int, payloads: MutableList<Any>
        ) {
            if (holder is ThemeHolder && payloads.isNotEmpty() && payloads.all { it === pictureUpdate }) {
                val row = rows[position] as? ThemeRow.Theme
                if (row != null && holder.updatePicture(row.key)) return
            }
            onBindViewHolder(holder, position)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = rows[position]) {
                is ThemeRow.Header -> (holder as HeaderHolder).title.text = row.title
                is ThemeRow.FavoritesHeader -> (holder as FavoritesHolder).bind(row)
                is ThemeRow.BuiltIn -> (holder as ThemeHolder).bindBuiltIn(row)
                is ThemeRow.Custom -> (holder as ThemeHolder).bindCustom(row)
            }
        }

        private inner class FavoritesHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val order: TextView = view.findViewById(R.id.favorites_order)
            private val hint: TextView = view.findViewById(R.id.favorites_hint)

            init {
                order.setTextColor(accentColor)
                order.setOnClickListener { onOrder() }
                // A bare word on screen, but a screen reader still has to call it a button.
                ViewCompat.setAccessibilityDelegate(order, object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                            host: View,
                            info: AccessibilityNodeInfoCompat
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                    }
                })
            }

            fun bind(row: ThemeRow.FavoritesHeader) {
                // One favorite has no order to choose.
                order.visibility = if (row.count > 1) View.VISIBLE else View.GONE
                order.setText(orderLabel(row.order))
                order.contentDescription = getString(
                        R.string.online_theme_sort_selected, getString(orderLabel(row.order)))
                hint.setText(when {
                    row.count == 1 -> R.string.watch_theme_favorites_hint_one
                    row.order == FavoriteThemesOrder.MANUAL -> R.string.watch_theme_favorites_hint_manual
                    else -> R.string.watch_theme_favorites_hint_last_used
                })
            }
        }

        private inner class HeaderHolder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.section_title)
        }

        override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
            (holder as? ThemeHolder)?.releasePicture()
        }

        private inner class ThemeHolder(view: View) : RecyclerView.ViewHolder(view) {
            private var pictureKey: String? = null

            fun releasePicture() {
                pictureKey?.let { pictures?.cancelLook(it, this) }
                pictureKey = null
                icon.setImageDrawable(null)
            }

            fun updatePicture(key: String): Boolean {
                if (key != pictureKey) return false
                val picture = pictures?.picture(key) ?: return false
                icon.setImageBitmap(picture)
                icon.imageTintList = null
                icon.background = null
                icon.setPadding(0, 0, 0, 0)
                return true
            }

            private val card: MaterialCardView = view.findViewById(R.id.theme_card)
            private val icon: ImageView = view.findViewById(R.id.theme_icon)
            private val name: TextView = view.findViewById(R.id.theme_name)
            private val subtitle: TextView = view.findViewById(R.id.theme_subtitle)
            private val star: ImageButton = view.findViewById(R.id.theme_favorite)
            private val more: ImageButton = view.findViewById(R.id.theme_more)

            /**
             * Dragging is a gesture a screen reader cannot make, so a favorite offers the same two
             * moves as its menu. Set on every bind, because RecyclerView takes a row's delegate
             * away when it recycles the row.
             */
            private val moves = object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    val position = bindingAdapterPosition
                    if (!canDrag(position)) return
                    if (canDrag(position - 1)) {
                        info.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                R.id.accessibility_action_move_up, getString(R.string.actions_move_up)))
                    }
                    if (canDrag(position + 1)) {
                        info.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                                R.id.accessibility_action_move_down, getString(R.string.actions_move_down)))
                    }
                }

                override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                    val steps = when (action) {
                        R.id.accessibility_action_move_up -> -1
                        R.id.accessibility_action_move_down -> 1
                        else -> return super.performAccessibilityAction(host, action, args)
                    }
                    val row = rows.getOrNull(bindingAdapterPosition) as? ThemeRow.Theme ?: return false
                    return moveFavorite(row.key, steps)
                }
            }

            fun bindBuiltIn(row: ThemeRow.BuiltIn) {
                val face = row.face
                val display = WatchThemeRepository.displayNameForFace(this@WatchThemesActivity, face)
                val description = getString(R.string.watch_theme_builtin_subtitle, display)
                val applied = active is AppearanceContext.BuiltIn && active.baseFace == face
                bindCommon(display, description, applied, row)
                bindPicture(face, applied) {
                    repository.previewProfile(defaultPrefs, AppearanceContext.BuiltIn(face))
                }
                more.visibility = View.VISIBLE
                more.setOnClickListener { onMoreBuiltIn(it, face) }
                card.setOnClickListener { onApplyBuiltIn(face) }
            }

            fun bindCustom(row: ThemeRow.Custom) {
                val profile = row.profile
                val layout = WatchThemeRepository.displayNameForFace(
                        this@WatchThemesActivity, profile.baseFace)
                // The author name (once loaded) replaces the generic "Custom theme" label - a
                // local profile has no stored provenance of its own, so this is this device's
                // *signed* community identity standing in for it, not per-theme authorship.
                // Never on a theme installed from the gallery: someone else made that one.
                val author = communityAuthorName.takeIf { profile.publishedTheme == null }
                val description = if (author != null) {
                    getString(R.string.watch_theme_custom_subtitle_authored, author, layout)
                } else {
                    getString(R.string.watch_theme_custom_subtitle, layout)
                }
                val applied = (active as? AppearanceContext.Custom)?.themeId == profile.id
                bindCommon(profile.name, description, applied, row)
                val current = active
                bindPicture(row.key, applied) {
                    // The applied theme is drawn from the live values, edits not yet captured
                    // included, so its picture matches the preview at the top of this screen.
                    if (current is AppearanceContext.Custom && current.themeId == profile.id) {
                        repository.previewProfile(defaultPrefs, current)
                    } else {
                        profile
                    }
                }
                more.visibility = View.VISIBLE
                more.setOnClickListener { onMoreCustom(it, profile) }
                card.setOnClickListener { onApplyCustom(profile) }
            }

            /**
             * The theme's picture, or the palette glyph every row used to show until the picture
             * is drawn. The applied theme is told by the row's outline, not by its picture.
             */
            private fun bindPicture(
                    key: String,
                    applied: Boolean,
                    profile: () -> WatchThemeProfile?
            ) {
                if (pictureKey != key) releasePicture()
                pictureKey = key
                val renderer = pictures
                if (!updatePicture(key)) {
                    val inset = (GLYPH_PADDING_DP * resources.displayMetrics.density).roundToInt()
                    icon.setImageResource(R.drawable.ic_player_theme)
                    icon.setBackgroundResource(R.drawable.circle_icon_bg)
                    icon.setPadding(inset, inset, inset, inset)
                    icon.imageTintList = ColorStateList.valueOf(
                            if (applied) accentColor else getColor(R.color.svtfs_on_surface))
                }
                if (renderer != null && !renderer.isFresh(key)) renderer.request(key, this, profile)
            }

            private fun bindCommon(
                    display: String,
                    description: String,
                    applied: Boolean,
                    row: ThemeRow.Theme
            ) {
                ViewCompat.setAccessibilityDelegate(card, moves)
                name.text = display
                star.setImageResource(
                        if (row.favorite) com.svartifoss.snfell.common.R.drawable.ic_star
                        else R.drawable.ic_star_border)
                star.imageTintList = ColorStateList.valueOf(
                        if (row.favorite) accentColor else getColor(R.color.svtfs_text_secondary))
                star.isSelected = row.favorite
                val starLabel = getString(
                        if (row.favorite) R.string.watch_theme_favorite_remove
                        else R.string.watch_theme_favorite_add)
                star.contentDescription =
                        getString(R.string.playlist_subtitle_format, display, starLabel)
                star.setOnClickListener { onFavorite(row) }
                subtitle.text = description
                // The outline alone marks the applied theme, as asked, so the row keeps the same
                // height and the same room for its name as the others. A screen reader hears it in
                // the description.
                card.strokeColor = if (applied) accentColor else getColor(R.color.svtfs_divider)
                card.strokeWidth = (resources.displayMetrics.density *
                        if (applied) APPLIED_OUTLINE_DP else OUTLINE_DP).roundToInt().coerceAtLeast(1)
                card.isSelected = applied
                card.contentDescription = getString(
                        if (applied) R.string.watch_theme_row_description_applied
                        else R.string.watch_theme_row_description,
                        display,
                        description)
            }
        }
    }

    private companion object {
        const val VIEW_HEADER = 0
        const val VIEW_THEME = 1
        const val VIEW_FAVORITES = 2
        /** The palette glyph's inset inside its circle, matching item_watch_theme.xml. */
        const val GLYPH_PADDING_DP = 15
        const val OUTLINE_DP = 1
        const val APPLIED_OUTLINE_DP = 2
        const val MENU_CUSTOMIZE = 1
        const val MENU_RENAME = 2
        const val MENU_DUPLICATE = 3
        const val MENU_DELETE = 4
        const val MENU_SUBMIT = 5
        const val MENU_MOVE_UP = 6
        const val MENU_MOVE_DOWN = 7
    }
}
