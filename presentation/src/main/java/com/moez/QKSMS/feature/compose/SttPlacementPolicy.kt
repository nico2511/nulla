/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.util.Preferences

object SttPlacementPolicy {

    private const val LIST_CLEARANCE_DP = 12

    fun place(
        frame: View,
        messageList: View,
        composeDock: View,
        prefs: Preferences,
        anchorDefault: () -> Unit,
    ) {
        val xPercent = prefs.showSttOffsetX.get()
        val yPercent = prefs.showSttOffsetY.get()
        val hasSaved = xPercent != Float.MAX_VALUE && yPercent != Float.MAX_VALUE &&
            xPercent != Float.MIN_VALUE && yPercent != Float.MIN_VALUE

        if (!hasSaved) {
            frame.translationX = 0f
            frame.translationY = 0f
            anchorDefault()
            return
        }

        val root = (messageList.parent as? View) ?: messageList
        messageList.post {
            frame.x = root.x + (xPercent * root.width)
            frame.y = root.y + (yPercent * root.height)
            val clearance = LIST_CLEARANCE_DP.dpToPx(messageList.context).toFloat()
            val listTop = messageList.y
            val dockTop = composeDock.y
            val sttBottom = frame.y + frame.height
            val overlapsList = sttBottom > listTop - clearance
            val overlapsDock = frame.y + frame.height > dockTop - clearance && frame.y < dockTop + composeDock.height
            if (overlapsList || overlapsDock) {
                prefs.showSttOffsetX.set(Float.MAX_VALUE)
                prefs.showSttOffsetY.set(Float.MAX_VALUE)
                frame.translationX = 0f
                frame.translationY = 0f
                anchorDefault()
            }
        }
    }
}