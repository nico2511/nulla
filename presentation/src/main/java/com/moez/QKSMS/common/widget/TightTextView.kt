/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.common.widget

import android.content.Context
import android.util.AttributeSet
import kotlin.math.ceil

class TightTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : QkTextView(context, attrs) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)

        // Get a non-null copy of the layout, if available. Then ensure we've got multiple lines
        val layout = layout ?: return
        if (layout.lineCount <= 1) {
            return
        }

        val maxLineWidth = (0 until layout.lineCount).maxOfOrNull(layout::getLineWidth) ?: 0f

        var width = ceil(maxLineWidth.toDouble()).toInt() + compoundPaddingLeft + compoundPaddingRight
        val mode = MeasureSpec.getMode(widthMeasureSpec)
        val specLimit = MeasureSpec.getSize(widthMeasureSpec)
        if (mode != MeasureSpec.UNSPECIFIED && width > specLimit) {
            width = specLimit
        }
        val target = when {
            mode == MeasureSpec.EXACTLY -> specLimit
            mode == MeasureSpec.AT_MOST -> minOf(width, measuredWidth, specLimit)
            else -> minOf(width, measuredWidth)
        }
        if (target != measuredWidth) {
            val widthSpec = MeasureSpec.makeMeasureSpec(target, MeasureSpec.EXACTLY)
            super.onMeasure(widthSpec, heightMeasureSpec)
        }
    }

}