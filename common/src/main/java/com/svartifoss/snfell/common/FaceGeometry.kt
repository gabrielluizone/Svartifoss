package com.svartifoss.snfell.common

/**
 * The numbers a face's composition is built from, shared by the Wear renderer and the phone's
 * miniature.
 *
 * These existed twice - once in each face and once in `WatchPreviewView` - because `mobile` cannot
 * depend on `wear`, and the standing rule was to keep the copies in step by hand. That rule was
 * never the only option: `common` is a dependency of *both* modules, so a number both sides need
 * can simply live here and stop being two numbers. What actually cannot be shared is the drawing -
 * Compose on one side, `Canvas` on the other - and none of that is in this file.
 *
 * Everything here is a fraction of the screen, a proportion, or a count. Nothing is a `Dp` or a
 * `Color`: `common` has no Compose dependency, and a raw value keeps each renderer free to apply
 * it in its own units - which is also why the sizes below are plain "in dp" floats rather than
 * typed ones.
 *
 * A face's own private constants stay in that face when only it uses them. This is for the ones
 * the preview has to reproduce.
 */
object FaceGeometry {

    /** The original View-based player. Its typography is still a face contract even though the
     *  layout itself is inflated from XML, so the phone miniature must not invent a second scale. */
    object Classic {
        const val TITLE_MAX_SP = 46f
        const val TITLE_MIN_SP = 25f
        const val ARTIST_MAX_SP = 16f
        const val ARTIST_MIN_SP = WatchTextSize.MIN_SP
        const val ARTIST_MAX_LINES = 2
        /** Classic's ImageView is 1.1× the artist text size before the user's icon scale. */
        const val SOURCE_ICON_SIZE_ARTIST_FACTOR = 1.1f
        /** Its sibling margin stays relative to the text, not to the scaled icon. */
        const val SOURCE_ICON_END_MARGIN_ARTIST_FACTOR = .28f
        const val CLOCK_SP = 15f
        /** Layout top rather than a Canvas baseline: every awake player clock starts here. */
        const val CLOCK_TOP_PADDING_DP = 5f
        const val TRACK_TIME_SP = 13f

        /** The strip the artist, title and time sit on, measured for the ink they are drawn in. */
        const val TEXT_BAND_LEFT = .10f
        const val TEXT_BAND_RIGHT = .90f
        const val TEXT_BAND_TOP = .32f
        const val TEXT_BAND_BOTTOM = .70f

        /** `BoxInsetLayout.FACTOR`: the inset on each boxed edge of a round display. */
        const val ROUND_BOX_INSET_FRACTION = .146447f

        /** `music_screen_text_margin` on a rectangular display (the round resource is zero). */
        const val SQUARE_TEXT_MARGIN_DP = 30f
    }

    /**
     * The 2017 original, reproduced: matejdro's WearMusicCenter, which this app is a fork of.
     *
     * It is a *View* face rather than a Compose one, and that is the whole reason it can exist at
     * all. Its four quadrant hint icons are the element that made the original screen readable at
     * a glance, and they live in the host's [FourWayTouchLayout] - which `applyScreenThemeNow`
     * forces `GONE` for every Compose face. Rebuilt in Compose this face would have lost the one
     * thing it is here to preserve, so it shares Classic's View presentation and overrides only
     * the geometry of the text block.
     *
     * That geometry is the single compositional difference from [Classic], and it is not
     * expressible as a preference: the original stacked artist over title in two *proportional
     * bands* filling the whole screen, each autosizing to fill its own band, where Classic centres
     * a wrap-content block at fixed sizes. Everything else the original did - white text, no
     * progress, no mini buttons, the evenly darkened cover - is a setting, and ships as this
     * face's per-face defaults instead of being welded in here.
     */
    object Matejdro {
        /** `layout_weight` on the artist band: the upper third of the text area. */
        const val ARTIST_BAND_WEIGHT = 1f

        /** `layout_weight` on the title band: the lower two thirds. The title is the subject. */
        const val TITLE_BAND_WEIGHT = 2f

        /** Fraction of the text area the artist band occupies, derived from the two weights so a
         *  renderer that thinks in fractions cannot disagree with one that thinks in weights. */
        const val ARTIST_BAND_FRACTION =
                ARTIST_BAND_WEIGHT / (ARTIST_BAND_WEIGHT + TITLE_BAND_WEIGHT)

        /** Fraction of the text area the title band occupies. */
        const val TITLE_BAND_FRACTION = 1f - ARTIST_BAND_FRACTION

        /**
         * Upper bound for a title's wrapping search on the band face.
         *
         * This is intentionally a generous ceiling, not a promise that every title gets this
         * many lines. The weighted title band and the autosize floor remain the real constraints;
         * the ceiling only prevents the Classic XML default (`maxLines=2`) from truncating a long
         * Matejdro title before that band can decide whether three, four, or more lines fit.
         */
        const val TITLE_MAX_LINES = 20

        /**
         * The platform's own `autoSizeTextType="uniform"` bounds, which is what the original
         * declared: it set neither `autoSizeMinTextSize` nor `autoSizeMaxTextSize`, so both lines
         * were free to grow to whatever their band could hold. Quoted explicitly rather than left
         * implicit because the phone miniature has no TextView to inherit them from, and a
         * miniature that invents its own ceiling stops being a preview of this face.
         */
        const val AUTOSIZE_MIN_SP = 12f
        const val AUTOSIZE_MAX_SP = 112f
        const val AUTOSIZE_STEP_SP = 1f

        /**
         * The text area is [Classic]'s, and deliberately carries no margin of its own.
         *
         * This was got wrong first time, from reading `values/dimens.xml` alone: the original's
         * `music_screen_text_margin` is 30dp there but **0dp** in `values-round`, so on a round
         * watch it laid its bands out inside the `BoxInsetLayout` inset and nothing else. Forcing
         * 30dp on every display *added* that margin on top of the ~14.6% inset, which is what made
         * every line visibly smaller than the face it reproduces. There is no third value to
         * declare here: the block is the same block, so it uses [Classic.ROUND_BOX_INSET_FRACTION]
         * and [Classic.SQUARE_TEXT_MARGIN_DP] like Classic does, and only the *division* of that
         * area into bands belongs to this face.
         */

        /**
         * The original set `textStyle="bold"` on its title and **nothing** on its artist, so the
         * two lines differ in weight as well as size - which is a large part of what the screen
         * reads like. This app's Classic layout hardcodes bold on both, and its identity weight
         * (400) is defined as "keep what the face designed", so the face has to state its design
         * rather than inherit Classic's. The user's own weight control still overrides it.
         */
        const val ARTIST_DESIGNED_BOLD = false

        /**
         * `android:alpha` on the original's full-screen album art ImageView.
         *
         * Reproduced as a darkening layer rather than by fading the bitmap: this app composites the
         * cover through the background stack, where the equivalent of art at a third brightness is
         * an even black filter at two thirds. [DIM_STRENGTH_PERCENT] carries that conversion.
         */
        const val COVER_ALPHA = .333f

        /**
         * `album_art_dim_strength` reproducing [COVER_ALPHA] through `FULL_FILTER`.
         *
         * That style paints black at `.55 * intensity`, and the alpha which leaves the artwork at
         * [COVER_ALPHA] is `1 - COVER_ALPHA`, so the intensity is `(1 - .333) / .55` ≈ 1.21. Stored
         * as the percent the preference actually holds; a default only, adjustable like any other.
         */
        const val DIM_STRENGTH_PERCENT = 121
    }

    /** The full-bleed cover rail. Every text anchor derives from these rather than being tuned
     *  separately, so moving or resizing the cover keeps the artist and title attached to it. */
    object Carousel {
        const val CARD_FRACTION = .52f
        const val RAIL_CENTER = .475f
        const val ARTIST_ROW_FRACTION = .075f
        const val CARD_TOP = RAIL_CENTER - CARD_FRACTION / 2f
        const val CARD_BOTTOM = RAIL_CENTER + CARD_FRACTION / 2f
        const val ARTIST_TOP = CARD_TOP - ARTIST_ROW_FRACTION
        const val TITLE_TOP = CARD_BOTTOM + .014f
        /** The title and its line, at 100%, and the most lines the band under the rail can hold. */
        const val TITLE_SP = 14f
        const val TITLE_LINE_HEIGHT_DP = 16f
        const val MAX_TITLE_LINES = 3
        const val NEAR_SHADE = .46f
        const val FAR_SHADE = .68f

        const val ARTIST_SP = WatchTextSize.MIN_SP
        /** The playing app's mark beside the artist line, in dp. */
        const val SOURCE_ICON_SIZE_DP = 12f

        /** The uppercase rail text is letterspaced; the ambient variant keeps the same tracking. */
        const val TITLE_TRACKING_SP = 0.12f

        /**
         * The always-on variant: one card, no neighbours, and the text moved below it.
         *
         * Its own numbers rather than the awake ones. With the rail gone the single card is free
         * to sit where one cover reads best instead of where the middle of five did, and the text
         * drops to the foot of the screen it no longer has to share.
         */
        object Ambient {
            const val CARD_FRACTION = .5f
            /** How far above centre the lone card sits, leaving the text the lower third. */
            const val CARD_RISE_FRACTION = .07f
            const val CARD_CORNER_DP = 12f
            const val TEXT_BOTTOM_FRACTION = .16f

            /** How far both lines stand from the sides. The lower one decides it: a long name ran
             *  out of the glass at both ends. */
            val TEXT_INSET_FRACTION = RoundScreenText.sideInsetFor(
                    1f - TEXT_BOTTOM_FRACTION, 1f - TEXT_BOTTOM_FRACTION)
            const val TITLE_SP = 13f
            const val TITLE_ALPHA = .82f
            const val ARTIST_SP = 10f
            const val ARTIST_ALPHA = .48f
        }
    }

    /**
     * The metadata blocks of the curated player faces, as the two renderers both need them.
     *
     * These faces have no geometry object of their own - their sizes are literals at each draw
     * site, mirrored by hand in `WatchPreviewView` - and that was tolerable while nothing had to
     * reason about *where a block sits* rather than merely what is in it. The placement controls
     * changed that: keeping a moved block inside a round screen means measuring the chord at the
     * block's real depth, so the depth and the element heights stop being drawing details and
     * become shared inputs. Only the values that feed `blockLineInsets` live here; the fonts,
     * colours and spacings each face composes with stay at their draw sites.
     *
     * `*_TOP_FRACTION` / `*_BOTTOM_FRACTION` are the face's own designed distance from that edge
     * to the near edge of its block. The `*_DP` heights are what each element occupies in the
     * stack, in draw order, with the gap above an element folded into it - a gap and a taller
     * element bind the chord identically (see `RoundScreenText.lineSideInsets`).
     */
    object CuratedText {
        /** Its title has one line, so it takes the width the glass has there. */
        const val VINYL_WIDTH_FRACTION = .74f
        const val POSTER_WIDTH_FRACTION = .72f
        const val STUDIO_WIDTH_FRACTION = .72f
        const val HALO_WIDTH_FRACTION = .66f
        const val ECLIPSE_WIDTH_FRACTION = .64f
        const val SPECTRUM_WIDTH_FRACTION = .68f
        const val AURORA_CARD_WIDTH_FRACTION = .70f
        const val AMBIENT_CENTRED_WIDTH_FRACTION = .72f

        /** The centred always-on block with a title of two lines, from its top to its bottom. */
        private const val AMBIENT_CENTRED_HEIGHT_FRACTION = .285f

        /**
         * How wide the centred always-on block may be. A line of the designed width is wider than
         * the ring the same layouts draw around it, so a long title ran through both sides of it.
         */
        fun ambientCentredWidth(insideRing: Boolean): Float =
                if (!insideRing) AMBIENT_CENTRED_WIDTH_FRACTION
                else minOf(AMBIENT_CENTRED_WIDTH_FRACTION, AmbientGeometry.widthInsideRing(
                        .5f - AMBIENT_CENTRED_HEIGHT_FRACTION / 2f,
                        .5f + AMBIENT_CENTRED_HEIGHT_FRACTION / 2f))

        const val AMBIENT_TOP_WIDTH_FRACTION = .62f

        /**
         * The track time of the layouts that keep it plain white under their subject: its size, and
         * how far below the middle of the screen each one centres it (`TitleBand.footerOffset`
         * lifts it clear of the shared chrome).
         */
        const val FOOTER_TIME_SP = 13f
        const val VINYL_TIME_OFFSET = .30f
        const val HALO_TIME_OFFSET = .30f
        const val AURORA_TIME_OFFSET = .39f
        const val ECLIPSE_TIME_OFFSET = .31f
        const val SPECTRUM_TIME_OFFSET = .31f

        /** The same under the transport row of Expressive and Material, which
         *  `TitleBand.transportTimeOffsetDp` places. */
        const val TRANSPORT_TIME_SP = 11f

        /**
         * The caption these layouts set their artist in, and Poster and Studio their track time: the
         * smallest text the watch draws. It was 8sp, 9sp on Spectrum.
         *
         * Each layout spaces its own capitals, in em so the spacing follows the size. The spacing
         * was wider in proportion at 8sp; it came down as the letters went up, so a name takes about
         * 15% more room than it did instead of 25%.
         */
        const val CAPTION_SP = WatchTextSize.MIN_SP
        /** A tenth over the size. Poster's title keeps its second line on a 192dp watch only up to
         *  here (`TitleBandTest`). */
        const val CAPTION_LINE_SP = 11f
        const val VINYL_ARTIST_TRACKING_EM = .16f
        const val POSTER_ARTIST_TRACKING_EM = .12f
        const val STUDIO_ARTIST_TRACKING_EM = .10f
        const val HALO_ARTIST_TRACKING_EM = .04f
        const val ECLIPSE_ARTIST_TRACKING_EM = .20f
        const val SPECTRUM_ARTIST_TRACKING_EM = .035f
        const val AURORA_ARTIST_TRACKING_EM = .15f
        const val POSTER_TIME_TRACKING_EM = .12f
        /** Tighter than Poster's, so the time still fits between the sides of the progress orb. */
        const val STUDIO_TIME_TRACKING_EM = .02f

        /** How wide the subject in the middle is, which the text above it has to stop at. */
        const val VINYL_DISC_FRACTION = .46f
        const val HALO_COVER_FRACTION = .43f
        const val ECLIPSE_CORE_FRACTION = .29f

        /** How far from the middle that text may reach: short of the glass, and on Eclipse short of
         *  the arc its progress runs along. */
        const val HUNG_REACH = .48f
        const val ECLIPSE_ARC_REACH = .415f

        /** Where the card of Aurora and the bars of Spectrum end. */
        const val AURORA_CARD_BOTTOM = .75f
        const val SPECTRUM_FIELD_BOTTOM = .72f

        /** Artist row above the title, hung from the top of the screen. */
        const val VINYL_TOP_FRACTION = .14f
        const val VINYL_TITLE_SP = WatchTextSize.MIN_TITLE_SP
        const val VINYL_TITLE_LINE_SP = 14f
        const val VINYL_ARTIST_ROW_DP = 11f
        const val VINYL_TITLE_ROW_DP = 16f

        /** Poster and Studio centre one title-anchored block; both are 72% of the screen wide. */
        const val POSTER_TITLE_LINE_DP = 24f
        const val POSTER_ARTIST_ROW_DP = 17f
        const val STUDIO_TITLE_LINE_DP = 17f
        const val STUDIO_ARTIST_ROW_DP = 16f

        const val HALO_TOP_FRACTION = .145f
        const val HALO_TITLE_LINE_DP = 16f
        /** The tonal pill adds 2dp of padding above and below its line, plus a 3dp gap. */
        const val HALO_ARTIST_ROW_DP = 18f

        const val ECLIPSE_TOP_FRACTION = .15f
        const val ECLIPSE_TITLE_LINE_DP = 15f
        const val ECLIPSE_ARTIST_ROW_DP = 14f

        const val SPECTRUM_TOP_FRACTION = .15f
        const val SPECTRUM_TITLE_LINE_DP = 14f
        const val SPECTRUM_ARTIST_ROW_DP = 13f

        const val MATERIAL_TOP_FRACTION = .17f
        const val MATERIAL_TITLE_LINE_DP = 21f
        const val MATERIAL_ARTIST_ROW_DP = 15f

        /** Depth grounds its block like Immersive, a little higher off the floor. */
        const val DEPTH_BOTTOM_FRACTION = .15f
        const val DEPTH_TITLE_LINE_DP = 18f
        const val DEPTH_ARTIST_ROW_DP = 16f

        /** Aurora leads with the artist, in a block centred inside its card. */
        const val AURORA_ARTIST_ROW_DP = 11f
        const val AURORA_TITLE_LINE_DP = 23f
    }

    /** The session as a messaging thread. */
    object Chat {
        /**
         * Was .62 - the largest center-tap region outside Frame's opaque card - and large enough
         * to reach into the diagonal quadrant taps' apex near the vertical center line, stealing
         * the left/right quadrant gestures that live right beside it. The bubbles aren't clickable
         * so the region still needs to be generous, just not more so than a face with real
         * interactive content (the hosted action row) needs.
         */
        const val CENTER_REGION_FRACTION = .52f

        const val INCOMING_LIGHTNESS = .17f
        const val OUTGOING_LIGHTNESS = .32f

        const val SIDE_PADDING_FRACTION = .09f
        const val TOP_PADDING_FRACTION = .085f
        const val BOTTOM_PADDING_FRACTION = .05f

        const val DAY_CHIP_TEXT_SP = 11f
        const val DAY_CHIP_HORIZONTAL_PADDING_DP = 12f
        const val DAY_CHIP_VERTICAL_PADDING_DP = 4f
        const val DAY_CHIP_ALPHA = .85f
        const val DAY_CHIP_TEXT_ALPHA = .75f
        const val DAY_TO_MESSAGE_GAP_DP = 6f

        const val CURRENT_BUBBLE_TITLE_SP = 15f
        const val CURRENT_BUBBLE_ARTIST_SP = 12f
        const val CURRENT_BUBBLE_MAX_WIDTH_DP = 210f
        const val CURRENT_BUBBLE_HORIZONTAL_PADDING_DP = 11f
        const val CURRENT_BUBBLE_VERTICAL_PADDING_DP = 6f
        const val CURRENT_TO_VOICE_GAP_DP = 4f

        const val BUBBLE_CORNER_DP = 18f
        const val BUBBLE_TAIL_CORNER_DP = 6f
        const val VOICE_BUBBLE_HEIGHT_DP = 58f
        const val VOICE_BUBBLE_HORIZONTAL_PADDING_DP = 8f
        const val AVATAR_SIZE_DP = 34f
        const val AVATAR_TO_WAVE_GAP_DP = 8f
        const val WAVE_TO_GLYPH_GAP_DP = 7f
        const val WAVE_HEIGHT_DP = 18f
        /** The one bar at the playhead breathes while playback is active. */
        const val WAVE_PLAYHEAD_PULSE_MIN_SCALE = .82f
        const val WAVE_PLAYHEAD_PULSE_HALF_CYCLE_MS = 620
        const val PLAY_GLYPH_SIZE_DP = 31f
        /** The square the mark is drawn in, which it fills about 60% of. */
        const val PLAY_GLYPH_ICON_DP = 22f

        const val TIME_TOP_PADDING_DP = 3f
        /** On a round screen of 192 dp the glass already narrows here: at 4 the second tick was cut. */
        const val TIME_END_PADDING_DP = 12f
        const val TIME_TO_TICKS_GAP_DP = 4f
        const val TIME_TEXT_SP = 10f
        const val TICK_WIDTH_DP = 13f
        const val TICK_HEIGHT_DP = 8f
        const val VOICE_TO_ACTION_GAP_DP = 5f

        const val ACTION_DIAMETER_FRACTION = .215f
        const val ACTION_GAP_FRACTION = .05f
        const val ACTION_MIN_DIAMETER_DP = 32f
        const val ACTION_MIN_DESIGNED_DIAMETER_DP = 38f
        const val ACTION_MAX_DESIGNED_DIAMETER_DP = 50f
        const val ACTION_GLYPH_FRACTION = .48f

        /**
         * The voice note's waveform.
         *
         * A fixed shape rather than real amplitudes: the bubble is a *representation* of a voice
         * message, and sampling the audio to draw it would be a decoding job for decoration.
         */
        val WAVE_PATTERN: List<Float> = listOf(
                .30f, .55f, .80f, .45f, 1f, .65f, .35f, .75f, .50f, .90f,
                .40f, .70f, .25f, .60f, .85f, .45f, .30f, .55f
        )

        /**
         * The always-on variant: the thread reduced to one outlined bubble.
         *
         * The history bubbles are dropped rather than outlined - on an always-on screen they are
         * stale by definition - so the one that remains is centred and carries its own padding and
         * type sizes instead of the thread's bottom-anchored ones.
         */
        object Ambient {
            const val SIDE_PADDING_FRACTION = .14f
            const val BUBBLE_MAX_WIDTH_DP = 190f
            const val BUBBLE_CORNER_DP = 12f
            const val BUBBLE_TAIL_CORNER_DP = 3f
            const val BUBBLE_BORDER_DP = 1f
            const val BUBBLE_HORIZONTAL_PADDING_DP = 10f
            const val BUBBLE_VERTICAL_PADDING_DP = 6f
            const val TITLE_SP = 13f
            const val ARTIST_SP = 11f
            const val ARTIST_ALPHA = .7f
        }
    }

    /** Full-bleed cover with the text block grounded over its lower scrim. */
    object Immersive {
        const val SIDE_PADDING_FRACTION = .10f

        /**
         * How far the block's last line stops short of the bottom edge.
         *
         * The face is the cover plus one grounded block, so this number *is* the composition: too
         * much of it and the text floats in the middle of the picture with an empty band beneath
         * it, which is what .13 produced. It sits close to the clock's own inset at the top so the
         * two read as a matched pair of margins rather than as text that stopped early.
         *
         * SIDE_PADDING_FRACTION is a minimum margin, not a guaranteed text width at this depth.
         * The watch measures each visible row (including the source icon) and fits its full band
         * to the circle. Hiding track time lowers the artist to this bottom edge, where a fixed
         * 80%-wide row would put the streaming icon outside the glass.
         */
        const val BOTTOM_PADDING_FRACTION = .085f

        const val TITLE_SP = 17f
        const val TITLE_LINE_HEIGHT_SP = 19f

        const val ARTIST_TOP_PADDING_DP = 4f
        const val ARTIST_SP = 13f
        const val ARTIST_LINE_HEIGHT_SP = 15f
        const val SOURCE_ICON_SIZE_DP = 15f

        const val TRACK_TIME_TOP_PADDING_DP = 5f
        const val TRACK_TIME_SP = 11f
        const val TRACK_TIME_LINE_HEIGHT_SP = 12f
    }

    /**
     * The Artist face: the performer's own picture, their name, then the track.
     *
     * Deliberately a near-sibling of [Immersive] - full-bleed artwork with a grounded text block -
     * rather than a new set of proportions, because the difference between the two faces is which
     * line is the subject, not how the screen is divided. What changes here is the hierarchy: the
     * artist runs at title size with the source glyph in front of it, and the track sits below at
     * what would elsewhere be the artist's size.
     */
    object Artist {
        const val SIDE_PADDING_FRACTION = .11f
        const val EDGE_PADDING_FRACTION = .13f

        /** The performer's name, and the largest type on the face. */
        const val NAME_SP = 18f
        const val NAME_LINE_HEIGHT_SP = 20f

        /**
         * The centred square that takes play/pause taps, as a fraction of the screen.
         *
         * Deliberately a fraction and never the whole screen: this region *consumes* touches, so a
         * full-screen one silently disables the quadrant taps, the configured swipes and the
         * mini-button row that sit under the face. Sized to stop clear of the bottom band the
         * buttons occupy and of the four edges the gestures need.
         */
        const val CENTER_REGION_FRACTION = 0.58f

        /** The mark in front of the name. Sized to the cap height of [NAME_SP] rather than to the
         *  line box, so it reads as part of the name rather than as a button beside it. */
        const val SOURCE_ICON_SIZE_DP = 14f
        const val SOURCE_ICON_GAP_DP = 5f

        /** The track, one step down and directly beneath the name. */
        const val TRACK_TOP_PADDING_DP = 3f
        const val TRACK_SP = 13f
        const val TRACK_LINE_HEIGHT_SP = 15f

        const val TRACK_TIME_TOP_PADDING_DP = 5f
        const val TRACK_TIME_SP = 11f
        const val TRACK_TIME_LINE_HEIGHT_SP = 12f


        /** The always-on variant keeps the name and the track and drops the picture. */
        object Ambient {
            const val NAME_SP = 17f
            const val TRACK_SP = 12f
            const val NAME_ALPHA = .92f
            const val TRACK_ALPHA = .62f
        }
    }

    /** The notification-card layout: cover above, album-coloured panel below. */
    object Split {
        /** Where the cover stops and the panel starts. Two thirds: the artwork is the subject and
         *  the panel only has to hold two lines of text. */
        const val SEAM_FRACTION = .66f

        /** How much of the blurred artwork shows through the panel colour. Composited as artwork
         *  *over* an opaque panel, so the panel's luminance stays anchored to its own colour -
         *  which is the value the text colour is decided from. */
        const val PANEL_ART_ALPHA = .34f
        const val PANEL_LIGHTNESS = .40f

        /** The source mark's footprint on the seam. */
        const val BADGE_FRACTION = .21f

        /**
         * The always-on variant: the two-tone composition reduced to a hairline and the text.
         *
         * A filled half-screen band is the most expensive thing an AOD can draw, so the panel goes
         * and only the seam it created stays. The text then has the whole lower screen rather than
         * a coloured box, which is why these insets are the ambient block's own.
         */
        object Ambient {
            const val SEAM_INSET_FRACTION = .18f
            const val SEAM_ALPHA = .5f
            /** Where the text starts: just below the seam, as on the awake face. */
            const val TEXT_TOP_FRACTION = SEAM_FRACTION + .04f
            const val ARTIST_SP = 13f
            const val ARTIST_LINE_HEIGHT_SP = 16f
            const val ARTIST_ALPHA = .7f
            const val TITLE_SP = 16f
            const val TITLE_LINE_HEIGHT_SP = 20f

            /** What the title may shrink to before it is cut: the glass is narrow this far down. */
            const val TITLE_LEAST_SP = 13f

            /** How far each line stands from the sides of the screen, as a fraction of it. */
            class Lines(val artistInset: Float, val titleInset: Float)

            /**
             * Each line measured at its own depth on a round screen of [screenDp]. The block used
             * to have one side padding and room for a second line of the title, and at this height
             * the glass cut the start of the first and all of the second.
             */
            fun lines(screenDp: Float): Lines {
                val insets = RoundScreenText.lineSideInsets(
                        TEXT_TOP_FRACTION,
                        listOf(ARTIST_LINE_HEIGHT_SP / screenDp, TITLE_LINE_HEIGHT_SP / screenDp))
                return Lines(insets[0], insets[1])
            }
        }
    }

    /** The minimal face: a small cover disc and one centred sentence. */
    object Note {
        const val COVER_FRACTION = .21f

        /**
         * How close to the glass a *moved* Note block is allowed to sit, as a screen fraction.
         *
         * Matches `FaceChrome`'s own edge margin for a raised or grounded block, so the watch and
         * the miniature put it in the same place. Only ever consulted once the user has overridden
         * the vertical placement; the designed composition is centred and keeps no such margin.
         */
        const val MOVED_BLOCK_EDGE_FRACTION = .08f

        /**
         * Was .60 - large enough to reach into the diagonal quadrant taps' apex near the vertical
         * centre line and swallow a left/right quadrant tap aimed near it before
         * `FourWayTouchLayout` ever saw the touch. The disc and sentence leave the centre visually
         * open, but that openness isn't a reason to claim more of it than a face with real
         * interactive content needs.
         */
        const val CENTER_REGION_FRACTION = .52f

        /**
         * Line ceiling for the `Artist: Title` sentence.
         *
         * The user's Title text behaviour decides how the sentence overflows; this is only how
         * much room the composition has for the answer, so a `wrap5` selection stops here rather
         * than growing down into the track-time readout. Shared because the miniature has to plan
         * the same wrap the wrist does - and because the side inset both sides ask
         * `RoundScreenText` for is measured at exactly this depth.
         */
        const val MAX_LINES = 3

        /** The always-on variant: the same sentence, wider, with the cover dropped - a filled
         *  disc is expensive on an always-on panel and its outline says nothing the text does not. */
        object Ambient {
            const val SIDE_PADDING_FRACTION = .18f
            const val TEXT_SP = 15f
            const val LINE_HEIGHT_SP = 18f
        }
    }

    /**
     * Ribbon: a tall centre cover framed by four vertical queue-art capsules.
     *
     * The outer capsules deliberately extend beyond the screen edge. They read as a continuous
     * cover rail rather than four unrelated pills, while the inner pair brackets the artwork.
     */
    object Ribbon {
        const val COLUMN_WIDTH_FRACTION = .16f
        const val COLUMN_HEIGHT_FRACTION = .44f
        const val COLUMN_CORNER_FRACTION = .50f

        const val CENTER_COVER_WIDTH_FRACTION = .32f
        const val CENTER_COVER_HEIGHT_FRACTION = .44f
        /** Empty space between any two adjacent queue/hero covers. */
        const val COVER_GAP_FRACTION = .02f

        /** All five covers share the dial's vertical centre instead of sitting in a lower band. */
        const val COLUMN_TOP_FRACTION = (1f - COLUMN_HEIGHT_FRACTION) / 2f
        const val CENTER_COVER_TOP_FRACTION = (1f - CENTER_COVER_HEIGHT_FRACTION) / 2f

        /**
         * The two rail positions are derived from the hero cover and the one shared gap. This
         * keeps outer-to-inner and inner-to-hero spacing exactly equal on both sides of the dial.
         */
        const val INNER_COLUMN_CENTER_X = .5f - CENTER_COVER_WIDTH_FRACTION / 2f -
                COVER_GAP_FRACTION - COLUMN_WIDTH_FRACTION / 2f
        const val OUTER_COLUMN_CENTER_X = INNER_COLUMN_CENTER_X - COLUMN_WIDTH_FRACTION -
                COVER_GAP_FRACTION

        /** Softer than a standard rounded rectangle, but not a full capsule. */
        const val CENTER_COVER_CORNER_FRACTION = .34f

        const val ARTIST_TOP_FRACTION = .16f
        const val TITLE_TOP_FRACTION = .77f

        /**
         * The designed line heights of the two text bands, in dp.
         *
         * They exist because the side inset is *derived* rather than tuned: a block this low on a
         * round dial is narrowest at its own bottom edge, so how wide it may be depends on how far
         * down it reaches, which is a line height times a line count (see [RoundScreenText]). The
         * face used to inset both bands by a flat .13 of the dial and the preview by .12/.11 -
         * three hand-picked numbers for one question, and all three too wide for the title's depth,
         * which is where a round screen takes the ends of a line away first.
         */
        const val TITLE_LINE_HEIGHT_DP = 29f
        const val ARTIST_LINE_HEIGHT_DP = 22f

        /** Ceiling handed to [RoundScreenText.linesThatFit]; the glass usually allows fewer. */
        const val TITLE_MAX_LINES = 2

        /**
         * The playback hairline, centred in the gap the composition already leaves between the
         * cover rail and the title. Derived from its two neighbours so it stays in that gap if
         * either moves, and sized to the hero cover: it belongs to the track in the middle, not to
         * the screen.
         */
        const val PROGRESS_CENTER_FRACTION =
                (COLUMN_TOP_FRACTION + COLUMN_HEIGHT_FRACTION + TITLE_TOP_FRACTION) / 2f
        const val PROGRESS_WIDTH_FRACTION = CENTER_COVER_WIDTH_FRACTION
        const val PROGRESS_THICKNESS_DP = 3f

        /** Canvas baselines, expressed against the full square watch canvas. */
        const val ARTIST_BASELINE_FRACTION = .25f
        const val TITLE_BASELINE_FRACTION = .86f

        /** How far the one line of the always-on title stands from the sides of the glass. */
        val AMBIENT_TITLE_INSET_FRACTION = RoundScreenText.sideInsetFor(
                TITLE_BASELINE_FRACTION - .10f, TITLE_BASELINE_FRACTION + .02f)
        const val CLOCK_BASELINE_FRACTION = .12f
    }

    /**
     * Frame: a rounded tonal card, artist chip and wide cover inset inside the dial.
     *
     * Coordinates describe the card and its content as fractions of the square watch canvas so
     * the Canvas preview and the Compose implementation retain the same silhouette.
     */
    object Frame {
        /**
         * The card is balanced around the dial centre, not dropped toward the lower bezel.
         *
         * At a .10 inset the card's *unrounded* corners land exactly on the circle, which leaves
         * the drawn shape reaching 92% of the radius - inside the glass, but with no room for a
         * device whose bezel eats the last few percent. The extra 1.5% buys that margin back
         * without visibly narrowing the card.
         */
        const val CARD_INSET_FRACTION = .115f
        const val CARD_TOP_FRACTION = .205f
        const val CARD_BOTTOM_FRACTION = .795f
        const val CARD_CORNER_FRACTION = .17f
        const val CONTENT_INSET_FRACTION = .04f

        /**
         * Frame has no visible transport button, so its centre handles play/pause. Keep that
         * target comfortably above Wear's 48 dp touch-target guidance without letting it consume
         * the card's side bands, where the shared left/right quadrant actions live.
         *
         * Was .68, then .46 - the card itself spans 77% of the screen width
         * (`1 - CARD_INSET_FRACTION * 2`), so even at .46 a tap meant for the card's own corner,
         * short of its true edge, could still land inside the swallowed square. Tightened again to
         * leave a wider honest margin between the two, still well above the 48 dp floor on any
         * supported screen size.
         */
        const val CENTER_REGION_FRACTION = .40f

        /** The chip keeps the same margin from the card's top edge that it keeps from its side. */
        const val ART_TOP_FRACTION = CARD_TOP_FRACTION + CONTENT_INSET_FRACTION
        const val TITLE_TOP_FRACTION = .36f
        const val ARTWORK_TOP_FRACTION = .50f

        /**
         * The cover's bottom edge, one [CONTENT_INSET_FRACTION] clear of the card - the same
         * margin it keeps on the sides.
         *
         * It used to stop .02 short of the card, half of its own side inset, which put its bottom
         * corners *inside the card's corner radius*: the Compose face clips its content to the
         * card, so the cover came out with its corners shaved off, while the Canvas preview does
         * not clip and drew it poking out over the card's edge. Neither is the composition, and
         * the two disagreed about which wrong thing to show. [cardCornerClearance] is what pins
         * the real invariant rather than the number.
         */
        const val ARTWORK_BOTTOM_FRACTION = CARD_BOTTOM_FRACTION - CONTENT_INSET_FRACTION
        /**
         * The cover's corner radius, as a fraction of the dial - **not** of the cover.
         *
         * Concentric with the card: an inner box inset by [CONTENT_INSET_FRACTION] inside a corner
         * of radius `r` looks parallel to it at radius `r - inset`, and anything smaller reads as a
         * rectangle sitting in a rounded box rather than as part of it. The cover used to take .14
         * of its own shorter side, which on a wide crop is barely a third of that - a visibly
         * squarer corner a few dp from the card's.
         *
         * Clamped to half the cover's height so a shorter crop degrades to a capsule end rather
         * than to an inverted corner.
         */
        fun artworkCornerFraction(): Float {
            val cardWidth = 1f - CARD_INSET_FRACTION * 2f
            val cardHeight = CARD_BOTTOM_FRACTION - CARD_TOP_FRACTION
            val cardCorner = minOf(cardWidth, cardHeight) * CARD_CORNER_FRACTION
            val artHeight = ARTWORK_BOTTOM_FRACTION - ARTWORK_TOP_FRACTION
            return (cardCorner - CONTENT_INSET_FRACTION).coerceIn(0f, artHeight / 2f)
        }

        /**
         * How far the cover's nearest corner sits inside the card's rounded corner, as a fraction
         * of the dial. Positive means clear; zero means touching.
         *
         * A rounded rectangle's corner curves *away* from its own bounding box, so an inset that
         * looks generous against the card's flat edges can still be outside the arc. This is the
         * only place that arithmetic exists, and both renderers inherit it by reading the
         * fractions above.
         */
        fun cardCornerClearance(): Float {
            val cardWidth = 1f - CARD_INSET_FRACTION * 2f
            val cardHeight = CARD_BOTTOM_FRACTION - CARD_TOP_FRACTION
            val corner = minOf(cardWidth, cardHeight) * CARD_CORNER_FRACTION
            // The card's bottom-left corner arc, and the cover's bottom-left corner against it.
            val arcCenterX = CARD_INSET_FRACTION + corner
            val arcCenterY = CARD_BOTTOM_FRACTION - corner
            val coverX = CARD_INSET_FRACTION + CONTENT_INSET_FRACTION
            val coverY = ARTWORK_BOTTOM_FRACTION
            if (coverY <= arcCenterY) return coverX - CARD_INSET_FRACTION
            val dy = coverY - arcCenterY
            if (dy >= corner) return -1f
            val arcX = arcCenterX - kotlin.math.sqrt(corner * corner - dy * dy)
            return coverX - arcX
        }

        /**
         * The title band holds exactly one line, and the face says so instead of clipping.
         *
         * The card has room for a chip, a title and a cover, and the arithmetic does not leave a
         * second title line anywhere to go: the band is [TITLE_TOP_FRACTION]..[ARTWORK_TOP_FRACTION]
         * of a 192dp dial, which is one line at the design size and still short of two at
         * [TITLE_MIN_TEXT_SIZE_SP]. Passed to the shared title renderer as a ceiling so a "wrap3"
         * or a two-line "smart" title ellipsizes on its line rather than growing down into the
         * cover - the artwork below it is positioned absolutely and cannot move out of the way.
         */
        const val TITLE_MAX_LINES = 1

        /** Awake metadata proportions, shared by the Compose face and Canvas preview. */
        const val ARTIST_TEXT_SIZE_SP = 11f
        const val ARTIST_ICON_SIZE_DP = 14f
        const val ARTIST_HORIZONTAL_PADDING_DP = 8f
        const val ARTIST_VERTICAL_PADDING_DP = 4f
        const val TITLE_TEXT_SIZE_SP = 20f
        const val TITLE_MIN_TEXT_SIZE_SP = 12f

        /** The elapsed/total readout shares the chip's row, right-aligned - the one band inside
         *  the card with space to spare, and where a notification puts its timestamp. */
        const val TRACK_TIME_TEXT_SIZE_SP = 10f

        /** Between the artist and the time beside it. */
        const val TIME_GAP_DP = 4f

        /** The played fraction, along the cover's own bottom edge. A card has no spare row for a
         *  progress bar, and the cover is the one element wide enough to carry one. */
        const val PROGRESS_THICKNESS_DP = 3f
    }

    /** The lyric face: previous, current and next line. */
    object Verse {
        // The asymmetric band trades a little horizontal space for room below the reel: its lower
        // edge is deeper on a round screen, so the usable chord is roughly 7% narrower. It only
        // bounds the safe text width, though; the content anchor remains the display centre.
        const val BAND_TOP = 0.31f
        const val BAND_BOTTOM = 0.83f

        /**
         * Top of the artist/title running head.
         *
         * Raised to the 14% anchor: a three-row current lyric otherwise puts its preceding line
         * into the same visual band as the track identity.
         */
        const val HEADER_TOP = .14f

        /** The depths the running head's width is measured between. */
        const val HEADER_BAND_TOP = .13f
        const val HEADER_BAND_BOTTOM = .26f
        const val HEADER_ARTIST_SP = WatchTextSize.MIN_SP
        const val HEADER_ARTIST_TRACKING_EM = .18f
        const val HEADER_TITLE_SP = 13f

        /** The lines before and after the one being sung, one row each. */
        const val NEIGHBOUR_SP = 12f
        const val NEIGHBOUR_LINE_HEIGHT_SP = 15f
        const val NEIGHBOUR_ALPHA = .38f

        /** The line being sung, and the air between it and its neighbours. */
        const val CURRENT_SP = 17f
        const val CURRENT_LINE_HEIGHT_SP = 21f
        const val CURRENT_MAX_LINES = 3
        const val REEL_GAP_FRACTION = .035f

        /**
         * Whether the line before the one being sung is drawn, given where the running head ends
         * and where that line would start, in dp from the top of the screen.
         *
         * A long line takes three rows, and on a small watch that pushes the one before it up into
         * the title. The title and the words being sung matter more, so it is left out. The boxes
         * may share [HEAD_OVERLAP_DP]: the room under the title's letters and over the line's.
         */
        fun showsLineBefore(headEndDp: Float, lineTopDp: Float): Boolean =
                lineTopDp >= headEndDp - HEAD_OVERLAP_DP

        const val HEAD_OVERLAP_DP = 4f

        /** The hairline that fills as the current line runs out. */
        const val HAIRLINE_GAP_FRACTION = .03f
        const val HAIRLINE_WIDTH_FRACTION = .42f

        const val TIME_SP = 11f
        const val TIME_TRACKING_EM = .10f
        const val TIME_BOTTOM_FRACTION = .065f

        /**
         * The lyric/title-card block is centred on the display.
         *
         * The band still describes the vertical span used to derive a bezel-safe text width, but
         * it must not move the content's anchor. Deriving this from the asymmetric band put both
         * the fallback title card and the lyric reel at 57% of the dial instead of its centre.
         */
        const val BAND_CENTER = .5f

        /**
         * The always-on variant: the running head and the current line alone.
         *
         * The display refreshes about once a minute, so the neighbouring lines would be wrong most
         * of the time and are dropped along with the hairline. The block is shorter than the awake
         * reel, so it asks `RoundScreenText` about its own depth rather than the band's.
         */
        object Ambient {
            const val BAND_TOP = 0.34f
            const val BAND_BOTTOM = 0.66f
            const val TITLE_SP = 10f
            const val TITLE_ALPHA = 0.45f
            const val TITLE_TRACKING_EM = 0.16f
            const val TITLE_TO_LINE_GAP_DP = 10f
            const val LINE_SP = 15f
            const val LINE_HEIGHT_SP = 19f
            const val LINE_ALPHA = 0.85f
            const val LINE_MAX_LINES = 3
        }
    }

    /**
     * Poster's controls under its block of text, as screen fractions: the play mark, the progress
     * line and the track time. `TitleBand.posterFloor` stops the block above them, and the phone's
     * miniature draws them where the watch does, so all three read these.
     */
    object Poster {
        /** The play mark's size. */
        const val MARK_FRACTION = .09f
        /** How far the mark's bottom edge sits above the bottom of the screen with the progress
         *  line drawn under it, and with no line. */
        const val MARK_LIFT_WITH_LINE = .20f
        const val MARK_LIFT = .24f
        /** The progress line's centre below the middle of the screen, and its width. */
        const val LINE_OFFSET = .32f
        const val LINE_WIDTH = .54f
        /** The track time's centre below the middle of the screen, under the line and without it. */
        const val TIME_OFFSET_WITH_LINE = .38f
        const val TIME_OFFSET = .42f
    }

    /**
     * Studio's progress orb at the bottom of the screen, the play mark inside it and the time at its
     * centre, as screen fractions - read by `TitleBand.studioFloor`, the face and its miniature.
     */
    object Studio {
        const val ORB_RADIUS = .16f
        /** The gap between the orb's bottom and the bottom of the screen; the mark sits on it too. */
        const val ORB_LIFT = .04f
        /** The play mark, as a fraction of the orb's radius. */
        const val MARK_OF_ORB = .55f
        /** The time's centre below the middle of the screen: inside the orb, or with no orb. */
        const val TIME_OFFSET_IN_ORB = .30f
        const val TIME_OFFSET = .42f
    }

    /** The Material 3 Expressive controls: the cookie play/pause button and its contour ring. */
    object Expressive {
        const val COOKIE_LOBES = 10
        const val COOKIE_SOFTNESS = 0.55f
        const val COOKIE_MODULATION = 0.05f
        const val RING_MODULATION = 0.03f
        // Round stroke caps occupy about 7 degrees together. Leave another 5 degrees
        // of clear space at both joins, including when the scallops turn past them.
        const val RING_GAP_DEGREES = 12f

        /** Clockwise from noon. The playhead stays at the actual seek angle. When the two
         * gaps overlap, omit the arc between them instead of drawing it backwards. */
        inline fun ringArcs(progress: Float, draw: (from: Float, to: Float, played: Boolean) -> Unit) {
            val sweep = progress.coerceIn(0f, 1f) * 360f
            val halfGap = RING_GAP_DEGREES / 2f
            if (sweep + halfGap < 360f - halfGap) draw(sweep + halfGap, 360f - halfGap, false)
            if (sweep - halfGap > halfGap) draw(halfGap, sweep - halfGap, true)
        }

        /** The row in dp: previous, play in the box of its ring, and next. A watch of 225 dp or more
         *  has larger ones. The two at the sides are higher than wide. */
        fun sideDp(screenDp: Float): Float = if (screenDp >= 225f) 48f else 42f
        fun sideHeightDp(screenDp: Float): Float = if (screenDp >= 225f) 58f else 50f
        fun ringBoxDp(screenDp: Float): Float = if (screenDp >= 225f) 78f else 62f
        fun ringStrokeDp(screenDp: Float): Float = if (screenDp >= 225f) 4f else 3f
        const val SPACING_DP = 4f

        /** How far the middle of previous and next is from the middle of the screen. */
        fun sideOffsetDp(screenDp: Float): Float =
                ringBoxDp(screenDp) / 2f + SPACING_DP + sideDp(screenDp) / 2f

        /** Where the track text hangs from, as a fraction of the screen. */
        const val TEXT_TOP_FRACTION = .17f

        /** The 16sp title with its default leading, the 2dp gap above the artist row folded in. */
        const val TITLE_LINE_DP = 21f

        /** The 13dp source glyph is taller than the 11sp artist line beside it. */
        const val ARTIST_ROW_DP = 13f
    }

    /** The Material layout's row: play in a ring, and an action with a 48 dp target at each side. */
    object Material {
        const val DISC = .30f
        const val RING_DP = 4.5f
        const val SIDE_DP = 48f

        /** How far the middle of a side action is from the middle of the screen, in dp. The watch
         *  shares the room around the three equally, in a row nine tenths of the screen wide. */
        fun sideOffsetDp(screenDp: Float): Float = (.30f + DISC / 6f) * screenDp - SIDE_DP / 6f

        /** The disc in the ring. The layout's [own] fills it. In any other style the two have a little
         *  air between them, since the ring may have the same colour. */
        fun discRadiusDp(screenDp: Float, own: Boolean = false): Float =
                DISC * screenDp / 2f - RING_DP - if (own) 0f else 2.5f
    }

    /** The detail table and what stands over it. [MetadataColumn] says how many rows fit. */
    object Metadata {
        /** The depths the whole column's width is measured between. */
        const val TABLE_TOP = 0.30f
        const val TABLE_BOTTOM = 0.82f

        /** The identity over the table: a small cover, the title and the artist. */
        const val COVER_FRACTION = .17f
        const val COVER_GAP_FRACTION = .025f
        const val TITLE_SP = 14f
        const val TITLE_LINE_HEIGHT_SP = 17f
        const val TITLE_MAX_LINES = 2
        const val ARTIST_SP = 11f
        const val TABLE_GAP_FRACTION = .045f

        /** A row: the label right-aligned in a column of its own, a gap, and the value. */
        const val LABEL_WIDTH_DP = 56f
        const val LABEL_GAP_DP = 5f
        const val LABEL_SP = WatchTextSize.MIN_SP
        const val LABEL_TRACKING_EM = .06f
        const val LABEL_ALPHA = 0.52f
        const val VALUE_SP = 11f
        /** A value that wraps is set smaller, or its second line would hold barely more text. */
        const val WRAPPED_VALUE_SP = WatchTextSize.MIN_SP
        const val VALUE_LINE_HEIGHT = 1.15f
        const val VALUE_ALPHA = 0.92f
        const val ROW_PADDING_DP = 1f

        /**
         * The always-on variant: the identity and the first couple of rows.
         *
         * A dense table redrawn once a minute is a wall of small text that is mostly stale, and a
         * static grid is exactly what an always-on panel must not burn in. What survives is what
         * answers "what am I listening to" at a glance.
         */
        object Ambient {
            const val SIDE_PADDING_FRACTION = 0.16f
            const val TITLE_SP = 15f
            const val TITLE_LINE_HEIGHT_SP = 19f
            const val TITLE_ALPHA = 0.9f
            const val TITLE_MAX_LINES = 2
            const val ROW_SP = 10f
            const val ROW_ALPHA = 0.6f
            const val ROWS = 2
        }
    }
}
