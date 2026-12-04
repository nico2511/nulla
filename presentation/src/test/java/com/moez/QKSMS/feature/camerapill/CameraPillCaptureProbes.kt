/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object CameraPillCaptureProbes {

    private val PAPER = Color.parseColor("#F7F6F2")
    private val INK = Color.parseColor("#1A1A18")

    fun viewRectInAncestor(view: View, ancestor: View): Rect {
        val child = IntArray(2)
        val parent = IntArray(2)
        view.getLocationInWindow(child)
        ancestor.getLocationInWindow(parent)
        return Rect(
            child[0] - parent[0],
            child[1] - parent[1],
            child[0] - parent[0] + view.width,
            child[1] - parent[1] + view.height,
        )
    }

    fun contrastRatio(c1: Int, c2: Int): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun hasIconPixels(
        bitmap: Bitmap,
        iconBounds: Rect,
        capsuleInkColor: Int = INK,
        minContrast: Double = 3.0,
    ): Boolean {
        if (iconBounds.width() <= 0 || iconBounds.height() <= 0) return false
        val left = iconBounds.left.coerceIn(0, bitmap.width - 1)
        val top = iconBounds.top.coerceIn(0, bitmap.height - 1)
        val right = iconBounds.right.coerceIn(left + 1, bitmap.width)
        val bottom = iconBounds.bottom.coerceIn(top + 1, bitmap.height)
        for (y in top until bottom) {
            for (x in left until right) {
                val c = bitmap.getPixel(x, y)
                if (Color.alpha(c) < 48) continue
                if (colorNear(c, capsuleInkColor, 24)) continue
                if (contrastRatio(c, capsuleInkColor) >= minContrast) return true
            }
        }
        return false
    }

    fun glyphsIntersectHoleSafe(bitmap: Bitmap, overlay: CameraPillOverlay, safe: RectF): Boolean {
        val safeRect = Rect(
            safe.left.roundToInt(),
            safe.top.roundToInt(),
            safe.right.roundToInt(),
            safe.bottom.roundToInt(),
        )
        return collectPillContentViews(overlay).any { view ->
            val bounds = viewRectInAncestor(view, overlay)
            val scan = Rect()
            if (!scan.setIntersect(bounds, safeRect)) return@any false
            glyphPixelsInRect(bitmap, scan)
        }
    }

    fun renderViewToBitmap(view: View, backgroundColor: Int = INK): Bitmap {
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(backgroundColor)
        val drawable = (view as? android.widget.ImageView)?.drawable
        if (drawable != null) {
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
        } else {
            view.draw(canvas)
        }
        return bmp
    }

  private fun glyphPixelsInRect(bitmap: Bitmap, rect: Rect): Boolean {
        val left = rect.left.coerceIn(0, bitmap.width - 1)
        val top = rect.top.coerceIn(0, bitmap.height - 1)
        val right = rect.right.coerceIn(left + 1, bitmap.width)
        val bottom = rect.bottom.coerceIn(top + 1, bitmap.height)
        for (y in top until bottom) {
            for (x in left until right) {
                val c = bitmap.getPixel(x, y)
                if (Color.alpha(c) < 80) continue
                if (colorNear(c, PAPER, 24)) continue
                if (colorNear(c, INK, 18)) continue
                if (colorNear(c, Color.BLACK, 40)) continue
                return true
            }
        }
        return false
    }

    fun holeSafeZoneHasContentPixels(
        bitmap: Bitmap,
        safe: RectF,
        allowGreyRing: Boolean,
    ): Boolean {
        if (safe.isEmpty) return false
        val left = safe.left.roundToInt().coerceIn(0, bitmap.width - 1)
        val top = safe.top.roundToInt().coerceIn(0, bitmap.height - 1)
        val right = safe.right.roundToInt().coerceIn(left + 1, bitmap.width)
        val bottom = safe.bottom.roundToInt().coerceIn(top + 1, bitmap.height)
        for (y in top until bottom) {
            for (x in left until right) {
                if (isAllowedHolePixel(bitmap.getPixel(x, y), allowGreyRing)) continue
                return true
            }
        }
        return false
    }

    fun collectPillContentViews(overlay: CameraPillOverlay): List<View> {
        val root = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTouch) ?: return emptyList()
        return walkVisibleContent(root)
    }

    private fun walkVisibleContent(view: View): List<View> {
        if (!view.isShown || view.width <= 0 || view.height <= 0) return emptyList()
        if (view is TextView || view.javaClass.simpleName.contains("ImageView", ignoreCase = true)) {
            return listOf(view)
        }
        if (view !is android.view.ViewGroup) return emptyList()
        return (0 until view.childCount).flatMap { walkVisibleContent(view.getChildAt(it)) }
    }

    fun contentIntersectsHole(overlay: CameraPillOverlay, safe: RectF): Boolean {
        val safeRect = Rect(
            safe.left.roundToInt(),
            safe.top.roundToInt(),
            safe.right.roundToInt(),
            safe.bottom.roundToInt(),
        )
        return collectPillContentViews(overlay).any { view ->
            Rect.intersects(safeRect, viewRectInAncestor(view, overlay))
        }
    }

    private fun isAllowedHolePixel(c: Int, allowGreyRing: Boolean): Boolean {
        if (Color.alpha(c) < 40) return true
        if (colorNear(c, PAPER, 28)) return true
        if (colorNear(c, Color.BLACK, 40)) return true
        if (allowGreyRing && isGreyRingPixel(c)) return true
        return false
    }

    private fun isGreyRingPixel(c: Int): Boolean {
        val a = Color.alpha(c)
        if (a < 30 || a > 120) return false
        val r = Color.red(c)
        val g = Color.green(c)
        val b = Color.blue(c)
        return abs(r - g) < 12 && abs(g - b) < 12 && r in 20..60
    }

    private fun colorNear(c: Int, target: Int, tolerance: Int): Boolean {
        return abs(Color.red(c) - Color.red(target)) <= tolerance &&
            abs(Color.green(c) - Color.green(target)) <= tolerance &&
            abs(Color.blue(c) - Color.blue(target)) <= tolerance
    }

    private fun relativeLuminance(c: Int): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = ch(Color.red(c))
        val g = ch(Color.green(c))
        val b = ch(Color.blue(c))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}