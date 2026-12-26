package com.svartifoss.snfell.view.buttonconfig

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.music.ChosenCover
import com.svartifoss.snfell.view.Notice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Both icon entry points use the system picker and its grant for just the selected picture. */
internal class ButtonIconGallery(
        private val owner: Fragment,
        onPicked: (Uri, Bitmap) -> Unit
) {
    private val picker = owner.registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        val context = owner.requireContext().applicationContext
        owner.lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                SampledBitmaps.decode(ChosenCover.read(context, uri), 192)
            }
            if (bitmap != null) onPicked(uri, bitmap)
            else Notice.error(context, R.string.shortcut_cover_unreadable)
        }
    }

    fun open() {
        try {
            picker.launch("image/*")
        } catch (_: ActivityNotFoundException) {
            Notice.error(owner.requireContext(), R.string.shortcut_cover_unreadable)
        }
    }
}
