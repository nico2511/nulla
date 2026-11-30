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
    /**
     * Marge horizontale éventuelle pour le contenu sous la barre d'état.
     * La pastille flotte dans le cutout : le reste de l'écran ne doit pas être rétréci
     * par max(marge gauche, marge droite) des deux côtés (régression toolbar/liste vide).
     */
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
            return CameraCutoutPlacement(
                pillCenterX = centerX,
                pillTop = topCutout.top,
                cutout = topCutout,
                contentPaddingHorizontal = 0,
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