/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.setVisible

object SessionMosaicPreview {

    fun bind(host: View, imageResIds: List<Int>, caption: String? = null) {
        if (imageResIds.isEmpty()) {
            host.setVisible(false)
            return
        }
        host.setVisible(true)
        val hero = host.findViewById<ImageView>(R.id.mosaicHero)
        val t1 = host.findViewById<ImageView>(R.id.mosaicThumb1)
        val t2 = host.findViewById<ImageView>(R.id.mosaicThumb2)
        val t3 = host.findViewById<ImageView>(R.id.mosaicThumb3)
        val t4 = host.findViewById<ImageView>(R.id.mosaicThumb4Image)
        val more = host.findViewById<TextView>(R.id.mosaicMoreLabel)
        val thumbs = listOf(t1, t2, t3, t4)
        hero.setImageResource(imageResIds.first())
        thumbs.forEachIndexed { i, iv ->
            val resIndex = i + 1
            if (resIndex < imageResIds.size) {
                iv.setVisible(true)
                iv.setImageResource(imageResIds[resIndex])
            } else {
                iv.setVisible(false)
            }
        }
        val extra = imageResIds.size - 5
        more.setVisible(extra > 0)
        if (extra > 0) more.text = "+$extra"
        host.findViewById<TextView>(R.id.mosaicCaption)?.let { cap ->
            cap.setVisible(!caption.isNullOrBlank())
            if (!caption.isNullOrBlank()) cap.text = caption
        }
    }
}