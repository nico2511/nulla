/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.camerapill

import kotlin.math.max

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
    /** Diamètre de l'anneau repos = max(largeur, hauteur) du rect + marge. */
    val ringDiameterPx: Int,
    val cutout: CutoutRect?,
    val contentPaddingHorizontal: Int = 0,
    /** Faux si pas de trou rond unique en haut (encoche, plusieurs rects, absent). */
    val showRing: Boolean = cutout != null,
    /** Origine des rects cutout (diagnostic). */
    val cutoutSource: String = "",
)

object CameraCutoutPlacementCalculator {

    const val PILL_MIN_TOUCH_PX_FALLBACK = 48

    /** Marge fixe autour du trou (px), en plus du plus grand côté du bounding rect. */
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
        cutoutSource: String = "",
    ): CameraCutoutPlacement {
        val cutout = selectPunchHoleCameraCutout(cutoutRects, overlayWidthPx)

        if (cutout == null) {
            return CameraCutoutPlacement(
                centerXInOverlay = 0f,
                centerYInOverlay = 0f,
                ringDiameterPx = 0,
                cutout = null,
                contentPaddingHorizontal = 0,
                showRing = false,
                cutoutSource = cutoutSource,
            )
        }

        val ringDiameter = (max(cutout.width, cutout.height) + ringMarginPx).coerceAtLeast(minTouchPx)
        return CameraCutoutPlacement(
            centerXInOverlay = cutout.centerX - overlayOriginScreenX,
            centerYInOverlay = cutout.centerY - overlayOriginScreenY,
            ringDiameterPx = ringDiameter,
            cutout = cutout,
            contentPaddingHorizontal = 0,
            showRing = true,
            cutoutSource = cutoutSource,
        )
    }

    /**
     * Un seul trou caméra arrondi en haut de l'écran ; masquer l'anneau sinon.
     */
    fun selectPunchHoleCameraCutout(
        rects: List<CutoutRect>,
        screenWidthPx: Int,
    ): CutoutRect? {
        if (screenWidthPx <= 0) return null
        val valid = rects.filter { it.width > 0 && it.height > 0 }
        if (valid.size != 1) return null

        val r = valid.single()
        val maxTop = max(96, screenWidthPx / 5)
        if (r.top > maxTop) return null
        if (r.width > screenWidthPx * 0.35f) return null
        if (r.height > screenWidthPx * 0.2f) return null

        val aspect = r.width.toFloat() / r.height.coerceAtLeast(1)
        if (aspect < 0.45f || aspect > 2.2f) return null

        return r
    }

    fun ringCenterMatchesCutout(
        placement: CameraCutoutPlacement,
        overlayOriginScreenX: Int,
        overlayOriginScreenY: Int,
    ): Boolean {
        if (!placement.showRing || placement.cutout == null) return false
        val cx = placement.centerXInOverlay + overlayOriginScreenX
        val cy = placement.centerYInOverlay + overlayOriginScreenY
        return kotlin.math.abs(cx - placement.cutout.centerX) <= 1f &&
            kotlin.math.abs(cy - placement.cutout.centerY) <= 1f
    }
}