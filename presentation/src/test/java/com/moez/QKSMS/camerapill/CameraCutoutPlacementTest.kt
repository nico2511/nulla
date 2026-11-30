package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraCutoutPlacementTest {

    @Test
    fun withCutout_centersOnHole_andSymmetricPadding() {
        val cutout = CutoutRect(left = 460, top = 0, right = 580, bottom = 80)
        val placement = CameraCutoutPlacementCalculator.compute(
            windowWidth = 1080,
            statusBarTopInset = 80,
            cutoutRects = listOf(cutout),
        )
        assertEquals(520, placement.pillCenterX)
        assertEquals(0, placement.pillTop)
        assertEquals(cutout, placement.cutout)
        assertEquals(500, placement.contentPaddingHorizontal)
    }

    @Test
    fun withoutCutout_fallsBackBelowStatusBar() {
        val placement = CameraCutoutPlacementCalculator.compute(
            windowWidth = 1080,
            statusBarTopInset = 72,
            cutoutRects = emptyList(),
        )
        assertEquals(540, placement.pillCenterX)
        assertEquals(72, placement.pillTop)
        assertNull(placement.cutout)
        assertEquals(0, placement.contentPaddingHorizontal)
    }
}