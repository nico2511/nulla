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
package dev.octoshrimpy.quik.feature.compose.part

import android.content.Context
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.base.QkViewHolder
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.widget.BubbleImageView
import dev.octoshrimpy.quik.databinding.MmsImagePreviewListItemBinding
import dev.octoshrimpy.quik.databinding.MmsImagePreviewRamsBinding
import dev.octoshrimpy.quik.extensions.isImage
import dev.octoshrimpy.quik.extensions.isVideo
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import dev.octoshrimpy.quik.util.GlideApp
import dev.octoshrimpy.quik.util.tryOrNull
import timber.log.Timber
import javax.inject.Inject

class ImageBinder @Inject constructor(colors: Colors, private val context: Context) : PartBinder() {

    override val partLayout
        get() = if (ThreadChrome.RAMS_EV_GRID) {
            R.layout.mms_image_preview_rams
        } else {
            R.layout.mms_image_preview_list_item
        }
    override var theme = colors.theme()

    override fun canBindPart(part: MmsPart) = part.isImage() || part.isVideo()

    override fun bindPart(
        holder: QkViewHolder,
        part: MmsPart,
        message: Message,
        canGroupWithPrevious: Boolean,
        canGroupWithNext: Boolean,
    ) {
        runCatching {
            bindPartInternal(holder, part, message, canGroupWithPrevious, canGroupWithNext)
        }.onFailure { error -> Timber.w(error, "MMS image bind failed partId=%s", part.id) }
    }

    private fun bindPartInternal(
        holder: QkViewHolder,
        part: MmsPart,
        message: Message,
        canGroupWithPrevious: Boolean,
        canGroupWithNext: Boolean,
    ) {
        val thumbnail: BubbleImageView
        val videoOverlay: android.view.View
        if (ThreadChrome.RAMS_EV_GRID) {
            val binding = MmsImagePreviewRamsBinding.bind(holder.itemView)
            thumbnail = binding.thumbnail
            videoOverlay = binding.video
            thumbnail.bubbleStyle = BubbleImageView.Style.ONLY
            MmsRamsPhotoCorners.clipPhoto(thumbnail)
            MmsRamsPhotoCorners.clipPhoto(holder.itemView)
        } else {
            val binding = MmsImagePreviewListItemBinding.bind(holder.itemView)
            thumbnail = binding.thumbnail
            videoOverlay = binding.video
        }
        videoOverlay.setVisible(part.isVideo())
        holder.itemView.setOnClickListener { clicks.onNext(part.id) }

        if (!ThreadChrome.RAMS_EV_GRID) {
            thumbnail.bubbleStyle = when {
                !canGroupWithPrevious && canGroupWithNext -> if (message.isMe()) BubbleImageView.Style.OUT_FIRST else BubbleImageView.Style.IN_FIRST
                canGroupWithPrevious && canGroupWithNext -> if (message.isMe()) BubbleImageView.Style.OUT_MIDDLE else BubbleImageView.Style.IN_MIDDLE
                canGroupWithPrevious && !canGroupWithNext -> if (message.isMe()) BubbleImageView.Style.OUT_LAST else BubbleImageView.Style.IN_LAST
                else -> BubbleImageView.Style.ONLY
            }
        }

        tryOrNull(true) {
            GlideApp.with(context).load(part.getUri()).fitCenter().into(thumbnail)
        }
    }

}