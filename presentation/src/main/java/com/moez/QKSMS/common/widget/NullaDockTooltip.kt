/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.widget

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.PopupWindow
import dev.octoshrimpy.quik.databinding.NullaDockTooltipBinding

object NullaDockTooltip {

    fun show(anchor: View, label: CharSequence) {
        val context = anchor.context
        val binding = NullaDockTooltipBinding.inflate(LayoutInflater.from(context))
        binding.dockTooltipText.text = label
        val popup = PopupWindow(
            binding.root,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            false,
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = 8f
            isOutsideTouchable = true
        }
        binding.root.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val xOff = anchor.width / 2 - binding.root.measuredWidth / 2
        val yOff = -anchor.height - binding.root.measuredHeight - 6
        popup.showAsDropDown(anchor, xOff, yOff, Gravity.START)
        anchor.postDelayed({ popup.dismiss() }, 2_500L)
    }
}