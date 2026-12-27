package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.glass.GlassLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

class PlayerControlsTest {
    @Test
    fun diameterIsRelativeToTheWholeWatch() {
        for (bad in listOf(-1, 0, 101, 120)) assertEquals(.30f, CenterTouchSize.scale(bad), 0f)
        assertEquals(100, CenterTouchSize.range.count())
        assertEquals(293.58f, 466f * CenterTouchSize.scale(63), .001f)
        assertEquals(466f, 466f * CenterTouchSize.scale(100), 0f)
    }

    @Test
    fun theCircleIncludesItsEdgeAndReleasesAllFourCorners() {
        assertTrue(CenterTouchSize.contains(50f, 50f, 100f))
        assertTrue(CenterTouchSize.contains(80f, 90f, 100f))
        for (x in listOf(10f, 90f)) for (y in listOf(10f, 90f)) {
            assertTrue(!CenterTouchSize.contains(x, y, 100f))
        }
    }

    @Test
    fun previewAndCancelAreScopedToTheOpenLayout() {
        val message = CenterTouchSize.preview("now_playing", 63)
        assertEquals(63, CenterTouchSize.readPreview("now_playing", message))
        assertNull(CenterTouchSize.readPreview("kitkat", message))
        val cancel = CenterTouchSize.preview("now_playing", 0)
        assertEquals(0, CenterTouchSize.readPreview("now_playing", cancel))
        assertNull(CenterTouchSize.readPreview("kitkat", cancel))
        assertNull(CenterTouchSize.readPreview("kitkat", "kitkat:".toByteArray()))
        assertNull(CenterTouchSize.readPreview("kitkat", ByteArray(65)))
        assertNull(CenterTouchSize.readPreview("kitkat", CenterTouchSize.preview("kitkat", 150)))
        assertEquals(3_000L, CenterTouchSize.PREVIEW_MS)
    }

    @Test
    fun glassIsForTheLayoutsWithARowOfButtonsAndNothingElseIsGlass() {
        for (face in listOf("now_playing", "kitkat", "expressive", "material")) {
            for (look in GlassLook.entries) assertEquals(look, TransportRow.glass(face, look.value))
            for (opaque in listOf(TransportRow.FILLED, TransportRow.LIGHT, TransportRow.OUTLINE, "", null)) {
                assertNull(face, TransportRow.glass(face, opaque))
            }
        }
        for (face in listOf("classic", "poster", "chat")) {
            assertNull(face, TransportRow.glass(face, GlassLook.CLEAR.value))
        }
        // An app that has never heard of glass draws these buttons as it does by default.
        assertEquals(TransportRow.colors(TransportRow.FILLED, -1, -1),
                TransportRow.colors(GlassLook.CLEAR.value, -1, -1))
    }

    @Test
    fun skipStyleNeverReplacesASeekOrCustomAction() {
        val next = com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_NEXT
        val previous = com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_PREV
        for (style in SkipGlyphs.choices.drop(1)) {
            assertNull(SkipGlyphs.overrideFor(style, "seekThreeSeconds", false))
            assertEquals(SkipGlyphs.drawable(style, true), SkipGlyphs.overrideFor(style, next, false))
            assertEquals(SkipGlyphs.drawable(style, false), SkipGlyphs.overrideFor(style, previous, true))
        }
        assertNull(SkipGlyphs.overrideFor("follow", next, true))
        assertTrue(TransportRow.colors(TransportRow.FILLED, -1, -1).sideFill ushr 24 in 1..254)
    }

    @Test
    fun defaultsAreScopedAndEachPartCanBeSavedInACustomTheme() {
        for (def in listOf(MiscPreferences.WEAR_SKIP_ICON,
                MiscPreferences.WEAR_CENTER_TOUCH_SIZE, MiscPreferences.WEAR_TRANSPORT_STYLE)) {
            assertTrue(def in MiscPreferences.EXPORTABLE)
            assertTrue(FaceScopedPreferences.isScoped(def.key))
        }
        assertEquals("outline", FaceScopedPreferences.perFaceDefault("kitkat", "wear_transport_style"))
    }

    @Test
    fun aFullCustomRowAndWidePillsStayBelowThePaintedControlsOnRoundScreens() {
        for (screen in listOf(180f, 192f, 225f, 240f)) {
            for (count in 1..3) for (width in listOf(38f, 46f, 86f)) {
                val mini = TransportRow.miniSize(screen, count, width, 38f, if (count == 2) 16f else 12f)
                val half = (mini.width * count + (count - 1) * mini.gap) / 2
                val r = screen / 2
                val top = r + kotlin.math.sqrt(r * r - half * half) - 6f - mini.height
                for (face in TransportRow.faces) for (showTime in listOf(true, false)) {
                    val row = TransportRow.layout(face, true, showTime, showTime, screenDp = screen)
                    val centerBottom = screen * (row.controls + row.centerSize / 2f)
                    val rowTop = if (face == TransportRow.GLANCE) {
                        TransportRow.glanceMiniRow(screen, count, width, 38f,
                                "pill", MiniButtonPlacement.FLAT, round = true).top
                    } else top
                    assertTrue("$face, ${screen}dp, $count shortcuts", rowTop > centerBottom)
                }
            }
        }
    }

    @Test
    fun glanceKeepsTheSameCenteredHorizontalRowWithEveryShortcutPlacement() {
        for (d in listOf(160f, 180f, 192f, 233f, 240f)) {
            val baseline = TransportRow.layout(TransportRow.GLANCE, false, false, false, screenDp = d)
            assertEquals(.5f, baseline.controls, 0f)
            assertEquals(52f / 60f, baseline.stepSize / baseline.centerSize, .001f)
            assertEquals(62f / 60f, baseline.stepX(true) / baseline.centerSize, .001f)
            for (placement in MiniButtonPlacement.entries) for (count in 0..3) {
                val rail = TransportRow.rail(placement, count)
                for (progress in listOf(false, true)) for (time in listOf(false, true)) {
                    for (clock in listOf(false, true)) {
                        val row = TransportRow.layout(TransportRow.GLANCE, count > 0, progress, time,
                                rail, d, clock, miniTop = .69f, headerDp = 80f, timeDp = 42f)
                        assertEquals(baseline.controls, row.controls, 0f)
                        assertEquals(row.controls, row.stepY, 0f)
                        assertEquals(baseline.centerSize, row.centerSize, 0f)
                        assertEquals(baseline.stepSize, row.stepSize, 0f)
                        assertEquals(baseline.stepX(true), row.stepX(true), 0f)
                        assertEquals(-baseline.stepX(true), row.stepX(false), 0f)
                        if (time) {
                            val halfLine = 21f * row.timeScale / d
                            val floor = if (count > 0 && rail == null) .69f else .86f
                            assertTrue(row.time - halfLine > row.controls + row.centerSize / 2f)
                            assertTrue(row.time + halfLine < floor)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun glanceUsesTheSameStandardPillDimensionsForEveryShortcutCount() {
        for (count in 1..3) for (placement in MiniButtonPlacement.entries.filterNot { it.isRail }) {
            val row = TransportRow.glanceMiniRow(233f, count, 46f, 38f,
                    "pill", placement, round = true)
            assertEquals(46f, row.size.width, .001f)
            assertEquals(38f, row.size.height, .001f)
        }
    }

    @Test
    fun threeWideGlanceShortcutsKeepTheirShapeAndHaveRoomBetweenThem() {
        val flat = TransportRow.glanceMiniRow(233f, 3, 86f, 38f,
                "pill_wide_xlarge", MiniButtonPlacement.FLAT, round = true)
        val arc = TransportRow.glanceMiniRow(233f, 3, 86f, 38f,
                "pill_wide_xlarge", MiniButtonPlacement.ARC, round = true)
        for (row in listOf(flat, arc)) {
            assertEquals(86f / 38f, row.size.width / row.size.height, .001f)
            assertTrue(row.size.width > 46f)
            assertTrue(row.positions.last().x - row.size.width >= 10f)
        }
        assertTrue(arc.positions[1].y > arc.positions[0].y)
    }

    @Test
    fun glanceSideShortcutsClearTheFixedTrackButtons() {
        for (d in listOf(160f, 180f, 192f, 233f, 240f)) for (count in 1..3) {
            val normal = TransportRow.MiniSize(86f, 38f, 12f)
            val mini = TransportRow.glanceRailMiniSize(d, count, MiniButtonPlacement.SIDE_LEFT, normal, round = true)
            assertEquals(normal.width / normal.height, mini.width / mini.height, .001f)
            val row = TransportRow.layout(TransportRow.GLANCE, true, false, false, screenDp = d)
            val radius = d / 2f
            for (index in 0 until count) {
                val y = abs(TransportRow.glanceRailOffsetDp(d, mini.height, 8f, index, count))
                val corner = y + mini.height / 2f
                val miniInnerX = sqrt(radius * radius - corner * corner) - 6f - mini.width
                val dx = (miniInnerX - row.stepX(true) * d).coerceAtLeast(0f)
                val dy = (y - mini.height / 2f).coerceAtLeast(0f)
                assertTrue(hypot(dx, dy) > row.stepSize * d / 2f)
            }
        }
    }

    @Test
    fun lightAndDarkStylesKeepOppositeInkEvenWhenTheAlbumChanges() {
        val progress = 0xFF33B5E5.toInt()
        for (cover in listOf(-1, 0xFF000000.toInt(), 0xFFFF44FF.toInt(), 0xFF1000C4.toInt())) {
            val light = TransportRow.colors(TransportRow.LIGHT, cover, progress)
            val dark = TransportRow.colors(TransportRow.DARK, cover, progress)
            assertTrue(com.svartifoss.snfell.common.color.Legibility.prefersDarkInk(light.fill))
            assertTrue(!com.svartifoss.snfell.common.color.Legibility.prefersDarkInk(dark.fill))
            for (colors in listOf(light, dark)) {
                assertEquals(colors.ink, colors.sideInk)
                assertTrue(com.svartifoss.snfell.common.color.Legibility.ratio(colors.fill, colors.ink) >= 4.5)
            }
            assertEquals(progress, TransportRow.colors(TransportRow.ACCENT_OUTLINE, cover, progress).ink)
        }
    }

    @Test
    fun aSideRailMovesBothTrackButtonsBelowPlayInsteadOfCoveringThem() {
        for (placement in MiniButtonPlacement.entries) {
            assertNull(TransportRow.rail(placement, 0))
            for (count in 1..3) {
                val rail = TransportRow.rail(placement, count)
                val row = TransportRow.layout("kitkat", true, false, false, rail)
                if (placement.isRail) {
                    val minimumRadius = 24f / 180
                    assertTrue(row.stepY - minimumRadius > row.controls + maxOf(minimumRadius, row.centerSize / 2f))
                    assertTrue(row.stepX(true) - row.stepX(false) > minimumRadius * 2)
                } else {
                    assertEquals(row.controls, row.stepY, 0f)
                    assertEquals(TransportRow.OFFSET, row.stepX(true), .0001f)
                }
            }
        }
    }

    @Test
    fun sideRailsLeaveRoomForTheIndicatorAndTime() {
        for (placement in listOf(MiniButtonPlacement.SIDE_LEFT, MiniButtonPlacement.SIDE_RIGHT)) {
            val full = TransportRow.layout("kitkat", true, true, true, TransportRow.rail(placement, 3))
            val headerEdge = full.headerWidth / 2 - kotlin.math.abs(full.headerOffset)
            assertTrue(headerEdge < .17f)
            assertTrue((full.headerOffset > 0f) == (placement == MiniButtonPlacement.SIDE_LEFT))
            assertTrue(kotlin.math.abs(full.barOffset) + full.barWidth / 2 < .46f)
            assertTrue(full.time > full.controls + full.centerSize / 2)
            assertTrue(full.time + TransportRow.TIME_LINE_DP / (2f * 192f) < full.stepY - full.stepSize / 2)
        }
    }

    @Test
    fun trackTimeIsBelowPlayAndAboveTheAssignedButtons() {
        for (face in TransportRow.faces) for (d in listOf(160f, 180f, 192f, 233f, 240f)) {
            for (progress in listOf(true, false)) for (clock in listOf(true, false)) {
                for (top in listOf(.68f, .71f, .76f, 1f)) {
                    val row = TransportRow.layout(face, top < 1f, progress, true,
                            screenDp = d, clock = clock, miniTop = top)
                    val labelHalfHeight = row.timeScale * TransportRow.TIME_LINE_DP / (2f * d)
                    assertTrue(row.time - labelHalfHeight > row.controls + row.centerSize / 2)
                    assertTrue(row.time + labelHalfHeight < top)
                    assertTrue(row.centerSize > 0f)
                    if (progress && top < 1f) {
                        val halfHeader = if (row.tile) row.headerBand / 2f else minOf(.095f, 17.5f / d)
                        assertTrue(row.timeline - 4f / d > row.header + halfHeader)
                        assertTrue(row.timeline + 4f / d < row.controls - row.centerSize / 2)
                    }
                }
            }
        }
    }

    @Test
    fun glanceFitsReadableTimeBetweenItsDefaultPillsWithoutMovingPlayback() {
        val d = 233f
        val mini = TransportRow.glanceMiniRow(d, 3, 46f, 38f,
                "pill", MiniButtonPlacement.ARC, round = true)
        val lane = checkNotNull(mini.timeLane)
        val requestedLineDp = TransportRow.TIME_LINE_DP * 1.05f
        fun layout(textWidth: Float, useLane: Boolean) = TransportRow.layout(
                TransportRow.GLANCE, true, false, true, screenDp = d, miniTop = mini.top / d,
                timeDp = requestedLineDp, timeTextWidthDp = textWidth,
                miniTimeLane = if (useLane) lane else null)

        val shortTime = layout(56f, useLane = true)
        val withoutLane = layout(56f, useLane = false)
        assertEquals(1f, shortTime.timeScale, .001f)
        assertTrue(shortTime.timeScale > withoutLane.timeScale)
        assertEquals(lane.width, shortTime.timeWidth, .001f)
        assertTrue(shortTime.time + requestedLineDp / (2f * d) < lane.bottom)
        assertEquals(withoutLane.controls, shortTime.controls, 0f)
        assertEquals(withoutLane.centerSize, shortTime.centerSize, 0f)
        assertEquals(46f, mini.size.width, .001f)
        assertEquals(38f, mini.size.height, .001f)

        val longTime = layout(116f, useLane = true)
        assertEquals(withoutLane.timeWidth, longTime.timeWidth, 0f)
        assertTrue(longTime.time + requestedLineDp * longTime.timeScale / (2f * d) < mini.top / d)
    }

    @Test
    fun glanceKeepsItsTrackTimeReadableAboveEveryBottomRow() {
        val shapes = listOf("pill" to 46f, "circle" to 38f, "square" to 38f, "pill_wide_xlarge" to 86f)
        for (d in listOf(180f, 192f, 213f, 225f, 233f, 240f)) for (count in 1..3) {
            for (placement in MiniButtonPlacement.entries.filterNot { it.isRail }) for ((shape, width) in shapes) {
                val row = TransportRow.glanceMiniRow(d, count, width, 38f, shape, placement, round = true)
                // A minute's time, a long track's and one with hours, at the default size.
                for (progress in listOf(true, false)) for (textWidth in listOf(56f, 75f, 116f)) {
                    val layout = TransportRow.layout(TransportRow.GLANCE, true, progress, true,
                            screenDp = d, clock = true, miniTop = row.top / d,
                            timeTextWidthDp = textWidth, miniTimeLane = row.timeLane)
                    val where = "${d}dp, $count $shape, $placement, ${textWidth}dp"
                    assertTrue(where, layout.timeScale * TransportRow.TIME_TEXT_SP >= WatchTextSize.MIN_SP - .01f)
                    val halfLine = layout.timeScale * TransportRow.TIME_LINE_DP / 2f
                    assertTrue(where, layout.time * d - halfLine >= (layout.controls + layout.centerSize / 2f) * d + 3.99f)
                }
            }
        }
    }

    @Test
    fun glanceTakesThatRoomFromTheRowOnSmallWatchesOnly() {
        for (placement in MiniButtonPlacement.entries.filterNot { it.isRail }) for (count in 1..3) {
            fun row(d: Float, withTime: Boolean) = TransportRow.glanceMiniRow(d, count, 46f, 38f,
                    "pill", placement, round = true, withTime = withTime)
            for (d in listOf(180f, 192f, 213f, 225f)) {
                assertTrue("${d}dp, $placement, $count",
                        row(d, true).size.height > row(d, false).size.height * .91f)
            }
            assertEquals("$placement, $count", row(233f, false).size, row(233f, true).size)
            assertEquals("$placement, $count", row(233f, false).top, row(233f, true).top, .01f)
        }
    }

    @Test
    fun glanceOnlyReservesRowsThatCanShowWithTrackTime() {
        fun counts(buttons: String, time: String) =
                TransportRow.timeRowCounts(3, 2, buttons, time, MiniButtonPlacement.ARC)
        assertEquals(setOf(3, 2), counts("always", "always"))
        assertEquals(setOf(3), counts("playing", "always"))
        assertEquals(setOf(2), counts("always", "paused"))
        assertTrue(counts("never", "always").isEmpty())
        assertTrue(counts("playing", "paused").isEmpty())
        assertTrue(TransportRow.timeRowCounts(3, 2, "always", "always", MiniButtonPlacement.SIDE_LEFT).isEmpty())
        assertEquals(setOf(2), TransportRow.timeRowCounts(0, 2, "always", "always", MiniButtonPlacement.FLAT))
    }

    @Test
    fun glanceKeepsTrackTimeFixedWhenPausingHidesTheThirdShortcut() {
        for (d in listOf(180f, 192f, 233f, 240f)) {
            for (placement in MiniButtonPlacement.entries.filterNot { it.isRail }) {
                fun row(count: Int) = TransportRow.glanceMiniRow(d, count, 46f, 38f,
                        "pill", placement, round = true)
                val playing = row(3)
                val paused = row(2)
                for (width in listOf(56f, 75f, 116f)) {
                    fun layout(active: TransportRow.MiniRow, other: TransportRow.MiniRow?) =
                            TransportRow.layout(TransportRow.GLANCE, true, false, true,
                                    screenDp = d, miniTop = active.top / d,
                                    timeDp = TransportRow.TIME_LINE_DP * 1.05f, timeTextWidthDp = width,
                                    miniTimeLane = active.timeLane,
                                    glanceRows = if (other == null) emptyList() else listOf(active, other))
                    val before = layout(playing, paused)
                    val after = layout(paused, playing)
                    assertEquals(before.timeScale, after.timeScale, 0f)
                    assertEquals(before.time, after.time, 0f)
                    assertEquals(before.timeWidth, after.timeWidth, 0f)
                    assertEquals(minOf(layout(playing, null).timeScale, layout(paused, null).timeScale),
                            before.timeScale, .001f)
                    assertTrue(before.timeScale > 0f)
                }
            }
        }
    }

    @Test
    fun elapsedTimeHasTheSameGapAsTheArtist() {
        for (d in listOf(180f, 192f, 233f, 240f)) {
            for (progress in listOf(false, true)) for (mini in listOf(false, true)) {
                for (scale in listOf(.85f, 1f, 1.2f)) {
                    val header = TransportRow.headerHeight(scale, scale)
                    val line = TransportRow.TIME_LINE_DP * scale
                    val row = TransportRow.layout("kitkat", mini, progress, true, screenDp = d,
                            clock = true, miniTop = .72f, headerDp = header, timeDp = line)
                    val above = (row.controls - row.centerSize / 2 - row.header) * d -
                            minOf(d * .19f, header) / 2
                    val below = (row.time - row.controls - row.centerSize / 2) * d - line / 2
                    assertEquals(above, below, .001f)
                    assertTrue(below > 0f)
                    if (d == 233f && scale == 1f) assertTrue(below >= 8.99f)
                }
            }
        }
    }

    @Test
    fun kitkatReclaimsTheBarSpaceWithoutMovingPlaybackButtons() {
        for (mini in listOf(false, true)) for (time in listOf(false, true)) {
            for (rail in listOf(null, TransportRow.rail(MiniButtonPlacement.SIDE_LEFT, 3))) {
                fun layout(bar: Boolean) = TransportRow.layout("kitkat", mini, bar, time,
                        rail, screenDp = 233f, clock = true)
                val withBar = layout(true)
                val without = layout(false)
                assertTrue(without.header > withBar.header)
                assertTrue(without.header + .095f < without.controls - without.centerSize / 2)
                assertEquals(withBar.controls, without.controls, 0f)
                assertEquals(withBar.centerSize, without.centerSize, 0f)
            }
        }
    }
}
