package com.svartifoss.snfell.view.watchface

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.config.BundledAppearanceDefaults
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.watchface.look.LookChange
import com.svartifoss.snfell.view.watchface.look.LookChangeSheet
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Offers the layouts their own look to someone whose watch still wears settings of an app older than
 * 3.0, where one value served every layout. It can arrive with an update or with an old backup.
 *
 * It asks once, in the Watch tab, showing the layout now and after it and what changes. It asks only
 * when one of those old values does change the layout being worn: it used to ask after any update,
 * and again after the app's data was cleared, with nothing to put right.
 */
internal object FaceResetMigrationPrompt {

    private const val ANSWERED = "face_reset_prompt_handled"

    /** Not on the first frame, and after the welcome of an update, which opens over this tab. */
    private const val SETTLE_MS = 2_000L

    fun attach(fragment: WatchFaceFragment) {
        val owner = fragment.viewLifecycleOwner
        var open: BottomSheetDialog? = null
        owner.lifecycleScope.launch {
            owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay(SETTLE_MS)
                if (open?.isShowing != true && fragment.activity?.hasWindowFocus() == true) open = ask(fragment)
            }
        }
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                // Taken down with the tab, as by a rotation, it was not answered and comes back.
                open?.setOnDismissListener(null)
                open?.dismiss()
            }
        })
    }

    private suspend fun ask(fragment: WatchFaceFragment): BottomSheetDialog? {
        val context = fragment.requireContext()
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        if (prefs.getBoolean(ANSWERED, false)) return null
        val (change, areas) = withContext(Dispatchers.Default) {
            if (!wearsOldValues(context, prefs)) return@withContext null
            val change = LookChange.of(context, prefs) {
                WatchFacePrefsFragment.restoreAllFaces(context, it)
            }
            change to change.areas(context)
        } ?: return null
        if (change.keys.isEmpty() || fragment.activity?.hasWindowFocus() != true) return null
        val pictures = fragment.lookPictures(LookChangeSheet.PICTURE_DP) ?: return null

        return LookChangeSheet.show(context, change, areas, pictures, LookChangeSheet.Texts(
                title = R.string.face_reset_migration_title,
                message = context.getString(R.string.face_update_message,
                        WatchThemeRepository.displayNameForFace(context, change.now.baseFace)),
                note = R.string.face_update_note,
                confirm = R.string.face_update_button,
                keep = R.string.face_update_keep)) { update ->
            prefs.edit().putBoolean(ANSWERED, true).apply()
            if (update) {
                WatchFacePrefsFragment.resetAllFaces(context, prefs)
                Notice.done(context, R.string.reset_all_faces_done)
            }
        }
    }

    /** Whether the built-in layout being worn would look different with the shared values of a new
     *  install. A saved theme never reads them. */
    private fun wearsOldValues(context: Context, prefs: SharedPreferences): Boolean =
            ThemeAppearance.resolve(prefs) is AppearanceContext.BuiltIn &&
                    LookChange.of(context, prefs) {
                        BundledAppearanceDefaults.restoreShared(context, it)
                    }.keys.isNotEmpty()
}
