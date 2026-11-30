/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

/**
 * Géométrie de la pastille caméra (sans dépendance View).
 * [CutoutRect] est en coordonnées écran / fenêtre (comme [android.view.DisplayCutout.getBoundingRects]).
 */
data class CutoutRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

data class CameraCutoutPlacement(
    /** Centre pastille dans le repère de l'overlay (px). */
    val centerXInOverlay: Float,
    val centerYInOverlay: Float,
    /** Diamètre de l'anneau repos = largeur du rect cutout + marge fixe. */
    val ringDiameterPx: Int,
    val cutout: CutoutRect?,
    val contentPaddingHorizontal: Int = 0,
)

object CameraCutoutPlacementCalculator {

    const val PILL_MIN_TOUCH_PX_FALLBACK = 48

    /** Marge fixe autour du trou (px), en plus de la largeur du bounding rect. */
    const val RING_MARGIN_PX = 8

    /**
     * @param overlayOriginScreenX [View.getLocationOnScreen] X de l'overlay
     * @param overlayOriginScreenY [View.getLocationOnScreen] Y de l'overlay
     */
    fun compute(
        cutoutRects: List<CutoutRect>,
        overlayOriginScreenX: Int,
        overlayOriginScreenY: Int,
        overlayWidthPx: Int,
        ringMarginPx: Int = RING_MARGIN_PX,
        minTouchPx: Int = PILL_MIN_TOUCH_PX_FALLBACK,
        /** Décalage horizontal après le calcul cutout (px) ; positif = vers la droite. */
        horizontalOffsetPx: Int = 0,
    ): CameraCutoutPlacement {
        val cutout = selectCameraCutout(cutoutRects)

        if (cutout != null) {
            val ringDiameter = (cutout.width + ringMarginPx).coerceAtLeast(minTouchPx)
            return CameraCutoutPlacement(
                centerXInOverlay = cutout.centerX - overlayOriginScreenX + horizontalOffsetPx,
                centerYInOverlay = cutout.centerY - overlayOriginScreenY,
                ringDiameterPx = ringDiameter,
                cutout = cutout,
                contentPaddingHorizontal = 0,
            )
        }

        val centerX = overlayWidthPx / 2f + horizontalOffsetPx
        val centerY = minTouchPx / 2f
        return CameraCutoutPlacement(
            centerXInOverlay = centerX,
            centerYInOverlay = centerY,
            ringDiameterPx = minTouchPx,
            cutout = null,
            contentPaddingHorizontal = 0,
        )
    }

    /** Cutout le plus haut (trou caméra frontal typique). */
    fun selectCameraCutout(rects: List<CutoutRect>): CutoutRect? =
        rects
            .filter { it.width > 0 && it.height > 0 }
            .minByOrNull { it.top }
}