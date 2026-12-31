package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlbumAccentSelectionTest {

    @Test
    fun aSignificantVibrantSwatchIsPreferredAsAccent() {
        val vibrant = SwatchInfo(0xFFE53935.toInt(), population = 400)
        val dominant = SwatchInfo(0xFF1E3A5F.toInt(), population = 1000)

        assertEquals(vibrant.rgb, selectPrimaryAccent(vibrant, listOf(dominant, vibrant)))
    }

    @Test
    fun aTinyVibrantDetailFallsBackToTheDominantColor() {
        // A small bright detail (a logo, a reflection) below the population share must not turn a
        // mostly-blue cover's accent red - the dominant colour also matches the blurred background.
        val vibrant = SwatchInfo(0xFFE53935.toInt(), population = 40)
        val dominant = SwatchInfo(0xFF1E3A5F.toInt(), population = 1000)

        assertEquals(dominant.rgb, selectPrimaryAccent(vibrant, listOf(dominant, vibrant)))
    }

    @Test
    fun withoutAVibrantSwatchTheDominantColorIsUsed() {
        val a = SwatchInfo(0xFF445566.toInt(), population = 300)
        val b = SwatchInfo(0xFF223344.toInt(), population = 900)

        assertEquals(b.rgb, selectPrimaryAccent(null, listOf(a, b)))
    }

    @Test
    fun withNoColorInformationThereIsNoAccent() {
        assertNull(selectPrimaryAccent(null, emptyList()))
    }

    @Test
    fun theVibrantSourceKeepsATinyDetailTheBalancedSourceRejects() {
        // The whole reason the option exists: this is the cover where the phone preview and the
        // watch disagreed, one taking the small colourful swatch and the other the grey wall.
        val vibrant = SwatchInfo(0xFFD8C3A5.toInt(), population = 40)
        val dominant = SwatchInfo(0xFF4A4A4A.toInt(), population = 1000)
        val swatches = listOf(dominant, vibrant)

        assertEquals(dominant.rgb,
                selectPrimaryAccent(vibrant, swatches, AlbumAccentSource.BALANCED))
        assertEquals(vibrant.rgb,
                selectPrimaryAccent(vibrant, swatches, AlbumAccentSource.VIBRANT))
    }

    @Test
    fun theVibrantSourceStillHasNothingToPickWhenThereIsNoVibrantSwatch() {
        // "Vibrant" is a preference for *which* swatch, not a promise one exists: a cover with no
        // vibrant swatch must still produce an accent rather than dropping to the theme default.
        val dominant = SwatchInfo(0xFF223344.toInt(), population = 900)

        assertEquals(dominant.rgb,
                selectPrimaryAccent(null, listOf(dominant), AlbumAccentSource.VIBRANT))
    }

    @Test
    fun anUnknownStoredValueResolvesToTheBehaviourAlreadyOnScreen() {
        // A value from a newer phone, or a corrupted one, must not silently repaint a watch that
        // never opted into anything - so everything unrecognised lands on the long-standing default.
        assertEquals(AlbumAccentSource.BALANCED, AlbumAccentSource.fromPreference(null))
        assertEquals(AlbumAccentSource.BALANCED, AlbumAccentSource.fromPreference(""))
        assertEquals(AlbumAccentSource.BALANCED, AlbumAccentSource.fromPreference("hue"))
        assertEquals(AlbumAccentSource.BALANCED, AlbumAccentSource.fromPreference("balanced"))
        assertEquals(AlbumAccentSource.VIBRANT, AlbumAccentSource.fromPreference("vibrant"))
        assertEquals(AlbumAccentSource.VIBRANT, AlbumAccentSource.fromPreference("  VIBRANT "))
    }

    @Test
    fun aBlackCoverGivesItsRealColourAndNotTheHueOfTheBlack() {
        // The swatches of a blond wig on black. The black has a trace of blue, and it used to win.
        val black = SwatchInfo(0xFF101018.toInt(), population = 600)
        val cream = SwatchInfo(0xFFF8F0D8.toInt(), population = 90)
        val beige = SwatchInfo(0xFF989070.toInt(), population = 60)
        val swatches = listOf(black, cream, beige)

        assertEquals(cream.rgb, selectPrimaryAccent(null, swatches))
        assertEquals(cream.rgb, selectPrimaryAccent(null, swatches, AlbumAccentSource.VIBRANT))
        assertEquals(listOf(beige.rgb, cream.rgb),
                companionCandidates(cream.rgb, listOf(beige.rgb, black.rgb, cream.rgb), swatches))
    }

    @Test
    fun aBlackCoverWithHardlyAnyColourStaysAsItWas() {
        val black = SwatchInfo(0xFF101018.toInt(), population = 1000)
        val red = SwatchInfo(0xFFB02830.toInt(), population = 50)
        val swatches = listOf(black, red)

        assertEquals(black.rgb, selectPrimaryAccent(null, swatches))
        assertEquals(listOf(red.rgb, black.rgb),
                companionCandidates(black.rgb, listOf(red.rgb, black.rgb), swatches))
    }

    @Test
    fun aDarkColourIsStillAColour() {
        val navy = SwatchInfo(0xFF101830.toInt(), population = 600)
        val cream = SwatchInfo(0xFFF8F0D8.toInt(), population = 300)
        val swatches = listOf(navy, cream)

        assertEquals(navy.rgb, selectPrimaryAccent(null, swatches))
        assertEquals(listOf(cream.rgb), companionCandidates(navy.rgb, listOf(cream.rgb), swatches))
    }

    @Test
    fun dominantTakesTheLargestAreaEvenWhenItIsGrey() {
        val vibrant = SwatchInfo(0xFFE53935.toInt(), population = 400)
        val grey = SwatchInfo(0xFF808080.toInt(), population = 1000)
        assertEquals(grey.rgb, selectPrimaryAccent(vibrant, listOf(grey, vibrant),
                AlbumAccentSource.DOMINANT))
    }

    @Test
    fun colorfulTakesTheStrongestColourWhateverItsShare() {
        val grey = SwatchInfo(0xFF808080.toInt(), population = 1000)
        val faintBlue = SwatchInfo(0xFF6A7080.toInt(), population = 300)
        val red = SwatchInfo(0xFFE53935.toInt(), population = 60)
        assertEquals(red.rgb, selectPrimaryAccent(null, listOf(grey, faintBlue, red),
                AlbumAccentSource.COLORFUL))
        // With no colour anywhere it is the dominant colour.
        assertEquals(grey.rgb, selectPrimaryAccent(null, listOf(grey), AlbumAccentSource.COLORFUL))
    }

    @Test
    fun everySourceReadsBackFromItsStoredValue() {
        assertEquals(AlbumAccentSource.DOMINANT, AlbumAccentSource.fromPreference("dominant"))
        assertEquals(AlbumAccentSource.COLORFUL, AlbumAccentSource.fromPreference(" Colorful "))
        assertEquals(AlbumAccentSource.BALANCED, AlbumAccentSource.fromPreference("from_a_newer_build"))
    }

    @Test
    fun theBackdropIsTheLargestVisibleColourHoweverFaint() {
        // Sukkubys' Promise, roughly: near-black and grey fill most of it, a faint grey-green
        // room is behind the figures, and the figures are a paler, stronger olive. Balanced weighs
        // area against strength and lands on the olive here; the backdrop is the room either way.
        val black = SwatchInfo(0xFF101018.toInt(), population = 2100)
        val grey = SwatchInfo(0xFF202028.toInt(), population = 1800)
        val room = SwatchInfo(0xFF506058.toInt(), population = 330)
        val olive = SwatchInfo(0xFFB0B080.toInt(), population = 130)
        val swatches = listOf(black, grey, room, olive)

        assertEquals(olive.rgb, selectPrimaryAccent(null, swatches))
        assertEquals(room.rgb, selectBackdropColour(swatches))
    }

    @Test
    fun aCoverWithNoVisibleColourHasNoBackdrop() {
        val swatches = listOf(
                SwatchInfo(0xFF101018.toInt(), population = 2100),
                SwatchInfo(0xFF808080.toInt(), population = 500))
        assertNull(selectBackdropColour(swatches))
        assertNull(selectBackdropColour(emptyList()))
    }

    @Test
    fun theHighlightIsTheStrongestColourThatIsMoreThanASpeck() {
        val black = SwatchInfo(0xFF101018.toInt(), population = 2100)
        val room = SwatchInfo(0xFF506058.toInt(), population = 600)
        val olive = SwatchInfo(0xFFB0B080.toInt(), population = 60)
        // Strong but a speck: well under half a percent of the cover.
        val speck = SwatchInfo(0xFFE53935.toInt(), population = 5)
        val swatches = listOf(black, room, olive, speck)

        // The room wins Balanced by area; the highlight is the figures' olive every time.
        assertEquals(room.rgb, selectPrimaryAccent(null, swatches))
        assertEquals(olive.rgb, selectHighlightColour(swatches))
        assertEquals(room.rgb, selectBackdropColour(swatches))
    }

    @Test
    fun aCoverWithNoVisibleColourHasNoHighlight() {
        assertNull(selectHighlightColour(listOf(SwatchInfo(0xFF202020.toInt(), population = 900))))
    }
}
