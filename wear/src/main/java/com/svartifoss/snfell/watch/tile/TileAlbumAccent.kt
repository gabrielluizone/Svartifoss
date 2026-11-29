package com.svartifoss.snfell.watch.tile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.preference.PreferenceManager
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItemAsset
import com.google.android.gms.wearable.Wearable
import com.matejdro.wearutils.messages.getByteArrayAsset
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.watch.theme.WatchTheme
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteExtraction
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.view.panel.PanelTriad
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** Album colour shared by both Tiles, including their app-opening empty states. */
internal object TileAlbumAccent {
    /**
     * Reads the cover attached to the latest music state. The last successful result is retained
     * because the phone legitimately publishes an artwork-free idle state when playback ends; an
     * "Open Svartifoss" action should still look like the music surface the user just left, rather
     * than snapping back to the app's default green.
     */
    suspend fun readCurrentOrLast(context: Context): Int? {
        val dataClient = Wearable.getDataClient(context)
        val item = try {
            val buffer = dataClient.getDataItems(
                Uri.parse("wear://*${CommPaths.DATA_MUSIC_STATE}"),
                DataClient.FILTER_LITERAL
            ).await()
            try {
                buffer.firstOrNull()?.freeze()
            } finally {
                buffer.release()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return lastKnown(context)
        }
        if (item == null) return lastKnown(context)
        return fromAssetOrLast(context, dataClient, item.assets[CommPaths.ASSET_ALBUM_ART])
    }

    /**
     * The accent of the cover [asset], falling back to the previous album colour.
     *
     * Both Tiles ask on every render - the media Tile refreshes at least once a minute and on each
     * track change, the shortcuts Tile alongside it - and each ask used to read the cover out of
     * the Data Layer, decode it, run a Palette pass over it and write the result to disk, for a
     * cover that had not changed since the last ask. The Data Layer addresses assets by content,
     * so an asset id already seen (under the same accent source) is answered from memory, and the
     * colour is only written when it differs from the one stored.
     */
    suspend fun fromAssetOrLast(context: Context, dataClient: DataClient, asset: DataItemAsset?): Int? {
        if (asset == null) return lastKnown(context)
        val source = accentSource(context)
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val appearance = ThemeAppearance.resolve(prefs)
        val needSeed = PanelAppearanceResolver.materialSeedNeeded(prefs, appearance)
        // The raw palette is what is remembered, not the painted colour: the treatment, Tone and
        // hue shift are applied on every ask (cheap), so changing them reaches the Tile without a
        // new cover. Only a Material You treatment that now needs a seed the cached extraction
        // never took has to read the cover again.
        lastExtracted?.takeIf {
            it.assetId == asset.id && it.source == source &&
                    (!needSeed || it.raw?.materialSeed != null || it.raw == null)
        }?.let { cached ->
            return cached.raw?.let { paint(prefs, appearance, it) } ?: lastKnown(context)
        }
        val bitmap = try {
            // The screen-sized bound the player decodes the same cover at, so both extract the
            // accent from the same pixels.
            SampledBitmaps.decode(dataClient.getByteArrayAsset(asset),
                    SampledBitmaps.screenPx(context.resources))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not remembered: an asset that could not be read now may well be readable next time.
            return lastKnown(context)
        }
        val raw = extract(bitmap, source, needSeed)
        lastExtracted = Extracted(asset.id, source, raw)
        val fresh = raw?.let { paint(prefs, appearance, it) } ?: return lastKnown(context)
        val preferences = context.getSharedPreferences(CACHE_PREFERENCES, Context.MODE_PRIVATE)
        if (!preferences.contains(KEY_LAST_ACCENT) || preferences.getInt(KEY_LAST_ACCENT, 0) != fresh) {
            preferences.edit().putInt(KEY_LAST_ACCENT, fresh).apply()
        }
        return fresh
    }

    /** The raw palette last extracted and what it was extracted from - see [fromAssetOrLast]. */
    private class Extracted(val assetId: String, val source: AlbumAccentSource, val raw: PanelTriad?)

    @Volatile
    private var lastExtracted: Extracted? = null

    fun lastKnown(context: Context): Int? {
        val preferences = context.getSharedPreferences(CACHE_PREFERENCES, Context.MODE_PRIVATE)
        return if (preferences.contains(KEY_LAST_ACCENT)) {
            preferences.getInt(KEY_LAST_ACCENT, WatchTheme.ACCENT_DEFAULT)
        } else {
            null
        }
    }

    /**
     * Keeps a cover colour legible on the black Tile background: an excessive saturation is
     * clamped, then the colour's tone is raised until it reads at body-text contrast on black
     * ([Legibility]). The value floor this replaced (HSV value 0.55) was a brightness only in name -
     * a deep blue at that value measures 1.5:1 against black, a deep red 2.2:1.
     */
    fun displayColor(raw: Int?): Int {
        val base = raw ?: return WatchTheme.ACCENT_DEFAULT
        val hsv = FloatArray(3)
        Color.colorToHSV(base, hsv)
        if (hsv[1] > 0.9f) hsv[1] = 0.9f
        return Legibility.on(Color.HSVToColor(hsv), WatchTheme.BACKGROUND_BLACK, Legibility.TEXT)
    }

    /**
     * Black or white content for a filled accent control, whichever reads better on it. It used to
     * switch at a perceived brightness of 0.6 - an unweighted, non-linear "luma" - which handed
     * white glyphs to every light pastel button between there and the true crossover.
     */
    fun contentColor(accent: Int): Int =
            Legibility.bestOf(accent, WatchTheme.COLOR_WHITE, WatchTheme.BACKGROUND_BLACK)

    private fun extract(bitmap: Bitmap?, source: AlbumAccentSource, withMaterialSeed: Boolean): PanelTriad? {
        if (bitmap == null) return null
        return try {
            AlbumPaletteExtraction.extract(bitmap, source, withMaterialSeed)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * The colour the player paints for this raw palette: the face-wide treatment, Tone, hue shift
     * and Normal colour, through the same resolver the menu, the queue and the panels use. The
     * Tile used to paint the raw accent with only the grey promotion applied, which agreed with
     * the player under Expressive and with nothing else - a Material You watch showed its Tiles
     * in a colour its player never used.
     */
    private fun paint(
            prefs: android.content.SharedPreferences,
            appearance: com.svartifoss.snfell.common.AppearanceContext,
            raw: PanelTriad
    ): Int = PanelAppearanceResolver.globalTriad(prefs, appearance, raw, phoneAccent(prefs)).primary

    /** The player's static fallback colour: the phone's accent when it sent one, else the sage. */
    private fun phoneAccent(prefs: android.content.SharedPreferences): Int =
            PanelAppearanceResolver.parseHexColorOrNull(
                    Preferences.getString(prefs, MiscPreferences.WEAR_PHONE_ACCENT_COLOR))
                    ?: WatchTheme.ACCENT_DEFAULT

    private fun accentSource(context: Context): AlbumAccentSource {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        return AlbumAccentSource.fromPreference(
            FaceScopedPreferences.getString(
                preferences,
                MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE,
                ThemeAppearance.resolve(preferences)
            )
        )
    }

    private const val CACHE_PREFERENCES = "tile_album_accent"
    private const val KEY_LAST_ACCENT = "last_accent"
}
