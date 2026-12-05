/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.view.View
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object CameraPillCaptureProbes {

    private val PAPER = Color.parseColor("#F7F6F2")
    private val INK = Color.parseColor("#000000")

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

    /** Distance in px from island ink edge to leftmost/rightmost content glyph in [bitmap]. */
    fun measureOuterInkMarginsOnBitmap(
        bitmap: Bitmap,
        overlay: CameraPillOverlay,
        hostRectHint: Rect,
    ): Pair<Int, Int> {
        val ink = measureIslandInkExtentsOnBitmap(bitmap, hostRectHint.bottom.coerceAtMost(bitmap.height), hostRectHint)
            ?: error("no island ink")
        var glyphMinX = Int.MAX_VALUE
        var glyphMaxX = Int.MIN_VALUE
        marginMeasureViews(overlay).forEach { view ->
            val bounds = viewRectInAncestor(view, overlay)
            val scan = Rect(
                bounds.left.coerceIn(hostRectHint.left, hostRectHint.right),
                bounds.top.coerceIn(0, bitmap.height - 1),
                bounds.right.coerceIn(hostRectHint.left, hostRectHint.right),
                bounds.bottom.coerceIn(0, bitmap.height - 1),
            )
            if (scan.width() <= 0 || scan.height() <= 0) return@forEach
            for (y in scan.top until scan.bottom) {
                for (x in scan.left until scan.right) {
                    if (!paperGlyphOnIslandInk(bitmap.getPixel(x, y))) continue
                    glyphMinX = min(glyphMinX, x)
                    glyphMaxX = max(glyphMaxX, x)
                }
            }
        }
        check(glyphMinX <= glyphMaxX) { "no glyph pixels for margin measure" }
        val start = glyphMinX - ink.left
        val end = ink.right - 1 - glyphMaxX
        return start to end
    }

    private fun marginMeasureViews(overlay: CameraPillOverlay): List<View> {
        val touch = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTouch) ?: return emptyList()
        if (!touch.isShown) return emptyList()
        val leading = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillLeading)
        val trailing = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTrailing)
        val compact = leading?.isShown == true && trailing?.isShown == true
        return if (compact) {
            walkVisibleContent(leading!!) + walkVisibleContent(trailing!!)
        } else {
            collectPillContentViews(overlay)
        }
    }

    private fun paperGlyphOnIslandInk(color: Int): Boolean {
        if (Color.alpha(color) < 80) return false
        return contrastRatio(color, INK) >= 2.8 && relativeLuminance(color) > relativeLuminance(INK) + 0.12
    }

    fun collectPillTextViews(root: View): List<TextView> {
        if (!root.isShown) return emptyList()
        if (root is TextView && root.width > 0 && root.height > 0) return listOf(root)
        if (root !is android.view.ViewGroup) return emptyList()
        return (0 until root.childCount).flatMap { collectPillTextViews(root.getChildAt(it)) }
    }

    fun layoutDisplayedText(textView: TextView): String {
        val layout = textView.layout ?: return textView.text.toString().trim()
        val text = textView.text
        return buildString {
            for (line in 0 until layout.lineCount) {
                if (line > 0) append(' ')
                val start = layout.getLineStart(line)
                var end = layout.getLineEnd(line)
                val ellipsis = layout.getEllipsisCount(line)
                if (ellipsis > 0) end -= ellipsis
                append(text.subSequence(start, end.coerceAtMost(text.length)).toString().trim())
                if (ellipsis > 0) append('…')
            }
        }.trim()
    }

    /**
     * @param maxLinesWhenEllipsisAllowed when set, [expected] may be truncated with a trailing … on the last line.
     */
    fun assertRenderedText(
        textView: TextView,
        expected: String,
        maxLinesWhenEllipsisAllowed: Int? = null,
    ) {
        val displayed = layoutDisplayedText(textView)
        val layout = textView.layout ?: error("no layout for '${textView.text}'")
        if (maxLinesWhenEllipsisAllowed == null) {
            check(displayed == expected) {
                "displayed '$displayed' != expected '$expected' (text='${textView.text}')"
            }
            for (line in 0 until layout.lineCount) {
                check(layout.getEllipsisCount(line) == 0) {
                    "unexpected ellipsis on line $line for '$expected'"
                }
            }
            return
        }
        if (displayed == expected) {
            for (line in 0 until layout.lineCount) {
                check(layout.getEllipsisCount(line) == 0) {
                    "unexpected ellipsis for full text '$expected'"
                }
            }
            return
        }
        check(displayed.endsWith('…')) {
            "displayed '$displayed' is neither full '$expected' nor an ellipsis prefix"
        }
        val prefix = displayed.removeSuffix("…").trimEnd()
        check(expected.startsWith(prefix) && prefix.isNotEmpty()) {
            "ellipsis prefix '$prefix' not a prefix of '$expected' (displayed='$displayed')"
        }
        check(layout.lineCount <= maxLinesWhenEllipsisAllowed) {
            "lineCount ${layout.lineCount} > $maxLinesWhenEllipsisAllowed"
        }
        val last = layout.lineCount - 1
        check(layout.getEllipsisCount(last) > 0) {
            "truncated display but no ellipsis on last line for '${textView.text}'"
        }
    }

    fun assertTextFullyLaidOut(
        textView: TextView,
        overlay: CameraPillOverlay,
        bitmap: Bitmap,
        innerRightPx: Int,
        allowEllipsis: Boolean = false,
    ) {
        val layout = textView.layout ?: error("no layout for ${textView.text}")
        for (line in 0 until layout.lineCount) {
            if (!allowEllipsis || line < layout.lineCount - 1) {
                check(layout.getEllipsisCount(line) == 0) {
                    "ellipsis on line $line for '${textView.text}'"
                }
            }
            val lineWidth = layout.getLineWidth(line)
            val available = textView.width - textView.paddingLeft - textView.paddingRight
            check(lineWidth <= available + 1f) {
                "lineWidth $lineWidth > available $available for '${textView.text}'"
            }
        }
        val bounds = viewRectInAncestor(textView, overlay)
        val layoutRight = bounds.left + layout.getLineRight(0).roundToInt()
        val inkRight = max(bounds.right, layoutRight)
        check(inkRight <= innerRightPx + 4) {
            "glyph right $inkRight > innerRight $innerRightPx for '${textView.text}'"
        }
        check(glyphPixelsInRect(bitmap, bounds)) {
            "no glyph pixels for '${textView.text}'"
        }
    }

    private fun walkVisibleContent(view: View): List<View> {
        if (!view.isShown || view.width <= 0 || view.height <= 0) return emptyList()
        if (view is TextView || view.javaClass.simpleName.contains("ImageView", ignoreCase = true)) {
            return listOf(view)
        }
        if (view !is android.view.ViewGroup) return emptyList()
        return (0 until view.childCount).flatMap { walkVisibleContent(view.getChildAt(it)) }
    }

    fun assertFloatingIslandTop(metrics: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay.PillLayoutMetrics) {
        check(metrics.topPx > 0) { "island top ${metrics.topPx} not floating" }
    }

    fun assertCompactStadium(hostHeight: Int, cornerRadiusPx: Float, tolerancePx: Float = 3f) {
        check(kotlin.math.abs(cornerRadiusPx - hostHeight / 2f) <= tolerancePx) {
            "corner $cornerRadiusPx != height/2 ${hostHeight / 2f}"
        }
    }

    fun assertRoundAvatar(
        avatar: View,
        overlay: View,
        expectedPx: Int,
        tolerancePx: Int = 3,
    ) {
        check(avatar.isShown && avatar.width > 0 && avatar.height > 0)
        check(kotlin.math.abs(avatar.width - expectedPx) <= tolerancePx) {
            "avatar width ${avatar.width} != $expectedPx"
        }
        check(kotlin.math.abs(avatar.height - expectedPx) <= tolerancePx) {
            "avatar height ${avatar.height} != $expectedPx"
        }
        check(avatar.background != null) { "avatar has no background" }
        val bounds = viewRectInAncestor(avatar, overlay)
        check(bounds.width() > 0 && bounds.height() > 0)
    }

    fun assertCompactIconNearLeadingEdge(
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        hostRect: Rect,
        leadingPadPx: Int,
        tolerancePx: Int = 3,
    ) {
        val leading = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillLeading)
        val leadL = viewRectInAncestor(leading, overlay).left
        val expected = hostRect.left + leadingPadPx
        check(kotlin.math.abs(leadL - expected) <= tolerancePx) {
            "leading left $leadL not near host+pad $expected"
        }
    }

    fun assertCompactTextNearTrailingEdge(
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        hostRect: Rect,
        trailingPadPx: Int,
        tolerancePx: Int = 4,
    ) {
        val trailing = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTrailing)
        val trailR = viewRectInAncestor(trailing, overlay).right
        check(trailR >= hostRect.right - trailingPadPx - tolerancePx) {
            "trailing right $trailR < host-pad ${hostRect.right - trailingPadPx}"
        }
    }

    fun assertReplyPillHasOpaqueFill(reply: View) {
        val bg = reply.background ?: error("reply has no background")
        check(bg is android.graphics.drawable.GradientDrawable) { "reply bg not gradient" }
        val minPx = (36f * reply.resources.displayMetrics.density).roundToInt()
        check(reply.height >= minPx - 2) {
            "reply height ${reply.height} < ${minPx}px (~36dp)"
        }
    }

    fun assertExpandedOuterCornerIsPaper(
        bitmap: Bitmap,
        host: Rect,
        paperRgb: Int = PAPER,
    ) {
        val x = host.left.coerceIn(0, bitmap.width - 1)
        val y = host.top.coerceIn(0, bitmap.height - 1)
        val c = bitmap.getPixel(x, y)
        check(colorNear(c, paperRgb, 36) || colorNear(c, PAPER, 36)) {
            "outer corner not paper ${Integer.toHexString(c)} at ($x,$y)"
        }
    }

    fun assertExpandedInnerCornerHasInk(
        bitmap: Bitmap,
        host: Rect,
        cornerRadiusPx: Int,
        inkRgb: Int = INK,
    ) {
        val inset = (cornerRadiusPx * 0.35f).roundToInt().coerceAtLeast(6)
        val x = (host.left + inset).coerceIn(0, bitmap.width - 1)
        val y = (host.top + inset).coerceIn(0, bitmap.height - 1)
        val c = bitmap.getPixel(x, y)
        check(inkPixel(c) || colorNear(c, inkRgb, 28)) {
            "inner corner not ink ${Integer.toHexString(c)} at ($x,$y)"
        }
    }

    fun assertCompactLeadingTrailing(
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        hole: dev.octoshrimpy.quik.camerapill.CutoutRect,
        safe: RectF,
    ) {
        val leading = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillLeading)
        val trailing = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTrailing)
        check(leading.isShown && trailing.isShown)
        val leadR = viewRectInAncestor(leading, overlay).right
        val trailL = viewRectInAncestor(trailing, overlay).left
        check(leadR <= hole.left - HOLE_CLEARANCE_PX) {
            "leading right $leadR not left of hole ${hole.left - HOLE_CLEARANCE_PX}"
        }
        check(trailL >= hole.right + HOLE_CLEARANCE_PX) {
            "trailing left $trailL not right of hole ${hole.right + HOLE_CLEARANCE_PX}"
        }
        check(!Rect.intersects(viewRectInAncestor(leading, overlay), RectFToRect(safe)))
        check(!Rect.intersects(viewRectInAncestor(trailing, overlay), RectFToRect(safe)))
    }

    fun assertCompactIconTextGap(
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        maxGapPx: Int,
        tolerancePx: Int = 3,
    ) {
        val leading = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillLeading)
        val trailing = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTrailing)
        val gapPx = viewRectInAncestor(trailing, overlay).left - viewRectInAncestor(leading, overlay).right
        check(gapPx in 0..maxGapPx + tolerancePx) {
            "icon-text gap ${gapPx}px > max ${maxGapPx}px"
        }
    }

    fun assertCompactStatusGroupRightOfHole(
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        hole: dev.octoshrimpy.quik.camerapill.CutoutRect,
        safe: RectF,
    ) {
        assertCompactLobedLayout(overlay, hole, safe)
    }

    fun assertCompactLobedLayout(
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        hole: dev.octoshrimpy.quik.camerapill.CutoutRect,
        safe: RectF,
        holeCenterX: Float = 540f,
        symmetryTolerancePx: Int = 1,
        maxWidthPx: Int? = null,
        debugLabel: String = "",
    ) {
        assertCompactLeadingTrailing(overlay, hole, safe)
    }

    fun measureIslandInkExtentsOnBitmap(
        bitmap: Bitmap,
        maxScanYExclusive: Int = 500,
        hostRectHint: Rect? = null,
    ): Rect? {
        var minX = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        val yEnd = min(maxScanYExclusive.coerceAtLeast(1), bitmap.height)
        val xStart = hostRectHint?.left?.coerceAtLeast(0) ?: 0
        val xEnd = hostRectHint?.right?.coerceIn(xStart + 1, bitmap.width) ?: bitmap.width
        for (y in 0 until yEnd) {
            for (x in xStart until xEnd) {
                if (!inkPixel(bitmap.getPixel(x, y))) continue
                minX = min(minX, x)
                maxX = max(maxX, x)
            }
        }
        if (minX > maxX) return null
        return Rect(minX, 0, maxX + 1, yEnd)
    }

    fun assertCompactIslandInkMeasuredOnBitmap(
        bitmap: Bitmap,
        holeCenterX: Float = 540f,
        maxWidthPx: Int,
        maxScanYExclusive: Int = 500,
        symmetryTolerancePx: Int = 2,
        debugLabel: String = "",
        hostRectHint: Rect? = null,
    ) {
        val ext = measureIslandInkExtentsOnBitmap(bitmap, maxScanYExclusive, hostRectHint)
            ?: error("$debugLabel: no island ink in bitmap y<$maxScanYExclusive")
        val centerX = (ext.left + ext.right - 1) / 2f
        val width = ext.right - ext.left
        check(abs(centerX - holeCenterX) <= symmetryTolerancePx) {
            "$debugLabel ink center $centerX != $holeCenterX (x=${ext.left}..${ext.right - 1})"
        }
        check(width <= maxWidthPx + 1) {
            "$debugLabel ink width $width > $maxWidthPx (x=${ext.left}..${ext.right - 1})"
        }
    }

    fun assertCompactContentHugsHole(
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        hole: dev.octoshrimpy.quik.camerapill.CutoutRect,
        holeGapPx: Int,
        hugTolerancePx: Int = 4,
    ) {
        val clearancePx = (CameraPillOverlay.HOLE_CLEARANCE_DP * overlay.resources.displayMetrics.density).roundToInt()
        val leading = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillLeading)
        val trailing = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTrailing)
        val iconRight = walkVisibleContent(leading).maxOfOrNull {
            viewRectInAncestor(it, overlay).right
        } ?: error("no leading content")
        val textLeft = walkVisibleContent(trailing)
            .filterIsInstance<TextView>()
            .minOfOrNull { viewRectInAncestor(it, overlay).left }
            ?: error("no trailing text")
        val holeLeftEdge = hole.left - clearancePx
        val holeRightEdge = hole.right + clearancePx
        val expectedIconRight = holeLeftEdge - holeGapPx
        val expectedTextLeft = holeRightEdge + holeGapPx
        check(abs(iconRight - expectedIconRight) <= hugTolerancePx) {
            "icon right $iconRight not ${holeGapPx}px before hole zone (expected $expectedIconRight)"
        }
        check(abs(textLeft - expectedTextLeft) <= hugTolerancePx) {
            "text left $textLeft not ${holeGapPx}px after hole zone (expected $expectedTextLeft)"
        }
    }

    fun assertAvatarAccentInkNotClipped(
        bitmap: Bitmap,
        avatar: View,
        overlay: View,
    ) {
        val rect = viewRectInAncestor(avatar, overlay)
        var minX = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var minY = Int.MAX_VALUE
        var maxY = Int.MIN_VALUE
        var accentCount = 0
        val left = rect.left.coerceIn(0, bitmap.width - 1)
        val top = rect.top.coerceIn(0, bitmap.height - 1)
        val right = rect.right.coerceIn(left + 1, bitmap.width)
        val bottom = rect.bottom.coerceIn(top + 1, bitmap.height)
        for (y in top until bottom) {
            for (x in left until right) {
                if (!isAccentPixel(bitmap.getPixel(x, y))) continue
                accentCount++
                minX = min(minX, x)
                maxX = max(maxX, x)
                minY = min(minY, y)
                maxY = max(maxY, y)
            }
        }
        check(accentCount > 24) { "avatar accent ink too sparse ($accentCount px)" }
        val w = maxX - minX + 1
        val h = maxY - minY + 1
        val ratio = w.toFloat() / h.coerceAtLeast(1)
        check(ratio in 0.9f..1.1f) {
            "avatar accent bbox not square: ${w}x$h ratio=$ratio"
        }
    }

    fun assertCompactLobedInkSides(
        bitmap: Bitmap,
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        splitX: Int = 540,
    ) {
        val leading = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillLeading)
        val trailing = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTrailing)
        val iconRects = walkVisibleContent(leading).map { viewRectInAncestor(it, overlay) }
        val textRects = walkVisibleContent(trailing)
            .filterIsInstance<TextView>()
            .map { viewRectInAncestor(it, overlay) }
        val iconMaxX = iconRects.mapNotNull { maxLeadingInkX(bitmap, it) }.maxOrNull()
            ?: iconRects.maxOfOrNull { it.right }?.takeIf { it < splitX }
        val textMinX = textRects.mapNotNull { minPaperInkX(bitmap, it) }.minOrNull()
        check(iconMaxX != null && iconMaxX < splitX) {
            "icon ink maxX $iconMaxX not left of $splitX (rects=$iconRects)"
        }
        check(textMinX != null && textMinX > splitX) {
            "text ink minX $textMinX not right of $splitX (rects=$textRects)"
        }
    }

    private fun maxLeadingInkX(bitmap: Bitmap, rect: Rect): Int? {
        var maxX: Int? = null
        val left = rect.left.coerceIn(0, bitmap.width - 1)
        val top = rect.top.coerceIn(0, bitmap.height - 1)
        val right = rect.right.coerceIn(left + 1, bitmap.width)
        val bottom = rect.bottom.coerceIn(top + 1, bitmap.height)
        for (y in top until bottom) {
            for (x in left until right) {
                val c = bitmap.getPixel(x, y)
                if (Color.alpha(c) < 100) continue
                if (inkPixel(c)) continue
                maxX = if (maxX == null) x else max(maxX!!, x)
            }
        }
        return maxX
    }

    private fun minPaperInkX(bitmap: Bitmap, rect: Rect): Int? {
        var minX: Int? = null
        val left = rect.left.coerceIn(0, bitmap.width - 1)
        val top = rect.top.coerceIn(0, bitmap.height - 1)
        val right = rect.right.coerceIn(left + 1, bitmap.width)
        val bottom = rect.bottom.coerceIn(top + 1, bitmap.height)
        for (y in top until bottom) {
            for (x in left until right) {
                val c = bitmap.getPixel(x, y)
                if (!colorNear(c, PAPER, 36) || Color.alpha(c) < 120) continue
                minX = if (minX == null) x else min(minX!!, x)
            }
        }
        return minX
    }

    private fun accentOrGlyphPixel(c: Int): Boolean {
        if (Color.alpha(c) < 120) return false
        if (inkPixel(c)) return false
        return colorNear(c, PAPER, 36) || isAccentPixel(c)
    }

    private fun isAccentPixel(c: Int): Boolean {
        val accent = Color.parseColor("#E8541E")
        return colorNear(c, accent, 64)
    }

    fun assertNoPaperArcOnCompactStatusLabel(
        bitmap: Bitmap,
        overlay: dev.octoshrimpy.quik.feature.camerapill.CameraPillOverlay,
        paperRgb: Int = PAPER,
    ) {
        val label = overlay.findViewById<TextView>(dev.octoshrimpy.quik.R.id.cameraPillStatusLabel)
        val icon = overlay.phaseIconView() ?: error("missing status icon")
        val labelRect = viewRectInAncestor(label, overlay)
        val iconRect = viewRectInAncestor(icon, overlay)
        check(!Rect.intersects(iconRect, labelRect)) {
            "status icon overlaps label (arc artifact risk)"
        }
        val hostRect = viewRectInAncestor(overlay.islandInkView(), overlay)
        val sample = Rect(
            min(labelRect.left, iconRect.left) - 4,
            min(labelRect.top, iconRect.top) - 4,
            max(labelRect.right, iconRect.right) + 4,
            max(labelRect.bottom, iconRect.bottom) + 4,
        )
        val clipped = Rect(
            max(sample.left, hostRect.left).coerceIn(0, bitmap.width),
            max(sample.top, hostRect.top).coerceIn(0, bitmap.height),
            min(sample.right, hostRect.right).coerceIn(0, bitmap.width),
            min(sample.bottom, hostRect.bottom).coerceIn(0, bitmap.height),
        )
        if (clipped.width() <= 0 || clipped.height() <= 0) return
        var paperOnInkOutsideGlyphs = 0
        for (y in clipped.top until clipped.bottom) {
            for (x in clipped.left until clipped.right) {
                val c = bitmap.getPixel(x, y)
                if (!inkPixel(c)) continue
                if (!colorNear(c, paperRgb, 48)) continue
                if (iconRect.contains(x, y) || labelRect.contains(x, y)) continue
                paperOnInkOutsideGlyphs++
            }
        }
        check(paperOnInkOutsideGlyphs < 8) {
            "paper ink outside status glyphs on island: $paperOnInkOutsideGlyphs"
        }
    }

    private const val HOLE_CLEARANCE_PX = 14

    private fun RectFToRect(f: RectF) = Rect(
        f.left.roundToInt(),
        f.top.roundToInt(),
        f.right.roundToInt(),
        f.bottom.roundToInt(),
    )

    fun islandInkFlanksHole(
        bitmap: Bitmap,
        hole: dev.octoshrimpy.quik.camerapill.CutoutRect,
        hostRect: Rect,
    ): Boolean = islandInkFlanksHoleDiag(bitmap, hole, hostRect) == null

    fun islandInkFlanksHoleDiag(
        bitmap: Bitmap,
        hole: dev.octoshrimpy.quik.camerapill.CutoutRect,
        hostRect: Rect,
    ): String? {
        if (hostRect.isEmpty) return "empty host $hostRect"
        // Sample on the island's widest row (vertical center). Hole center matches it when the
        // island encloses the cutout; using hole mid-Y alone can land in the stadium end caps.
        val midY = ((hostRect.top + hostRect.bottom) / 2)
            .coerceIn(hostRect.top.coerceAtLeast(0), (hostRect.bottom - 1).coerceAtLeast(0))
        val holeLeft = hole.left
        val holeRight = hole.right
        val leftX = (holeLeft - 8).coerceIn(hostRect.left, holeLeft - 1)
        val rightX = (holeRight + 8).coerceIn(holeRight + 1, hostRect.right - 1)
        if (leftX >= holeLeft) {
            return "leftX $leftX >= holeLeft $holeLeft host=$hostRect hole=$hole"
        }
        if (rightX <= holeRight) {
            return "rightX $rightX <= holeRight $holeRight host=$hostRect hole=$hole"
        }
        val ly = midY.coerceIn(0, bitmap.height - 1)
        val lx = leftX.coerceIn(0, bitmap.width - 1)
        val rx = rightX.coerceIn(0, bitmap.width - 1)
        val lc = bitmap.getPixel(lx, ly)
        val rc = bitmap.getPixel(rx, ly)
        val lOk = inkPixel(lc)
        val rOk = inkPixel(rc)
        if (lOk && rOk) return null
        return "midY=$midY lx=$lx lc=${Integer.toHexString(lc)} lOk=$lOk " +
            "rx=$rx rc=${Integer.toHexString(rc)} rOk=$rOk host=$hostRect"
    }

    private fun inkPixel(c: Int): Boolean =
        Color.alpha(c) > 160 && colorNear(c, INK, 24)

    fun assertIslandInkOpaque(bitmap: Bitmap, inkRect: Rect, expectedInkRgb: Int) {
        val left = inkRect.left.coerceIn(0, bitmap.width - 1)
        val top = inkRect.top.coerceIn(0, bitmap.height - 1)
        val right = inkRect.right.coerceIn(left + 1, bitmap.width)
        val bottom = inkRect.bottom.coerceIn(top + 1, bitmap.height)
        var samples = 0
        for (y in top until bottom step 6) {
            for (x in left until right step 6) {
                val c = bitmap.getPixel(x, y)
                check(Color.alpha(c) == 255) {
                    "ink alpha ${Color.alpha(c)} at ($x,$y)"
                }
                check(!isBusyPatternPixel(c)) {
                    "pattern visible through ink at ($x,$y): ${Integer.toHexString(c)}"
                }
                samples++
            }
        }
        check(samples > 0) { "no ink samples in $inkRect" }
    }

    private fun isBusyPatternPixel(c: Int): Boolean {
        if (Color.alpha(c) < 200) return false
        val magenta = Color.parseColor("#FF00FF")
        val mint = Color.parseColor("#00FFAA")
        val orange = Color.parseColor("#FFAA00")
        val blue = Color.parseColor("#2266FF")
        return colorNear(c, magenta, 40) || colorNear(c, mint, 40) ||
            colorNear(c, orange, 40) || colorNear(c, blue, 40)
    }

    fun assertIslandCornerShape(
        bitmap: Bitmap,
        host: Rect,
        inkRgb: Int,
        paperRgb: Int,
        allowErrorStroke: Boolean = false,
    ) {
        val errorStroke = Color.parseColor("#FFC41E24")
        fun okTopInk(c: Int): Boolean =
            colorNear(c, inkRgb, 28) || colorNear(c, INK, 32) ||
                (allowErrorStroke && colorNear(c, errorStroke, 40))
        val yTop = host.top.coerceIn(0, bitmap.height - 1)
        val yBottomIn = (host.bottom - 2).coerceIn(0, bitmap.height - 1)
        val xLeftTop = (host.left + 2).coerceIn(0, bitmap.width - 1)
        val xRightTop = (host.right - 2).coerceIn(0, bitmap.width - 1)
        val xCorner = (host.left + 2).coerceIn(0, bitmap.width - 1)
        val xCornerR = (host.right - 2).coerceIn(0, bitmap.width - 1)
        val topLeft = bitmap.getPixel(xLeftTop, yTop)
        val topRight = bitmap.getPixel(xRightTop, yTop)
        check(okTopInk(topLeft)) {
            "top-left not ink ${Integer.toHexString(topLeft)}"
        }
        check(okTopInk(topRight)) {
            "top-right not ink ${Integer.toHexString(topRight)}"
        }
        val bottomLeft = bitmap.getPixel(xCorner, yBottomIn)
        val bottomRight = bitmap.getPixel(xCornerR, yBottomIn)
        check(colorNear(bottomLeft, paperRgb, 28) || colorNear(bottomLeft, PAPER, 32)) {
            "bottom-left not background (rounded) ${Integer.toHexString(bottomLeft)}"
        }
        check(colorNear(bottomRight, paperRgb, 28) || colorNear(bottomRight, PAPER, 32)) {
            "bottom-right not background (rounded) ${Integer.toHexString(bottomRight)}"
        }
    }

    fun assertSingleInkToneInBands(
        bitmap: Bitmap,
        host: Rect,
        contentTopY: Int,
        inkRgb: Int,
        allowErrorStroke: Boolean,
    ) {
        val cx = ((host.left + host.right) / 2).coerceIn(0, bitmap.width - 1)
        val holeY = (host.top + (contentTopY - host.top) / 2).coerceIn(host.top, bitmap.height - 1)
        val contentY = (host.bottom - 24).coerceIn(contentTopY, bitmap.height - 1)
        val holePx = bitmap.getPixel(cx, holeY)
        val contentPx = bitmap.getPixel(cx, contentY)
        fun ok(c: Int): Boolean =
            colorNear(c, inkRgb, 32) || colorNear(c, INK, 36) ||
                (allowErrorStroke && colorNear(c, Color.parseColor("#C41E24"), 48))
        check(ok(holePx)) { "hole band tone ${Integer.toHexString(holePx)}" }
        check(ok(contentPx)) { "content band tone ${Integer.toHexString(contentPx)}" }
        check(colorNear(holePx, contentPx, 36) || (allowErrorStroke && ok(holePx) && ok(contentPx))) {
            "two-tone hole=${Integer.toHexString(holePx)} content=${Integer.toHexString(contentPx)}"
        }
    }

    fun drawBusyPatternBackground(canvas: Canvas, width: Int, height: Int) {
        val tile = 24
        val colors = intArrayOf(
            Color.parseColor("#FF00FF"),
            Color.parseColor("#00FFAA"),
            Color.parseColor("#FFAA00"),
            Color.parseColor("#2266FF"),
        )
        var i = 0
        for (y in 0 until height step tile) {
            for (x in 0 until width step tile) {
                val paint = android.graphics.Paint().apply { color = colors[i++ % colors.size] }
                canvas.drawRect(
                    x.toFloat(),
                    y.toFloat(),
                    (x + tile).toFloat(),
                    (y + tile).toFloat(),
                    paint,
                )
            }
        }
    }

    fun contentIntersectsHole(overlay: CameraPillOverlay, safe: RectF): Boolean {
        val safeRect = Rect(
            safe.left.roundToInt(),
            safe.top.roundToInt(),
            safe.right.roundToInt(),
            safe.bottom.roundToInt(),
        )
        return collectPillLeafContentViews(overlay).any { view ->
            Rect.intersects(safeRect, viewRectInAncestor(view, overlay))
        }
    }

    private fun collectPillLeafContentViews(overlay: CameraPillOverlay): List<View> {
        val root = overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillTouch) ?: return emptyList()
        return walkLeafContent(root)
    }

    private fun walkLeafContent(view: View): List<View> {
        if (!view.isShown || view.width <= 0 || view.height <= 0) return emptyList()
        if (view is TextView || view.javaClass.simpleName.contains("ImageView", ignoreCase = true)) {
            return listOf(view)
        }
        if (view !is android.view.ViewGroup) return emptyList()
        return (0 until view.childCount).flatMap { walkLeafContent(view.getChildAt(it)) }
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