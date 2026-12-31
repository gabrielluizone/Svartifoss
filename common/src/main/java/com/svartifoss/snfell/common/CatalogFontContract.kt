package com.svartifoss.snfell.common

/**
 * Which of the font picker's families the watch app carries, and how it gets the others.
 *
 * The phone app has them all, because its picker draws each one. The watch app carries the ones the
 * layouts use out of the box plus a few common choices, and asks the phone for any other family its
 * settings name ([CommPaths.MESSAGE_REQUEST_CATALOG_FONTS]). The phone answers with one DataItem per
 * family, the watch keeps the file, and until it arrives the text is drawn in Google Sans.
 *
 * The watch asks instead of the phone sending: only the watch knows what it already has, and a watch
 * app old enough to carry every family never asks.
 */
object CatalogFontContract {

    /** Families in the watch APK. `CatalogFontParityTest` pins this to the files that are there. */
    val ON_WATCH: Set<String> = setOf(
            "google_sans", WatchTypography.FLEX_FONT_KEY,
            // The two names of Special Elite, which the player also uses on its own for some titles.
            "love_letter", "typewriter",
            "alfa_slab_one", "archivo_black", "bebas_neue", "caveat", "fira_code", "fraunces", "inter",
            "jost", "marcellus", "montserrat", "outfit", "plus_jakarta_sans", "poppins",
            "press_start_2p", "righteous", "roboto_mono", "rowdies", "russo_one", "saira", "space_grotesk", "staatliches",
            "urbanist", "varela_round",
            // The families of the ten layouts the owner chose on 2026-12-30.
            "cinzel", "cormorant_garamond", "dm_sans", "instrument_serif", "monoton", "overpass", "oxanium",
            "pacifico", "shadows_into_light", "share_tech_mono", "shrikhand", "sora", "space_mono", "vt323",
            // The families of the twenty layouts the owner chose on 2026-12-31.
            "dm_serif_display", "zilla_slab", "anton", "oswald", "courier_prime", "playfair", "silkscreen", "dm_mono",
            "unbounded", "bodoni_moda", "spectral", "libre_baskerville", "arvo", "bungee", "josefin_sans", "michroma",
            "fredoka", "indie_flower", "nunito")

    /** Families that come with the system. */
    val SYSTEM: Set<String> = setOf(
            "roboto", "roboto_thin", "roboto_light", "roboto_medium", "roboto_black",
            "roboto_condensed", "rounded", "sans_light", "sans_thin", "sans_medium", "sans_black",
            "small_caps", "casual", "serif", "serif_monospace", "monospace", "cursive", "condensed",
            "condensed_light", "condensed_medium")

    /** Bumped when a font file changes, so a watch fetches it again. */
    const val REVISION = 1

    /** The largest family is 2.4 MB. */
    const val MAX_FONT_BYTES = 4 * 1024 * 1024

    /** Asked for at once. The rest follow when these arrive. */
    const val MAX_PER_REQUEST = 6

    /** Not a word the font settings use for something else, and safe as a file name. */
    private val KEY = Regex("[a-z0-9_]{1,40}")
    private val NOT_FAMILIES = setOf("follow", DeviceLocalAppearance.USER_FONT_KEY)

    fun isFetched(key: String): Boolean =
            KEY.matches(key) && key !in ON_WATCH && key !in SYSTEM && key !in NOT_FAMILIES

    /** The families [settings] names that have to come from the phone, those on screen first. */
    fun wanted(settings: Map<String, *>, activeScope: String): List<String> = settings.entries
            .filter { (key, value) ->
                key.substringBefore(FaceScopedPreferences.SCOPE_SEPARATOR) in DeviceLocalAppearance.FONT_KEYS &&
                        value is String && isFetched(value)
            }
            .sortedByDescending { it.key.endsWith(FaceScopedPreferences.SCOPE_SEPARATOR + activeScope) }
            .map { it.value as String }
            .distinct()

    fun encodeRequest(keys: List<String>): ByteArray =
            keys.take(MAX_PER_REQUEST).joinToString("\n").toByteArray(Charsets.UTF_8)

    fun decodeRequest(payload: ByteArray?): List<String> =
            payload?.toString(Charsets.UTF_8).orEmpty().split('\n')
                    .filter(::isFetched).distinct().take(MAX_PER_REQUEST)

    fun pathFor(key: String): String = "${CommPaths.DATA_CATALOG_FONT_PREFIX}/$REVISION/$key"

    /** The family an item brings, or null for another revision's or anything unexpected. */
    fun keyFrom(path: String?): String? =
            path?.substringAfterLast('/')?.takeIf { isFetched(it) && path == pathFor(it) }

    fun isAcceptableSize(bytes: Int): Boolean =
            bytes in UserFontContract.MIN_FONT_BYTES..MAX_FONT_BYTES
}
