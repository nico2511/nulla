/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.part

import android.graphics.Outline
import android.os.Build
import android.view.View
import android.view.ViewOutlineProvider
import dev.octoshrimpy.quik.R

object MmsRamsPhotoCorners {

    fun radiusPx(view: View): Float =
        view.resources.getDimension(R.dimen.mms_rams_photo_corner_radius)

    fun mosaicCellRadiusPx(view: View): Float =
        view.resources.getDimension(R.dimen.mms_mosaic_cell_corner_radius)

    fun clipRounded(view: View, radiusPx: Float) {
        if (radiusPx <= 0f) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return
        view.clipToOutline = true
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
            }
        }
        view.invalidateOutline()
    }

    fun clipPhoto(view: View) = clipRounded(view, radiusPx(view))

    fun clipMosaicCell(view: View) = clipRounded(view, mosaicCellRadiusPx(view))
}