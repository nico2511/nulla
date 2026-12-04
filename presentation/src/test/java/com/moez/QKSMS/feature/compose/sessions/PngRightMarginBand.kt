/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/**
 * Bande droite du PNG (16dp ≈ 48px à xxhdpi sur 1080px) : doit rester fond papier
 * sur les lignes où le fil contient du texte.
 */
object PngRightMarginBand {

    const val SCREEN_W = 1080
    const val MARGIN_PX = 48
    /** Sous la barre d’outils compose (ne pas confondre avec le fil). */
    const val THREAD_SCAN_Y_MIN = 220
    /** Au-dessus du dock de saisie. */
    const val DOCK_SCAN_EXCLUDE_PX = 200
    val bandStartX: Int get() = SCREEN_W - MARGIN_PX

    data class Violation(val x: Int, val y: Int, val pixel: Int)

    interface PixelSource {
        fun width(): Int
        fun height(): Int
        fun argbAt(x: Int, y: Int): Int
    }

    fun violationsOnTextRows(source: PixelSource, bg: Int = cornerBackground(source)): List<Violation> {
        val out = ArrayList<Violation>()
        val contentScanEnd = bandStartX - 8
        val yMax = (source.height() - DOCK_SCAN_EXCLUDE_PX).coerceAtLeast(THREAD_SCAN_Y_MIN + 1)
        for (y in THREAD_SCAN_Y_MIN until yMax) {
            var hasInk = false
            for (x in 120 until contentScanEnd step 4) {
                if (isThreadTextInk(source.argbAt(x, y), bg)) {
                    hasInk = true
                    break
                }
            }
            if (!hasInk) continue
            for (x in bandStartX until source.width()) {
                val px = source.argbAt(x, y)
                if (isThreadTextInk(px, bg) || isAccentInk(px, bg)) {
                    out.add(Violation(x, y, px))
                    if (out.size >= 20) return out
                }
            }
        }
        return out
    }

    fun isCleanOnTextRows(source: PixelSource): Boolean = violationsOnTextRows(source).isEmpty()

    private fun cornerBackground(source: PixelSource): Int {
        val samples = listOf(
            source.argbAt(8, 8),
            source.argbAt(source.width() - 8, 8),
            source.argbAt(8, source.height() - 8),
        )
        return samples.groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key
    }

    fun bitmapPixelSource(bitmap: Bitmap): PixelSource = object : PixelSource {
        override fun width(): Int = bitmap.width
        override fun height(): Int = bitmap.height
        override fun argbAt(x: Int, y: Int): Int = bitmap.getPixel(x, y)
    }

    fun cornerBackground(bitmap: Bitmap): Int {
        val samples = listOf(
            bitmap.getPixel(8, 8),
            bitmap.getPixel(bitmap.width - 8, 8),
            bitmap.getPixel(8, bitmap.height - 8),
        )
        return samples.groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key
    }

    fun violationsOnTextRows(bitmap: Bitmap, bg: Int = cornerBackground(bitmap)): List<Violation> =
        violationsOnTextRows(bitmapPixelSource(bitmap), bg)

    fun isCleanOnTextRows(bitmap: Bitmap): Boolean = violationsOnTextRows(bitmap).isEmpty()

    private fun isBackground(pixel: Int, bg: Int): Boolean {
        if (pixel == bg) return true
        val dr = abs(Color.red(pixel) - Color.red(bg))
        val dg = abs(Color.green(pixel) - Color.green(bg))
        val db = abs(Color.blue(pixel) - Color.blue(bg))
        return dr + dg + db <= 24
    }

    /** Glyphes / libellés du fil (exclut fond papier et barre d’outils claire). */
    private fun isThreadTextInk(pixel: Int, bg: Int): Boolean {
        if (isBackground(pixel, bg)) return false
        val lum = Color.red(pixel) + Color.green(pixel) + Color.blue(pixel)
        val bgLum = Color.red(bg) + Color.green(bg) + Color.blue(bg)
        return lum + 200 <= bgLum
    }

    /** Boutons pleins (Copier, pastilles) dans la marge. */
    private fun isAccentInk(pixel: Int, bg: Int): Boolean {
        if (isBackground(pixel, bg)) return false
        val lum = Color.red(pixel) + Color.green(pixel) + Color.blue(pixel)
        return lum in 120..680 && !isThreadTextInk(pixel, bg)
    }
}