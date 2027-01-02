package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.Legibility

/**
 * The colours the quick panel's glyphs and text are read against, shared by the watch and the
 * phone's miniature so both make the same legibility call.
 *
 * The panel draws over a full-screen overlay backdrop, and most of its row styles are translucent
 * capsules on top of it - so what is behind a glyph is the capsule *composited over* the backdrop,
 * not either one alone. A style's ink was chosen for the backdrop its author had in mind (dark,
 * usually), which is right until the backdrop is one of the light ones - Spotlight, a pale
 * album's Gradient - and a white glyph on a near-clear capsule lands on a light field.
 */
object QuickPanelInk {

    private const val BLACK = 0xFF000000.toInt()

    /**
     * Representative colour of the surface the quick panel's free-floating title/artist text - and
     * every translucent capsule - sits on: the backdrop at the panel's centre. For gradients, the
     * tone that reaches the middle, where the text is; see each case. Moved here from the watch's
     * `MainActivity.quickPanelBackdropColor` so the miniature can ask the same question.
     */
    fun backdropCentreTone(
            backdrop: OverlayBackdrop,
            accent: Int,
            secondary: Int,
            tertiary: Int
    ): Int = when (backdrop) {
        OverlayBackdrop.ACRYLIC, OverlayBackdrop.SOLID_ALBUM ->
            PaletteTransforms.tonalSurface(
                    accent, .22f, PaletteTransforms.FACE_MIN_SAT, PaletteTransforms.FACE_MAX_SAT)
        OverlayBackdrop.GRADIENT -> PaletteTransforms.tonalSurface(accent, .42f)
        OverlayBackdrop.DUOTONE -> PaletteTransforms.tonalSurface(accent, .30f)
        OverlayBackdrop.PRISM -> PaletteTransforms.tonalSurface(accent, .42f)
        OverlayBackdrop.SOLID_SECONDARY -> PaletteTransforms.tonalSurface(
                secondary, .24f)
        OverlayBackdrop.SOLID_TERTIARY -> PaletteTransforms.tonalSurface(
                tertiary, .24f)
        OverlayBackdrop.MESH, OverlayBackdrop.AURORA, OverlayBackdrop.SPLIT,
        OverlayBackdrop.BANDS -> PaletteTransforms.tonalSurface(accent, .34f)
        OverlayBackdrop.SPOTLIGHT -> PaletteTransforms.tonalSurface(accent, .62f)
        OverlayBackdrop.VIGNETTE -> PaletteTransforms.tonalSurface(accent, .24f)
        OverlayBackdrop.HALO -> PaletteTransforms.tonalSurface(accent, .34f)
        OverlayBackdrop.MIDNIGHT, OverlayBackdrop.SMOKE -> BLACK
        OverlayBackdrop.SUNRISE -> 0xFFFF8B70.toInt()
        OverlayBackdrop.DEEP_OCEAN -> 0xFF075D73.toInt()
        OverlayBackdrop.NEBULA -> PaletteTransforms.tonalSurface(accent, .30f)
        OverlayBackdrop.EMBER -> 0xFFC44536.toInt()
        OverlayBackdrop.TIDELINE -> 0xFF07516A.toInt()
        OverlayBackdrop.BIOLUMINESCENCE -> 0xFF0A6A62.toInt()
        OverlayBackdrop.IRIDESCENT -> 0xFF4A2F72.toInt()
        OverlayBackdrop.GRAPHITE, OverlayBackdrop.CINEMA -> BLACK
        OverlayBackdrop.ORBIT -> PaletteTransforms.tonalSurface(accent, .24f)
        // The accent band starts below the title and is still below the centre of the panel.
        OverlayBackdrop.HORIZON -> OverlayBackdrop.HORIZON_BASE_COLOR
        OverlayBackdrop.INK_WASH -> PaletteTransforms.tonalSurface(accent, .22f)
        OverlayBackdrop.BLOSSOM -> 0xFF542047.toInt()
        OverlayBackdrop.FJORD -> 0xFF0A5960.toInt()
        // Carried over from the player catalogue. Each is the tone the *centre* of the panel
        // actually lands on, which is what this contrast decision needs: Rose's bloom sits low
        // and right, so the centre is on its plum base, and Monolith's slab is on the left.
        OverlayBackdrop.DUSK -> PaletteTransforms.tonalSurface(tertiary, .17f)
        OverlayBackdrop.ICE -> 0xFF1B4A78.toInt()
        OverlayBackdrop.ROSE -> 0xFF1B0810.toInt()
        OverlayBackdrop.PAPER -> 0xFF241F17.toInt()
        OverlayBackdrop.MONOLITH -> 0xFF060608.toInt()
        // Lantern's lamp and Noir's well both sit under the centred text, so those are the
        // tones the text is actually read against; Mirage and Bloom keep their glows at the
        // edges by design, which leaves their dark base in the middle.
        OverlayBackdrop.LANTERN -> PaletteTransforms.tonalSurface(tertiary, .12f)
        OverlayBackdrop.NOIR -> 0xFF141414.toInt()
        OverlayBackdrop.VELVET -> 0xFF120B16.toInt()
        OverlayBackdrop.MIRAGE -> 0xFF0A0A0E.toInt()
        OverlayBackdrop.BLOOM -> 0xFF0B0B0F.toInt()
        // Cloud's third cloud and Liquid's middle pool both sit near the centre, so those are
        // album tones; Nocturne's glow is high and right and Tidal's middle wave crosses the
        // centre but is a stroke rather than a field, so both leave their dark base there.
        OverlayBackdrop.CLOUD -> PaletteTransforms.tonalSurface(tertiary, .30f)
        OverlayBackdrop.LIQUID -> PaletteTransforms.tonalSurface(secondary, .42f)
        OverlayBackdrop.NOCTURNE -> 0xFF070B25.toInt()
        OverlayBackdrop.TIDAL -> 0xFF08080B.toInt()
        // Corona and Crescent keep their colour at the rim by design, so the centre - where
        // this text sits - is their dark field. Vinyl's glow does reach it.
        OverlayBackdrop.VINYL -> PaletteTransforms.tonalSurface(accent, .28f)
        OverlayBackdrop.CORONA -> 0xFF08080B.toInt()
        OverlayBackdrop.CRESCENT -> 0xFF07070A.toInt()
        OverlayBackdrop.GRID -> PaletteTransforms.tonalSurface(tertiary, .10f)
        // The pale veil is the surface here, not the hairline rim.
        OverlayBackdrop.GLASS_VEIL -> 0xFF3A3A3A.toInt()
        // Material's container and Poster's cleared middle both put an album tone under the
        // centred text; Studio's light has fallen off by the middle and Spectrum's band there
        // is its darker second stop.
        OverlayBackdrop.MATERIAL -> PaletteTransforms.tonalSurface(accent, .26f)
        OverlayBackdrop.POSTER -> PaletteTransforms.tonalSurface(accent, .22f)
        OverlayBackdrop.STUDIO -> PaletteTransforms.tonalSurface(secondary, .16f)
        OverlayBackdrop.SPECTRUM -> PaletteTransforms.tonalSurface(tertiary, .14f)
        // The centre of the Expressive wash, where this text sits, is well inside the vignette
        // and reads as a dark album tone rather than as black.
        OverlayBackdrop.EXPRESSIVE, OverlayBackdrop.EXPRESSIVE_NO_BLUR ->
            PaletteTransforms.tonalSurface(accent, .30f, .30f, .90f)
        // Black, like the other translucent panes: this is the colour blended *behind* the
        // backdrop, and tinting it would double up with the pane's own album tint.
        OverlayBackdrop.LIQUID_GLASS,
        OverlayBackdrop.TRANSPARENT, OverlayBackdrop.GLASS,
        OverlayBackdrop.SOLID_BLACK, OverlayBackdrop.FOLLOW_STYLE ->
            BLACK
        // Dark bases with only thin lines/dots over them, like Graphite/Cinema above.
        OverlayBackdrop.DOT_MATRIX, OverlayBackdrop.SCANLINES,
        OverlayBackdrop.RADAR, OverlayBackdrop.CONTOUR -> BLACK
        // No single colour is "the" facet under the text - it depends on the grid cell the
        // centre happens to land in. The middle of the tone band the facets are drawn from is
        // the honest answer for a contrast decision, which does not need to be exact.
        OverlayBackdrop.FACETED -> PaletteTransforms.tonalSurface(accent, .22f)
        OverlayBackdrop.HALFTONE, OverlayBackdrop.PINSTRIPE, OverlayBackdrop.HONEYCOMB,
        OverlayBackdrop.CHECKER, OverlayBackdrop.EQUALIZER, OverlayBackdrop.SUNBURST,
        OverlayBackdrop.GROOVES, OverlayBackdrop.BRICKS, OverlayBackdrop.STAINED_GLASS,
        OverlayBackdrop.RIPPLES, OverlayBackdrop.SAND, OverlayBackdrop.WAX, OverlayBackdrop.LEATHER,
        OverlayBackdrop.CONCRETE, OverlayBackdrop.PAVEMENT, OverlayBackdrop.LED_WALL, OverlayBackdrop.SPEAKER_CLOTH,
        OverlayBackdrop.PIPES -> OverlayBackdropTextures.centreTone(backdrop, accent)
    }

    /**
     * [legible], for an ink that writes the row's words as well as its icon. An ink with a hue (the
     * accent of Neon, Terminal's green) has to read as small text there, 4.5:1. It was held to an
     * icon's 3:1, which is where an accent on a pale panel stopped: dark enough to make out the
     * icon, and too faint for the words beside it. White and black keep the icon's ratio, because
     * for them the answer is the other one, and a style would change ink on a mid-tone it reads on.
     */
    fun label(ink: Int, fill: Int, under: Int): Int =
            legible(ink, fill, under, if (isNeutral(ink)) Legibility.GLYPH else Legibility.TEXT)

    private fun isNeutral(ink: Int): Boolean =
            (ink shr 16 and 0xFF) == (ink and 0xFF) && (ink shr 8 and 0xFF) == (ink and 0xFF)

    /**
     * [ink] kept legible on a capsule of [fill] (any alpha, 0 for none) drawn over [under], keeping
     * its hue and chroma - unchanged when it already reads there ([Legibility.on]). Glyph contrast
     * by default (WCAG 3:1, icons and large labels). White and black have no hue to keep, so one
     * gives way to the other instead of stopping at the first grey that can be made out.
     */
    fun legible(ink: Int, fill: Int, under: Int, minRatio: Double = Legibility.GLYPH): Int {
        val behind = Legibility.composite(fill, under or BLACK)
        return if (isNeutral(ink) && !Legibility.meets(ink or BLACK, behind, minRatio)) Legibility.ink(behind)
                else Legibility.on(ink, behind, minRatio)
    }
}
