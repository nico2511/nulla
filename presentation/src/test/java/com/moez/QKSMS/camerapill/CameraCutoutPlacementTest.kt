package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraCutoutPlacementTest {

    /** Nothing Phone 3a — cutout centré type bounding rect (1080 px large). */
  private val nothing3aCutout = CutoutRect(left = 505, top = 0, right = 575, bottom = 40)

    @Test
    fun nothingPhone3a_centersOnCutoutRect_inOverlayCoordinates() {
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(nothing3aCutout),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = 1080,
            ringMarginPx = CameraCutoutPlacementCalculator.RING_MARGIN_PX,
        )
        assertEquals(540f, placement.centerXInOverlay, 0.01f)
        assertEquals(20f, placement.centerYInOverlay, 0.01f)
        assertEquals(70 + CameraCutoutPlacementCalculator.RING_MARGIN_PX, placement.ringDiameterPx)
        assertEquals(nothing3aCutout, placement.cutout)
        assertEquals(0, placement.contentPaddingHorizontal)
    }

    @Test
    fun horizontalOffset_appliedAfterCutoutCenter() {
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(nothing3aCutout),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = 1080,
            horizontalOffsetPx = 12,
        )
        assertEquals(552f, placement.centerXInOverlay, 0.01f)
        assertEquals(20f, placement.centerYInOverlay, 0.01f)
    }

    @Test
    fun horizontalOffset_positiveMovesRight() {
        val without = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(nothing3aCutout),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = 1080,
            horizontalOffsetPx = 0,
        )
        val withOffset = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(nothing3aCutout),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = 1080,
            horizontalOffsetPx = 8,
        )
        assertEquals(without.centerXInOverlay + 8, withOffset.centerXInOverlay, 0.01f)
    }

    @Test
    fun nothingPhone3a_subtractsOverlayScreenOrigin() {
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(nothing3aCutout),
            overlayOriginScreenX = 12,
            overlayOriginScreenY = 36,
            overlayWidthPx = 1080,
        )
        assertEquals(528f, placement.centerXInOverlay, 0.01f)
        assertEquals(-16f, placement.centerYInOverlay, 0.01f)
    }

    @Test
    fun withCutout_noSymmetricHorizontalPadding() {
        val cutout = CutoutRect(left = 460, top = 0, right = 580, bottom = 80)
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(cutout),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = 1080,
        )
        assertEquals(520f, placement.centerXInOverlay, 0.01f)
        assertEquals(40f, placement.centerYInOverlay, 0.01f)
        assertEquals(120 + CameraCutoutPlacementCalculator.RING_MARGIN_PX, placement.ringDiameterPx)
        assertEquals(0, placement.contentPaddingHorizontal)
    }

    @Test
    fun withoutCutout_fallsBackToOverlayTopCenter() {
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = emptyList(),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = 1080,
        )
        assertEquals(540f, placement.centerXInOverlay, 0.01f)
        assertEquals(
            CameraCutoutPlacementCalculator.PILL_MIN_TOUCH_PX_FALLBACK / 2f,
            placement.centerYInOverlay,
            0.01f,
        )
        assertNull(placement.cutout)
    }
}