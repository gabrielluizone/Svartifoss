package com.svartifoss.snfell.watch.view.panel

import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.lifecycle.MediatorLiveData
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.AlbumArtSource
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.watch.communication.PhoneConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The queue and lyrics follow the same sleeve or replacement image as the player. */
internal class PanelArtwork(
        private val scope: CoroutineScope,
        phone: PhoneConnection,
        prefs: SharedPreferences,
        appearance: AppearanceContext,
        /** What a screen with no cover is coloured from - see `PanelAppearanceResolver.staticAccent`. */
        private val themeAccent: Int,
        private val emptyPaletteFallback: Int? = null
) {
    private val source = AlbumAccentSource.fromPreference(FaceScopedPreferences.getString(
            prefs, MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE, appearance))
    private val needSeed = PanelAppearanceResolver.materialSeedNeeded(prefs, appearance)
    private var extraction: Job? = null

    val artwork = MediatorLiveData<Bitmap?>().apply {
        val selection = AlbumArtSource.fromPref(FaceScopedPreferences.getString(
                prefs, MiscPreferences.WEAR_ALBUM_ART_SOURCE, appearance))
        fun selected() = selection.effectiveArtwork(phone.albumArt.value, phone.backdropArt.value)
        fun refresh() {
            val next = selected()
            if (value !== next) value = next
        }
        value = selected()
        addSource(phone.albumArt) { refresh() }
        addSource(phone.backdropArt) { refresh() }
    }

    fun cached(): PanelTriad? = AlbumPaletteCache.get(artwork.value, source, needSeed)

    fun cancel() {
        extraction?.cancel()
        extraction = null
    }

    fun resolve(bitmap: Bitmap?, publish: (PanelTriad) -> Unit) {
        cancel()
        if (bitmap == null || bitmap.isRecycled) {
            publish(AlbumPaletteExtraction.fallbackTriad(themeAccent))
            return
        }
        AlbumPaletteCache.get(bitmap, source, needSeed)?.let {
            publish(it)
            return
        }
        // Only pixel extraction runs off main. A superseded job cannot write to the shared
        // single-entry cache or repaint this screen when its slow extraction finishes.
        extraction = scope.launch {
            val raw = withContext(Dispatchers.Default) {
                try {
                    AlbumPaletteExtraction.extract(bitmap, source, needSeed, emptyPaletteFallback)
                } catch (e: RuntimeException) {
                    // A bitmap can be recycled between the check and the Palette read.
                    if (!bitmap.isRecycled) throw e
                    null
                }
            }
            if (bitmap.isRecycled) {
                publish(AlbumPaletteExtraction.fallbackTriad(themeAccent))
            } else if (raw != null) {
                AlbumPaletteCache.put(bitmap, source, raw)
                publish(raw)
            }
        }
    }
}
