package com.svartifoss.snfell.common.glass

/** The two kinds of glass a control can be made of. */
enum class GlassStyle(internal val recipe: GlassRecipe) {
    /** Shows the cover through it, bent where the glass curves down to its edge. */
    CLEAR(GlassRecipe(
            soften = .9f, thinnest = .56f, bevel = 11f, bend = 20f, split = .10f, zoom = 1.10f,
            vivid = 1.45f, rim = .95f)),

    /** Lets the colours through and little else, for whoever wants less to be seen behind it. */
    FROSTED(GlassRecipe(
            soften = 6f, thinnest = .86f, bevel = 11f, bend = 6f, split = 0f, zoom = 1f,
            vivid = 1.2f, rim = .75f))
}

/**
 * The colour of the glass. Both take the colour the layout is in: the light one is always light
 * enough for dark icons and the dark one always dark enough for white icons, so the person chooses
 * one of them and never gets an icon that cannot be read.
 */
enum class GlassTone {
    LIGHT,
    DARK,

    /** Light, with the pause button dark. Only the playback buttons have the two together. */
    BOTH
}

/**
 * What `wear_transport_style` and `screen_buttons_bg_style` ask for when their value is a glass.
 * Every other value of the two is an opaque look.
 */
enum class GlassLook(val value: String, val style: GlassStyle, val tone: GlassTone) {
    CLEAR("clear_glass", GlassStyle.CLEAR, GlassTone.BOTH),
    CLEAR_LIGHT("clear_glass_light", GlassStyle.CLEAR, GlassTone.LIGHT),
    CLEAR_DARK("clear_glass_dark", GlassStyle.CLEAR, GlassTone.DARK),
    FROSTED("frosted_glass", GlassStyle.FROSTED, GlassTone.BOTH),
    FROSTED_LIGHT("frosted_glass_light", GlassStyle.FROSTED, GlassTone.LIGHT),
    FROSTED_DARK("frosted_glass_dark", GlassStyle.FROSTED, GlassTone.DARK);

    companion object {
        fun of(value: String?): GlassLook? = entries.firstOrNull { it.value == value }
    }
}

/**
 * How a kind of glass is made. Lengths are in dp. The numbers come from the video this look was
 * asked for with, measured frame by frame, and from drawing it over light, dark and busy covers.
 */
internal class GlassRecipe(
        /** How much the picture behind it is softened. */
        val soften: Float,
        /** The least part of the piece's own colour that lies over the picture. */
        val thinnest: Float,
        /** How far from its edge the glass starts to curve. */
        val bevel: Float,
        /** How far the picture is pulled in at the very edge. */
        val bend: Float,
        /** How much further blue is bent than red, as a part of [bend]. */
        val split: Float,
        /** How much the piece enlarges what is behind it. */
        val zoom: Float,
        /** How much stronger the colours behind it are. */
        val vivid: Float,
        /** How bright the line of light along the edge is. */
        val rim: Float
) {
    companion object {
        /** The most of its own colour a piece may have. */
        const val THICKEST = .92f

        /** What is added to [thinnest] over a black picture, where there is nothing to see. */
        const val OVER_BLACK = .30f

        /** The contrast an icon must have with the glass under it. The guideline asks for 3. */
        const val ICON_CONTRAST = 3.6f

        /** The width of the line of light. */
        const val RIM_WIDTH = 1.1f

        const val SHINE = .17f
        const val SHADOW = .26f
        const val SHADOW_DROP = 1.5f
        const val SHADOW_REACH = 6.4f
    }
}
