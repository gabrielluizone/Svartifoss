package com.svartifoss.snfell.view.settings

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.FontRes
import androidx.core.content.res.ResourcesCompat
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.DeviceLocalAppearance
import com.svartifoss.snfell.common.FlexTypefaceCache
import com.svartifoss.snfell.common.FlexTypefaces
import com.svartifoss.snfell.common.WatchTypography
import timber.log.Timber
import java.util.WeakHashMap

/**
 * Phone-side resolver for `MiscPreferences.WEAR_FONT` keys, mirroring the watch's
 * `watchFontTypeface` (mobile cannot depend on wear, so the mapping is duplicated - keep the key
 * sets in step).
 *
 * Extracted out of `WatchPreviewView` so the font *picker* can render each option in the font it
 * names. Before that, choosing a font was blind: the list showed every entry in the phone's own UI
 * font, so the only way to see a typeface was to select it and look at the watch.
 */
object WatchFontCatalog {

    /**
     * Resource ids for the expanded bundled catalog.
     *
     * These must stay as static `R.font` references instead of name lookups: release APKs enable
     * `shrinkResources`, which cannot see a resource reached only through `getIdentifier`. The
     * watch app carries only the families in `CatalogFontContract.ON_WATCH` and is sent the others
     * from here ([CatalogFontSender]), so a family missing from this table exists nowhere.
     */
    private val expandedBundledFontResources: Map<String, Int> = mapOf(
            "abeezee" to R.font.abeezee_regular,
            "abril_fatface" to R.font.abril_fatface_regular,
            "acme" to R.font.acme_regular,
            "alata" to R.font.alata_regular,
            "aleo" to R.font.aleo_regular,
            "alfa_slab_one" to R.font.alfa_slab_one_regular,
            "amatic_sc" to R.font.amatic_sc_regular,
            "anton" to R.font.anton_regular,
            "arvo" to R.font.arvo_regular,
            "bangers" to R.font.bangers_regular,
            "black_ops_one" to R.font.black_ops_one_regular,
            "bree_serif" to R.font.bree_serif_regular,
            "cabin" to R.font.cabin_regular,
            "chivo" to R.font.chivo_regular,
            "courier_prime" to R.font.courier_prime_regular,
            "crete_round" to R.font.crete_round_regular,
            "crimson_pro" to R.font.crimson_pro_regular,
            "dm_sans" to R.font.dm_sans_regular,
            "domine" to R.font.domine_regular,
            "exo_2" to R.font.exo_2_regular,
            "fira_code" to R.font.fira_code_regular,
            "inconsolata" to R.font.inconsolata_regular,
            "indie_flower" to R.font.indie_flower_regular,
            "josefin_sans" to R.font.josefin_sans_regular,
            "jost" to R.font.jost_regular,
            "kanit" to R.font.kanit_regular,
            "lexend" to R.font.lexend_regular,
            "lobster" to R.font.lobster_regular,
            "manrope" to R.font.manrope_regular,
            "mulish" to R.font.mulish_regular,
            "nunito" to R.font.nunito_regular,
            "outfit" to R.font.outfit_regular,
            "oxanium" to R.font.oxanium_regular,
            "play" to R.font.play_regular,
            "plus_jakarta_sans" to R.font.plus_jakarta_sans_regular,
            "press_start_2p" to R.font.press_start_2p_regular,
            "quicksand" to R.font.quicksand_regular,
            "rajdhani" to R.font.rajdhani_regular,
            "righteous" to R.font.righteous_regular,
            "roboto_mono" to R.font.roboto_mono_regular,
            "rowdies" to R.font.rowdies_regular,
            "russo_one" to R.font.russo_one_regular,
            "shrikhand" to R.font.shrikhand_regular,
            "silkscreen" to R.font.silkscreen_regular,
            "source_code_pro" to R.font.source_code_pro_regular,
            "staatliches" to R.font.staatliches_regular,
            "teko" to R.font.teko_regular,
            "titillium_web" to R.font.titillium_web_regular,
            "varela_round" to R.font.varela_round_regular,
            "yanone_kaffeesatz" to R.font.yanone_kaffeesatz_regular,
            "zilla_slab" to R.font.zilla_slab_regular,
            "lato" to R.font.lato_regular,
            "merriweather_sans" to R.font.merriweather_sans_regular,
            "source_sans_3" to R.font.source_sans_3_regular,
            "source_serif_4" to R.font.source_serif_4_regular,
            "libre_baskerville" to R.font.libre_baskerville_regular,
            "libre_franklin" to R.font.libre_franklin_regular,
            "ibm_plex_sans" to R.font.ibm_plex_sans_regular,
            "ibm_plex_mono" to R.font.ibm_plex_mono_regular,
            "ibm_plex_serif" to R.font.ibm_plex_serif_regular,
            "work_sans" to R.font.work_sans_regular,
            "karla" to R.font.karla_regular,
            "sora" to R.font.sora_regular,
            "urbanist" to R.font.urbanist_regular,
            "be_vietnam_pro" to R.font.be_vietnam_pro_regular,
            "red_hat_display" to R.font.red_hat_display_regular,
            "red_hat_text" to R.font.red_hat_text_regular,
            "red_hat_mono" to R.font.red_hat_mono_regular,
            "syne" to R.font.syne_regular,
            "instrument_sans" to R.font.instrument_sans_regular,
            "figtree" to R.font.figtree_regular,
            "gabarito" to R.font.gabarito_regular,
            "bricolage_grotesque" to R.font.bricolage_grotesque_regular,
            "dm_serif_display" to R.font.dm_serif_display_regular,
            "cormorant_garamond" to R.font.cormorant_garamond_regular,
            "cormorant" to R.font.cormorant_regular,
            "bitter" to R.font.bitter_regular,
            "spectral" to R.font.spectral_regular,
            "vollkorn" to R.font.vollkorn_regular,
            "raleway" to R.font.raleway_regular,
            "league_spartan" to R.font.league_spartan_regular,
            "saira" to R.font.saira_regular,
            "signika" to R.font.signika_regular,
            "sofia_sans" to R.font.sofia_sans_regular,
            "overpass" to R.font.overpass_regular,
            "public_sans" to R.font.public_sans_regular,
            "questrial" to R.font.questrial_regular,
            "dosis" to R.font.dosis_regular,
            "prompt" to R.font.prompt_regular,
            "unbounded" to R.font.unbounded_regular,
            "recursive" to R.font.recursive_regular,
            "trispace" to R.font.trispace_regular,
            "noto_sans" to R.font.noto_sans_regular,
            "noto_serif" to R.font.noto_serif_regular,
            "noto_sans_mono" to R.font.noto_sans_mono_regular,
            "heebo" to R.font.heebo_regular,
            "hind" to R.font.hind_regular,
            "hind_madurai" to R.font.hind_madurai_regular,
            "kumbh_sans" to R.font.kumbh_sans_regular,
            "alegreya" to R.font.alegreya_regular,
            "assistant" to R.font.assistant_regular,
            "doto" to R.font.doto_regular,
            "pixelify_sans" to R.font.pixelify_sans_regular,
            "chakra_petch" to R.font.chakra_petch_regular,
            "tektur" to R.font.tektur_regular,
            "michroma" to R.font.michroma_regular,
            "audiowide" to R.font.audiowide_regular,
            "share_tech_mono" to R.font.share_tech_mono_regular,
            "vt323" to R.font.vt323_regular,
            "major_mono_display" to R.font.major_mono_display_regular,
            "bungee" to R.font.bungee_regular,
            "monoton" to R.font.monoton_regular,
            "jetbrains_mono" to R.font.jetbrains_mono_regular,
            "martian_mono" to R.font.martian_mono_regular,
            "dm_mono" to R.font.dm_mono_regular,
            "geist_mono" to R.font.geist_mono_regular,
            "azeret_mono" to R.font.azeret_mono_regular,
            "geist" to R.font.geist_regular,
            "onest" to R.font.onest_regular,
            "hanken_grotesk" to R.font.hanken_grotesk_regular,
            "schibsted_grotesk" to R.font.schibsted_grotesk_regular,
            "albert_sans" to R.font.albert_sans_regular,
            "archivo" to R.font.archivo_regular,
            "epilogue" to R.font.epilogue_regular,
            "nunito_sans" to R.font.nunito_sans_regular,
            "comfortaa" to R.font.comfortaa_regular,
            "fredoka" to R.font.fredoka_regular,
            "big_shoulders" to R.font.big_shoulders_regular,
            "antonio" to R.font.antonio_regular,
            "fjalla_one" to R.font.fjalla_one_regular,
            "eb_garamond" to R.font.eb_garamond_regular,
            "newsreader" to R.font.newsreader_regular,
            "young_serif" to R.font.young_serif_regular,
            "instrument_serif" to R.font.instrument_serif_regular,
            "bodoni_moda" to R.font.bodoni_moda_regular,
            "cinzel" to R.font.cinzel_regular,
            "literata" to R.font.literata_regular,
            "gloock" to R.font.gloock_regular,
            "pacifico" to R.font.pacifico_regular,
            "great_vibes" to R.font.great_vibes_regular,
            "shadows_into_light" to R.font.shadows_into_light_regular
    )

    /**
     * The bundled font resource [key] names, or null for a system family, the imported font, the
     * default and unknown keys. One table for [typefaceFor] and [listRowTypefaceFor], which load
     * the same file and differ only in whether they keep it, and for [CatalogFontSender].
     */
    @FontRes
    internal fun bundledResourceFor(key: String?): Int? =
            key?.let(expandedBundledFontResources::get) ?: when (key) {
                // Keep both legacy keys so saved preferences and imported themes continue to work.
                // "typewriter" used to select Mom's Typewriter; that font carried no redistribution
                // license this project ever held, so the file was removed and the key now aliases
                // to Special Elite, mirroring "love_letter".
                "typewriter" -> R.font.special_elite_regular
                "love_letter" -> R.font.special_elite_regular
                "poppins" -> R.font.poppins_regular
                "montserrat" -> R.font.montserrat_regular
                "marcellus" -> R.font.marcellus_regular
                "bebas_neue" -> R.font.bebas_neue_regular
                "playfair" -> R.font.playfair_display_regular
                "space_grotesk" -> R.font.space_grotesk_regular
                "orbitron" -> R.font.orbitron_regular
                "caveat" -> R.font.caveat_regular
                "inter" -> R.font.inter_regular
                "atkinson_hyperlegible" -> R.font.atkinson_hyperlegible_regular
                "rubik" -> R.font.rubik_regular
                "barlow_condensed" -> R.font.barlow_condensed_regular
                "oswald" -> R.font.oswald_regular
                "lora" -> R.font.lora_regular
                "fraunces" -> R.font.fraunces_regular
                "space_mono" -> R.font.space_mono_regular
                "archivo_black" -> R.font.archivo_black_regular
                "dancing_script" -> R.font.dancing_script_regular
                else -> null
            }

    /** The same for the layouts of `common/scene`, which also draw with the axes of Google Sans Flex. */
    @FontRes
    internal fun sceneResourceFor(key: String): Int? =
            if (WatchTypography.isFlexFont(key)) R.font.google_sans_flex else bundledResourceFor(key)

    /**
     * The typeface for [key], or null when the caller's own preloaded Google Sans should be used
     * (the default, and the fallback for unknown keys).
     *
     * Bundled fonts keep a stable base per resource; system families use [Typeface.create],
     * which silently substitutes the default family on a device that lacks one - that is also the
     * honest preview, since the watch would do exactly the same.
     */
    fun typefaceFor(context: Context, key: String?): Typeface? =
            bundledResourceFor(key)?.let { bundledTypeface(context, it) }
                    ?: when (key) {
                        "roboto" -> Typeface.DEFAULT
                        // The typeface imported from this phone's storage. Resolving it here is
                        // what makes the preview honest: the watch reads the same key out of the
                        // same file, so a face previewed in an imported font renders in it.
                        DeviceLocalAppearance.USER_FONT_KEY -> UserFontStore.typeface(context)
                        "rounded" -> Typeface.create("sans-serif-rounded", Typeface.NORMAL)
                        "sans_light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
                        "sans_thin" -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
                        "sans_medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                        "sans_black" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                        "roboto_thin" -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
                        "roboto_light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
                        "roboto_medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                        "roboto_black" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                        "roboto_condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
                        "small_caps" -> Typeface.create("sans-serif-smallcaps", Typeface.NORMAL)
                        "casual" -> Typeface.create("casual", Typeface.NORMAL)
                        "serif" -> Typeface.SERIF
                        "serif_monospace" -> Typeface.create("serif-monospace", Typeface.NORMAL)
                        "monospace" -> Typeface.MONOSPACE
                        "cursive" -> Typeface.create("cursive", Typeface.NORMAL)
                        "condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
                        "condensed_light" -> Typeface.create("sans-serif-condensed-light", Typeface.NORMAL)
                        "condensed_medium" -> Typeface.create("sans-serif-condensed-medium", Typeface.NORMAL)
                        else -> null
                    }

    /**
     * Like [typefaceFor] but never null, resolving the default and every unknown key to bundled
     * Google Sans. Google Sans Flex resolves to its own variable master at default axes - enough
     * for a picker row, which is not the place to preview axis settings.
     */
    @Synchronized
    fun previewTypefaceFor(context: Context, key: String?): Typeface {
        if (WatchTypography.isFlexFont(key)) {
            // Keep this base outside the variable LRU: menus derive bold styles from it, which
            // Android retains in a process-wide cache keyed by the base's native identity.
            return defaultFlexTypeface ?: (runCatching {
                Typeface.createFromFile(FlexTypefaces.file(context, R.font.google_sans_flex))
            }.getOrNull() ?: Typeface.DEFAULT).also { defaultFlexTypeface = it }
        }
        return typefaceFor(context, key)
                ?: bundledTypeface(context, R.font.google_sans_regular)
                ?: Typeface.DEFAULT
    }

    /**
     * [previewTypefaceFor] for one row of a font list, which does not keep what it loads.
     *
     * The picker draws every row in its own font, so scrolling it once loads all 122 bundled
     * fonts, and through [bundledTypeface] each was pinned for the life of the process - the one
     * that lives on as the music service. Rows instead take ResourcesCompat's own small cache, so
     * a font scrolled out of it can be freed once the platform's text caches (Skia's glyph cache,
     * the layout cache) let go of it too; on a Pixel 3 that is not at once, since those are only
     * emptied by eviction in a process the system treats as foreground (docs/memory-investigation.md).
     * Safe only because a row shows its font and never derives a style from it: deriving is what
     * [bundledTypefaces] exists to keep stable. A font already kept there is reused, so the selected
     * one never loads twice.
     */
    @Synchronized
    fun listRowTypefaceFor(context: Context, key: String?): Typeface {
        if (WatchTypography.isFlexFont(key)) return previewTypefaceFor(context, key)
        val resource = bundledResourceFor(key) ?: return previewTypefaceFor(context, key)
        return bundledTypefaces[resource]
                ?: ResourcesCompat.getFont(context.applicationContext, resource)
                ?: previewTypefaceFor(context, null)
    }

    // ResourcesCompat's small LRU can reload a font after browsing the picker. Android's styled
    // typeface caches then retain another native family. This map is bounded by bundled resource
    // IDs and deliberately shares aliases, so revisiting a font keeps the same native base.
    private val bundledTypefaces = mutableMapOf<Int, Typeface?>()
    private var defaultFlexTypeface: Typeface? = null
    private val variableFlexTypefaces = FlexTypefaceCache<Typeface?>()
    // A Paint may still hold a font after LRU eviction. Weak provenance lets us derive its style
    // without passing that base to Android's permanently retained styled-typeface caches.
    private data class FlexVariant(
            val spec: WatchTypography.TextSpec,
            val axes: WatchTypography.FlexAxes
    )
    private val flexVariants = WeakHashMap<Typeface, FlexVariant>()

    @Synchronized
    internal fun bundledTypeface(context: Context, @FontRes resourceId: Int): Typeface? {
        if (bundledTypefaces.containsKey(resourceId)) return bundledTypefaces[resourceId]
        return ResourcesCompat.getFont(context.applicationContext, resourceId).also {
            bundledTypefaces[resourceId] = it
        }
    }

    /** The same variable-font settings as Wear, reused across frames and preview instances. */
    @Synchronized
    fun flexTypefaceFor(
            context: Context,
            spec: WatchTypography.TextSpec,
            axes: WatchTypography.FlexAxes
    ): Typeface? = variableFlexTypefaces.getOrLoad(spec, axes) { settings ->
        try {
            FlexTypefaces.build(context, FLEX_FILES, spec, axes, settings)
                    ?.also { flexVariants[it] = FlexVariant(spec, axes) }
        } catch (e: Exception) {
            Timber.w(e, "Flex variation settings rejected in preview: %s", settings)
            null
        } ?: bundledTypeface(context, R.font.google_sans_flex)
    }

    /** Derive Flex through its axes, so style changes cannot retain evicted variable families. */
    @Synchronized
    fun styledTypefaceFor(context: Context, base: Typeface?, style: Int): Typeface {
        val variant = flexVariants[base] ?: return Typeface.create(base, style)
        if (base != null && base.style == style) return base
        return flexTypefaceFor(context, variant.spec.copy(
                weight = if (style and Typeface.BOLD != 0) 700 else 400,
                italic = style and Typeface.ITALIC != 0), variant.axes) ?: base ?: Typeface.DEFAULT
    }

    @Synchronized
    fun weightedTypefaceFor(
            context: Context,
            base: Typeface,
            weight: Int,
            italic: Boolean
    ): Typeface {
        val variant = flexVariants[base]
        if (variant != null) {
            return flexTypefaceFor(context, variant.spec.copy(weight = weight, italic = italic),
                    variant.axes) ?: base
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, weight, italic)
        } else {
            val style = (if (weight >= 600) Typeface.BOLD else Typeface.NORMAL) or
                    (if (italic) Typeface.ITALIC else Typeface.NORMAL)
            Typeface.create(base, style)
        }
    }

    private val FLEX_FILES = FlexTypefaces.Files(
            flex = R.font.google_sans_flex,
            regular = R.font.google_sans_regular,
            bold = R.font.google_sans_bold)
}
