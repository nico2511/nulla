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
      contentView: View,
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

      messageList.post {
          frame.x = contentView.x + (xPercent * contentView.width)
          frame.y = contentView.y + (yPercent * contentView.height)
          val clearance = LIST_CLEARANCE_DP.dpToPx(messageList.context).toFloat()
          val listTop = messageList.y
          val sttBottom = frame.y + frame.height
          if (sttBottom > listTop - clearance) {
              prefs.showSttOffsetX.set(Float.MAX_VALUE)
              prefs.showSttOffsetY.set(Float.MAX_VALUE)
              frame.translationX = 0f
              frame.translationY = 0f
              anchorDefault()
          }
      }
  }
}