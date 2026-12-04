/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.os.Build
import android.util.Log
import android.view.View
import androidx.core.view.WindowInsetsCompat
import dev.octoshrimpy.quik.camerapill.CutoutRect

object DisplayCutoutSource {

    private const val TAG = "NullaCutout"

    fun boundingRects(view: View, insets: WindowInsetsCompat): List<CutoutRect> {
        val fromInsets = insets.displayCutout?.boundingRects
            ?.map { CutoutRect(it.left, it.top, it.right, it.bottom) }
            .orEmpty()
        if (fromInsets.isNotEmpty()) return fromInsets

        val rootInsets = ViewCompatSafe.rootInsets(view)
        val fromRoot = rootInsets?.displayCutout?.boundingRects
            ?.map { CutoutRect(it.left, it.top, it.right, it.bottom) }
            .orEmpty()
        if (fromRoot.isNotEmpty()) return fromRoot

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val displayCutout = view.context.display?.cutout
            val fromDisplay = displayCutout?.boundingRects
                ?.map { CutoutRect(it.left, it.top, it.right, it.bottom) }
                .orEmpty()
            if (fromDisplay.isNotEmpty()) return fromDisplay
        }

        return emptyList()
    }

    fun logCutoutAndPlacement(
        rects: List<CutoutRect>,
        overlayOriginX: Int,
        overlayOriginY: Int,
        overlayWidth: Int,
        placement: dev.octoshrimpy.quik.camerapill.CameraCutoutPlacement,
    ) {
        Log.d(
            TAG,
            "cutoutRects=$rects overlayOrigin=($overlayOriginX,$overlayOriginY) " +
                "overlayWidth=$overlayWidth showRing=${placement.showRing} " +
                "ringCenterOverlay=(${placement.centerXInOverlay},${placement.centerYInOverlay}) " +
                "ringDiameter=${placement.ringDiameterPx} cutout=${placement.cutout}",
        )
    }
}

/** Évite une dépendance circulaire sur ViewCompat dans les tests unitaires domaine. */
private object ViewCompatSafe {
    fun rootInsets(view: View): WindowInsetsCompat? {
        val root = view.rootView ?: return null
        return androidx.core.view.ViewCompat.getRootWindowInsets(root)
    }
}