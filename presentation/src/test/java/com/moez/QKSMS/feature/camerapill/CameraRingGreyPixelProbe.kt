/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max

object CameraRingGreyPixelProbe {

    data class Bounds(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) {
        val centerX: Float get() = (left + right) / 2f
        val centerY: Float get() = (top + bottom) / 2f
        val diameter: Float get() = max(right - left, bottom - top).toFloat()
    }

    /** Pixels du stroke @color/nulla_camera_pill_ring (#381A1A18). */
    fun isProductRingPixel(argb: Int): Boolean {
        val a = Color.alpha(argb)
        if (a < 0x12) return false
        val r = Color.red(argb)
        val g = Color.green(argb)
        val b = Color.blue(argb)
        val lum = (r + g + b) / 3
        return lum in 0x12..0x50 && kotlin.math.abs(r - g) <= 8 && kotlin.math.abs(g - b) <= 8
    }

    fun maxRingRadius(bmp: Bitmap, maxTopY: Int = 220): Float? {
        val bounds = findGreyRingBounds(bmp, maxTopY) ?: return null
        val cx = bounds.centerX
        val cy = bounds.centerY
        var maxR = 0f
        for (y in 0 until maxTopY.coerceAtMost(bmp.height)) {
            for (x in 0 until bmp.width) {
                if (!isProductRingPixel(bmp.getPixel(x, y))) continue
                val dx = x - cx
                val dy = y - cy
                val d = kotlin.math.sqrt((dx * dx + dy * dy).toFloat())
                if (d > maxR) maxR = d
            }
        }
        return if (maxR > 0f) maxR else null
    }

    fun findGreyRingBounds(bmp: Bitmap, maxTopY: Int = 220): Bounds? {
        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxY = Int.MIN_VALUE
        var hits = 0
        for (y in 0 until maxTopY.coerceAtMost(bmp.height)) {
            for (x in 0 until bmp.width) {
                if (!isProductRingPixel(bmp.getPixel(x, y))) continue
                hits++
                if (x < minX) minX = x
                if (y < minY) minY = y
                if (x > maxX) maxX = x
                if (y > maxY) maxY = y
            }
        }
        if (hits < 8 || minX == Int.MAX_VALUE) return null
        return Bounds(minX, minY, maxX, maxY)
    }
}