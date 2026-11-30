/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

/**
 * Géométrie de la pastille caméra (sans dépendance View).
 */
data class CutoutRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

data class CameraCutoutPlacement(
    val pillCenterX: Int,
    val pillTop: Int,
    val cutout: CutoutRect?,
    /** Padding horizontal symétrique pour que le contenu ne passe pas sur la caméra. */
    val contentPaddingHorizontal: Int,
)

object CameraCutoutPlacementCalculator {

    const val PILL_MIN_TOUCH_PX_FALLBACK = 48

    fun compute(
        windowWidth: Int,
        statusBarTopInset: Int,
        cutoutRects: List<CutoutRect>,
    ): CameraCutoutPlacement {
        val topCutout = cutoutRects
            .filter { it.bottom > 0 && it.top <= statusBarTopInset + 80 }
            .minByOrNull { it.top }

        if (topCutout != null) {
            val centerX = (topCutout.left + topCutout.right) / 2
            val spaceLeft = topCutout.left
            val spaceRight = windowWidth - topCutout.right
            val symmetricPad = maxOf(spaceLeft, spaceRight)
            return CameraCutoutPlacement(
                pillCenterX = centerX,
                pillTop = topCutout.top,
                cutout = topCutout,
                contentPaddingHorizontal = symmetricPad,
            )
        }

        return CameraCutoutPlacement(
            pillCenterX = windowWidth / 2,
            pillTop = statusBarTopInset,
            cutout = null,
            contentPaddingHorizontal = 0,
        )
    }
}