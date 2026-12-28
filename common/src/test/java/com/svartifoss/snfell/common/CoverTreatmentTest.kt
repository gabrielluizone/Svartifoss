package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CoverTreatmentTest {
    @Test
    fun onlyAnImageBlurTravelsWithTheCover() {
        for (style in PlayerBackgroundStyle.entries) {
            val treatment = CoverTreatment.resolve(style, "none", 35f)
            val imageBlur = style == PlayerBackgroundStyle.BLUR ||
                    style == PlayerBackgroundStyle.BLURRED_BLACK_AND_WHITE
            assertEquals(style.name, if (imageBlur) 35f else 0f, treatment.blurRadius)
            assertEquals(style.name, if (style.frostedEdges) 35f else 0f, treatment.frostRadius)
            assertEquals(style.name, style.artworkFilter, treatment.filter)
        }
    }

    @Test
    fun changingRadiusOnTheSameSongInvalidatesExactlyTheAffectedPictures() {
        for (style in PlayerBackgroundStyle.entries) {
            val first = CoverTreatment.resolve(style, "pixel", 15f)
            val second = CoverTreatment.resolve(style, "pixel", 100f)
            if (style.preferenceValue in setOf("blur", "blur_bw", "frosted")) {
                assertNotEquals(style.name, first, second)
            } else {
                assertEquals(style.name, first, second)
            }
        }
    }

    @Test
    fun anExplicitFilterSurvivesHiddenBackdropsAndOverridesAnImplicitFilter() {
        for (style in PlayerBackgroundStyle.entries) {
            for (filter in AlbumArtFilter.entries - AlbumArtFilter.NONE) {
                val treatment = CoverTreatment.resolve(style, filter.preferenceValue, 40f)
                assertEquals(style.name, filter, treatment.filter)
            }
        }
    }
}
