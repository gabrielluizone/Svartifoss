package com.svartifoss.snfell.common

/**
 * A wash of the album accent pooled along the bottom edge of the screen, concentric with the case.
 *
 * A *piece*, not part of any one face. It began inside the lyrics screen and the Verse face, which
 * is exactly the mistake this enum exists to undo: a distinctive treatment welded into one
 * composition cannot be put on another face or saved into a custom theme, so the only way to have
 * it was to accept everything else that face decided too.
 *
 * Rendered by the shared player-background layer, so it sits above the backdrop and below the
 * face's own content - which is the only stacking that works. Drawn over the whole face it would
 * tint the text; drawn under an opaque backdrop it would hide it. Split and Classic place their
 * equivalent layer after their own opaque backdrop.
 *
 * [OFF] is the default for every face but Verse. This is a strong, opinionated treatment, and
 * turning it on everywhere would redesign fifteen faces nobody asked to have redesigned.
 */
enum class AccentFloorStyle(
        val preferenceValue: String,
        /** Peak alpha of the accent at the very bottom of the screen. */
        val maxAlpha: Float,
        /** Where the ring starts, as a fraction of the screen radius - lower reaches further in. */
        val innerStop: Float,
        /** Where the vertical mask begins, as a fraction of screen height - lower reaches higher. */
        val maskStart: Float,
) {
    OFF("off", 0f, 1f, 1f),

    /** A hairline hint at the bezel, useful when the lower chrome is already visually busy. */
    WHISPER("whisper", 0.14f, 0.72f, 0.78f),

    /** Barely there: a hint of colour at the rim, for faces with content near the bottom. */
    SOFT("soft", 0.26f, 0.62f, 0.70f),

    /** What the lyrics screen and the Verse face ship with. */
    STANDARD("standard", 0.44f, 0.55f, 0.62f),

    /** Reaches further up the screen and holds more colour. */
    BOLD("bold", 0.62f, 0.45f, 0.52f),

    /** A brighter pool that reaches behind the complete lower control row. */
    RADIANT("radiant", 0.78f, 0.36f, 0.43f),

    /** A crisp but shallow accent shimmer between Standard and Radiant. */
    GLIMMER("glimmer", 0.70f, 0.50f, 0.58f),

    /** The most graphic option: a deep accent field rising almost to the screen centre. */
    FLOOD("flood", 0.92f, 0.27f, 0.35f),

    /** A dense, low floor that is darker and more contained than Flood. */
    DEEP("deep", 0.86f, 0.40f, 0.56f),

    /** The faintest trace of colour, only at the very rim. */
    HINT("hint", 0.08f, 0.80f, 0.86f),

    /** Between Soft and Standard. */
    GENTLE("gentle", 0.34f, 0.58f, 0.66f),

    /** Fuller than Bold, without reaching as high as Radiant. */
    RICH("rich", 0.70f, 0.42f, 0.48f),

    /** All the colour there is, rising past the centre of the screen. */
    BLAZE("blaze", 0.96f, 0.22f, 0.28f),

    /** A thin, strong band of colour low on the screen, like light on the horizon. */
    HORIZON("horizon", 0.64f, 0.70f, 0.80f),

    /** A faint wash that rises very high, as the tide comes in. */
    TIDE("tide", 0.40f, 0.30f, 0.22f),

    /** A bright glow kept low, like coals. */
    EMBER("ember", 0.82f, 0.62f, 0.70f);

    val isVisible: Boolean get() = this != OFF

    companion object {
        val DEFAULT = OFF

        /** Where the mask always ends - the very bottom of the screen, for every style. */
        const val MASK_END = 0.99f

        /**
         * Unknown values resolve to [DEFAULT] rather than to something visible: a value can arrive
         * from an imported backup or a newer build on the other device, and inventing a strong
         * treatment on a face the user never chose it for is the worse failure.
         */
        fun fromPreference(value: String?): AccentFloorStyle =
                entries.firstOrNull { it.preferenceValue == value?.trim()?.lowercase() } ?: DEFAULT
    }
}
