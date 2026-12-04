/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.feature.compose.part.MmsRamsPhotoCorners

object SessionMosaicPreview {

    fun bind(host: View, imageResIds: List<Int>, caption: String? = null) {
        if (imageResIds.isEmpty()) {
            host.setVisible(false)
            return
        }
        host.setVisible(true)
        (host as? ViewGroup)?.apply {
            clipChildren = true
            clipToPadding = true
        }
        val hero = host.findViewById<ImageView>(R.id.mosaicHero)
        val t1 = host.findViewById<ImageView>(R.id.mosaicThumb1)
        val t2 = host.findViewById<ImageView>(R.id.mosaicThumb2)
        val t3 = host.findViewById<ImageView>(R.id.mosaicThumb3)
        val t4 = host.findViewById<ImageView>(R.id.mosaicThumb4Image)
        val more = host.findViewById<TextView>(R.id.mosaicMoreLabel)
        val thumbs = listOf(t1, t2, t3, t4)
        hero.setImageResource(imageResIds.first())
        MmsRamsPhotoCorners.clipMosaicCell(hero)
        thumbs.forEachIndexed { i, iv ->
            val resIndex = i + 1
            if (resIndex < imageResIds.size) {
                iv.setVisible(true)
                iv.setImageResource(imageResIds[resIndex])
                MmsRamsPhotoCorners.clipMosaicCell(iv)
            } else {
                iv.setVisible(false)
            }
        }
        MmsRamsPhotoCorners.clipMosaicCell(t4)
        val extra = imageResIds.size - 5
        more.setVisible(extra > 0)
        if (extra > 0) more.text = "+$extra"
        host.findViewById<TextView>(R.id.mosaicCaption)?.let { cap ->
            cap.setVisible(!caption.isNullOrBlank())
            if (!caption.isNullOrBlank()) cap.text = caption
        }
    }
}