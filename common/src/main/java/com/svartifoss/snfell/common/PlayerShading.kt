package com.svartifoss.snfell.common

/**
 * User-selected treatment drawn between the player artwork and its chrome.
 *
 * Persisted values intentionally stay renderer-agnostic: the phone preview, the View-based
 * Classic face and every Compose face decode the same enum, then use their native drawing API.
 */
enum class PlayerShadingStyle(
        val preferenceValue: String,
        /**
         * The gradient a renderer draws for this style when it has no code of its own for it.
         * The styles that came first are written out in each renderer; every later one is only
         * this, so the watch's two renderers and the preview cannot draw it differently.
         */
        val recipe: ShadingRecipe? = null
) {
    /** Use the background's authored scrim; plain artwork resolves to the neutral bottom fade. */
    FOLLOW("follow"),
    /** Darken only the circular bezel while leaving the centre comparatively open. */
    EDGE_VIGNETTE("edge_vignette"),
    EDGE_VIGNETTE_STRONG("edge_vignette_strong"),
    EDGE_VIGNETTE_HEAVY("edge_vignette_heavy"),
    /** Diagonal shadow gathering in the lower-right corner, like the Classic composition. */
    BOTTOM_CORNER("bottom_corner"),
    /** A conventional transparent-to-black fade towards the bottom edge. */
    BOTTOM_FADE("bottom_fade"),
    /** Separate shadows at the top and bottom, leaving the middle clear. */
    FLOOR_CEILING("floor_ceiling"),
    /** An even black filter across the complete player background. */
    FULL_FILTER("full_filter"),
    /** A dark monochromatic wash derived from the album's primary colour. */
    ALBUM_TINT("album_tint"),
    /** A diagonal wash made from two real album swatches. */
    DUOTONE("duotone"),
    /** Dark side edges with a clear vertical strip through the centre. */
    SIDE_CURTAINS("side_curtains"),
    /** A conventional fade from the upper edge, leaving bottom controls over clear artwork. */
    TOP_FADE("top_fade"),
    /** Darkens every edge while preserving a circular pool of light in the centre. */
    CENTER_SPOTLIGHT("center_spotlight"),
    /** Shadow running diagonally from upper-left to lower-right. */
    DIAGONAL("diagonal"),
    /** A single dark curtain entering from the left edge. */
    LEFT_CURTAIN("left_curtain"),
    /** A single dark curtain entering from the right edge. */
    RIGHT_CURTAIN("right_curtain"),
    /** Dark upper and lower thirds with a narrow clear strip through the middle. */
    CENTER_BAND("center_band"),
    /** Two opposing diagonal shadows that meet without covering the central controls. */
    CROSSFADE("crossfade"),
    /** Shadow gathering in the upper-left corner. */
    TOP_LEFT_CORNER("top_left_corner", ShadingRecipe.linear(1f, 1f, 0f, 0f, 0f to 0f, .42f to 0f, 1f to .94f)),
    /** Shadow gathering in the upper-right corner. */
    TOP_RIGHT_CORNER("top_right_corner", ShadingRecipe.linear(0f, 1f, 1f, 0f, 0f to 0f, .42f to 0f, 1f to .94f)),
    /** Shadow gathering in the lower-left corner. */
    BOTTOM_LEFT_CORNER("bottom_left_corner", ShadingRecipe.linear(1f, 0f, 0f, 1f, 0f to 0f, .42f to 0f, 1f to .94f)),
    /** A gentle darkening of the rim that leaves most of the cover alone. */
    SOFT_VIGNETTE("soft_vignette", ShadingRecipe.radial(.5f, .5f, .7f, 0f to 0f, .6f to 0f, 1f to .55f)),
    /** A bottom fade that climbs almost to the top. */
    DEEP_FLOOR("deep_floor", ShadingRecipe.linear(0f, 0f, 0f, 1f, 0f to 0f, .18f to 0f, 1f to 1f)),
    /** Only the lowest third goes dark, under the controls. */
    LOW_HORIZON("low_horizon", ShadingRecipe.linear(0f, 0f, 0f, 1f, 0f to 0f, .66f to 0f, 1f to .96f)),
    /** Dark bars above and below, as a film is shown on a wide screen. */
    LETTERBOX("letterbox", ShadingRecipe.linear(0f, 0f, 0f, 1f,
            0f to .95f, .16f to .95f, .24f to 0f, .76f to 0f, .84f to .95f, 1f to .95f)),
    /** Dark bars at both sides. */
    PILLARBOX("pillarbox", ShadingRecipe.linear(0f, 0f, 1f, 0f,
            0f to .95f, .16f to .95f, .24f to 0f, .76f to 0f, .84f to .95f, 1f to .95f)),
    /** A pool of light near the top, darker everywhere else. */
    TOP_SPOTLIGHT("top_spotlight", ShadingRecipe.radial(.5f, .25f, .78f, 0f to 0f, .3f to 0f, 1f to .9f)),
    /** A pool of light near the bottom, darker everywhere else. */
    BOTTOM_SPOTLIGHT("bottom_spotlight", ShadingRecipe.radial(.5f, .78f, .78f, 0f to 0f, .3f to 0f, 1f to .9f)),
    /** A dark band running from corner to corner through the middle. */
    DIAGONAL_BAND("diagonal_band", ShadingRecipe.linear(0f, 0f, 1f, 1f,
            0f to 0f, .32f to 0f, .5f to .8f, .68f to 0f, 1f to 0f)),
    /** A dark ring between the centre and the rim. */
    RING("ring", ShadingRecipe.radial(.5f, .5f, .5f, 0f to 0f, .52f to 0f, .74f to .82f, .96f to 0f, 1f to 0f)),
    /** An even filter, lighter than Full filter. */
    LIGHT_FILTER("light_filter", ShadingRecipe.linear(0f, 0f, 0f, 1f, 0f to .3f, 1f to .3f)),
    /** An even filter, darker than Full filter. */
    HEAVY_FILTER("heavy_filter", ShadingRecipe.linear(0f, 0f, 0f, 1f, 0f to .78f, 1f to .78f));

    companion object {
        fun fromPreference(value: String?): PlayerShadingStyle =
                entries.firstOrNull { it.preferenceValue == value } ?: FOLLOW
    }
}

/**
 * Shading strength is a percentage the user sets directly (see `album_art_dim_strength`), read as
 * `percent / 100f`. 100% applies the full authored max-alpha; values above it push toward a
 * near-opaque darkest stop for users who want more contrast, up to [SHADING_MAX_MULTIPLIER].
 */
const val SHADING_MAX_PERCENT = 150

/** Ceiling the shading multiplier (percent / 100) is clamped to across every consumer. */
const val SHADING_MAX_MULTIPLIER = SHADING_MAX_PERCENT / 100f

/** Named strength stops retained only for legacy value migration; the live path is numeric. */
enum class PlayerShadingIntensity(val preferenceValue: String, val multiplier: Float) {
    SOFT("soft", .45f),
    BALANCED("balanced", .80f),
    STRONG("strong", 1f);

    companion object {
        fun fromPreference(value: String?): PlayerShadingIntensity =
                entries.firstOrNull { it.preferenceValue == value } ?: BALANCED

        /** Percentage a legacy named level corresponds to, for one-time migration to numeric. */
        fun percentFor(value: String?): Int =
                ((fromPreference(value).multiplier) * 100f).toInt()
    }
}

/**
 * One gradient of the shading colour, in fractions of the screen, so it reads the same on any
 * size. A linear one runs from ([x0], [y0]) to ([x1], [y1]); a radial one is centred at
 * ([x0], [y0]) with a radius of [x1] times the screen's larger side. [alphas] is the most the colour
 * covers at each of [stops] at 100 % strength; zero there is clear.
 */
class ShadingRecipe private constructor(
        val radial: Boolean,
        val x0: Float,
        val y0: Float,
        val x1: Float,
        val y1: Float,
        val stops: FloatArray,
        val alphas: FloatArray
) {
    companion object {
        fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Float>) =
                ShadingRecipe(false, x0, y0, x1, y1,
                        stops.map { it.first }.toFloatArray(), stops.map { it.second }.toFloatArray())

        fun radial(cx: Float, cy: Float, radius: Float, vararg stops: Pair<Float, Float>) =
                ShadingRecipe(true, cx, cy, radius, 0f,
                        stops.map { it.first }.toFloatArray(), stops.map { it.second }.toFloatArray())
    }
}
