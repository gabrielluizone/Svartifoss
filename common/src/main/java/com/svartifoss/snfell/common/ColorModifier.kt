package com.svartifoss.snfell.common

import androidx.core.graphics.ColorUtils

/**
 * A tone filter applied *after* a [SurfaceColorTreatment] has produced its palette.
 *
 * This is deliberately a separate preference rather than more [SurfaceColorTreatment] cases: a
 * modifier is orthogonal to how the palette was derived, so "triadic but pastel" and "duotone but
 * warm" are both reachable without a combinatorial explosion of treatment values. [NONE] is the
 * identity, so an install that never touches the setting keeps rendering exactly as before.
 *
 * Modifiers never change hue *relationships* - a triad stays 120° apart after a pastel pass - they
 * only move saturation and lightness, or bias the hue of every slot by the same small amount.
 */
enum class ColorModifier(
        val preferenceValue: String,
        /** Multiplies HSL saturation here and HCT chroma in `AlbumColorScheme`. */
        val chromaScale: Float = 1f,
        /** Ceiling of the HSL saturation after scaling. */
        val saturationCap: Float = 1f,
        /** HSL lightness is clamped into this range; the full range leaves it alone. */
        val lightnessMin: Float = 0f,
        val lightnessMax: Float = 1f,
        /** HSL hue this tone pulls every colour toward, or null for no pull. */
        val hueAnchor: Float? = null,
        /** The same pull in HCT, as an sRGB colour whose hue is the anchor. */
        val hctAnchorColor: Int? = null,
        /** Fraction of the way to [hueAnchor] a colour travels; [BIAS_STRENGTH] by default. */
        val hueStrength: Float = 0.28f,
        /** Whether the lightness range also moves the seed of a Material scheme. */
        val movesSchemeTone: Boolean = false
) {
    NONE("none"),
    // Push chroma up and pull the tone toward the mid range where saturation actually reads;
    // boosting saturation on a near-black colour changes nothing visible.
    VIBRANT("vibrant", chromaScale = 1.45f, saturationCap = 0.95f,
            lightnessMin = 0.38f, lightnessMax = 0.62f),
    // Low chroma, high tone. The lightness floor is what makes it read as pastel rather than
    // simply desaturated - DESATURATED already covers the latter.
    PASTEL("pastel", chromaScale = 0.55f, saturationCap = 0.42f, lightnessMin = 0.72f),
    // The anchors are WARM_ANCHOR and COOL_ANCHOR, written out: an entry cannot read its own
    // companion while the enum is being built.
    WARM("warm", hueAnchor = 35f, hctAnchorColor = 0xFFFF9500.toInt()),
    COOL("cool", hueAnchor = 205f, hctAnchorColor = 0xFF0095FF.toInt()),

    /** Quieter colour at the same lightness: the cover's hue, said softly. */
    MUTED("muted", chromaScale = 0.6f),
    /** Rich and dark, like ink: more colour, lower lightness. */
    DEEP("deep", chromaScale = 1.15f, saturationCap = 0.9f, lightnessMax = 0.36f,
            movesSchemeTone = true),
    /** Light and clear without going pale the way Pastel does. */
    BRIGHT("bright", chromaScale = 1.1f, saturationCap = 0.9f, lightnessMin = 0.6f,
            movesSchemeTone = true),
    /** As much colour as a screen shows, at the lightness where it glows. */
    NEON("neon", chromaScale = 1.9f, saturationCap = 1f, lightnessMin = 0.5f, lightnessMax = 0.6f),
    /** Every colour without its hue: chrome in greys that follow the cover's lightness. */
    GREYSCALE("greyscale", chromaScale = 0f, saturationCap = 0f),
    /** Browns and ochres: warm, low in colour and a little dark. */
    EARTHY("earthy", chromaScale = 0.7f, saturationCap = 0.6f, lightnessMin = 0.28f,
            lightnessMax = 0.52f, hueAnchor = 32f, hctAnchorColor = 0xFFB0703A.toInt(),
            hueStrength = 0.4f, movesSchemeTone = true),
    /** Pale and cold, like light through ice. */
    ICY("icy", chromaScale = 0.6f, lightnessMin = 0.66f, hueAnchor = 195f,
            hctAnchorColor = 0xFF7FD8FF.toInt(), hueStrength = 0.4f, movesSchemeTone = true),
    /** Toward the orange and pink of a sky at dusk. */
    SUNSET("sunset", chromaScale = 1.2f, saturationCap = 0.95f, hueAnchor = 12f,
            hctAnchorColor = 0xFFFF5E3A.toInt(), hueStrength = 0.36f),
    /** Toward gold. */
    GOLDEN("golden", chromaScale = 1.15f, saturationCap = 0.95f, hueAnchor = 46f,
            hctAnchorColor = 0xFFFFC21A.toInt(), hueStrength = 0.36f),
    /** Toward pink. */
    ROSY("rosy", chromaScale = 1.05f, hueAnchor = 335f, hctAnchorColor = 0xFFFF5C9A.toInt(),
            hueStrength = 0.34f),
    /** Toward violet. */
    VIOLET("violet", chromaScale = 1.05f, hueAnchor = 270f, hctAnchorColor = 0xFF8A4DFF.toInt(),
            hueStrength = 0.34f),
    /** Toward the green of leaves. */
    VERDANT("verdant", chromaScale = 1.05f, hueAnchor = 125f, hctAnchorColor = 0xFF3FBF4F.toInt(),
            hueStrength = 0.34f),
    /** Toward the blue-green of the sea. */
    OCEANIC("oceanic", chromaScale = 1.1f, hueAnchor = 185f, hctAnchorColor = 0xFF00A6B5.toInt(),
            hueStrength = 0.36f);

    private val hasHuePull: Boolean get() = hueAnchor != null

    /** Applies this modifier to a single colour. Identity for [NONE]. */
    fun apply(color: Int): Int {
        if (this == NONE) return color
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        // A neutral source must stay neutral under a hue pull: a warm bias on greyscale artwork
        // would tint chrome a colour that appears nowhere in the cover.
        val neutral = hsl[1] < ColorHarmony.CHROMATIC_SATURATION_FLOOR
        if (neutral && hasHuePull && chromaScale == 1f && lightnessMin == 0f && lightnessMax == 1f) {
            return color
        }
        hsl[1] = (hsl[1] * chromaScale).coerceAtMost(saturationCap)
        hsl[2] = hsl[2].coerceIn(lightnessMin, lightnessMax)
        val anchor = hueAnchor
        if (anchor != null && !neutral) hsl[0] = biasHue(hsl[0], anchor, hueStrength)
        return ColorUtils.HSLToColor(hsl)
    }

    companion object {
        /** Hue the WARM bias pulls toward (amber) and how far COOL pulls (azure). */
        const val WARM_ANCHOR = 35f
        const val COOL_ANCHOR = 205f

        /** Fraction of the distance to the anchor hue a bias travels. Kept well under half so the
         *  album's own hue still dominates - this is a bias, not a recolour. */
        const val BIAS_STRENGTH = 0.28f

        /**
         * Moves [hue] toward [anchor] along the shorter arc of the hue wheel. Public and pure so
         * `common`'s JVM tests can pin the bias direction and strength without the Android runtime
         * that [apply]'s ColorUtils conversion needs.
         */
        fun biasHue(hue: Float, anchor: Float, strength: Float = BIAS_STRENGTH): Float {
            var delta = anchor - hue
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            return ((hue + delta * strength) % 360f + 360f) % 360f
        }

        /**
         * The value meaning "whatever the watch-wide Tone is set to".
         *
         * The same sentinel the per-element typefaces use, and for the same reason: a per-element
         * tone has to be offerable on Title, Artist and Clock without changing a single saved
         * theme or published theme, so its default must mean *keep what the watch already does*
         * rather than naming a tone of its own.
         */
        const val FOLLOW = "follow"

        /**
         * The tone one element paints in - its own choice, or [global] when it follows.
         *
         * An unknown or empty value resolves to [global] rather than to [NONE], since the value
         * can arrive from an imported backup, a community theme or a newer build, and silently
         * stripping someone's watch-wide tone off one element is the more surprising answer.
         */
        fun resolveElement(value: String?, global: ColorModifier): ColorModifier =
                if (value.isNullOrBlank() || value == FOLLOW) global
                else fromPreference(value, default = global)

        fun fromPreference(value: String?, default: ColorModifier = NONE): ColorModifier =
                entries.firstOrNull { it.preferenceValue == value } ?: default
    }
}
