/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.snackbar.Snackbar
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.databinding.MaintenantInboxChromeBinding
import dev.octoshrimpy.quik.model.MaintenantCalmStripPolicy
import dev.octoshrimpy.quik.model.MaintenantCalmTile
import dev.octoshrimpy.quik.model.MaintenantOtpCard
import dev.octoshrimpy.quik.model.MaintenantOtpFormatting
import javax.inject.Inject

class MaintenantInboxChromeBinder @Inject constructor(
    private val context: Context,
    private val colors: Colors,
    private val dateFormatter: DateFormatter,
    private val navigator: Navigator,
) {

    private var activeOtp: MaintenantOtpCard? = null

    fun bind(binding: MaintenantInboxChromeBinding, chrome: MaintenantChrome, snackbarAnchor: android.view.View) {
        bindOtpStack(binding, chrome.otpCards, snackbarAnchor)
        val calmTiles = if (MaintenantCalmStripPolicy.shouldShowCalmStrip(
                chrome.peopleWaiting,
                chrome.otpCards.size,
            )) {
            chrome.calmTiles
        } else {
            emptyList()
        }
        bindCalmStrip(binding, calmTiles)
    }

    private fun bindOtpStack(
        binding: MaintenantInboxChromeBinding,
        cards: List<MaintenantOtpCard>,
        snackbarAnchor: android.view.View,
    ) {
        val stack = binding.otpStack
        val front = cards.firstOrNull()
        activeOtp = front
        stack.root.isVisible = front != null
        if (front == null) {
            return
        }
        stack.otpTitle.text = front.title
        stack.otpInitials.text = front.initials
        stack.otpMeta.text = front.metaLine
        stack.otpCode.text = front.codeDisplay
        stack.otpStackCount.isVisible = front.stackTotal > 1
        stack.otpStackCount.text = "${front.indexOneBased}/${front.stackTotal}"
        stack.otpExpires.text = MaintenantOtpFormatting.expiresLabel(front.expiresInMs)
        val barWidthPx = (104f * context.resources.displayMetrics.density).toInt()
        stack.otpProgress.updateLayoutParams<ViewGroup.LayoutParams> {
            width = (barWidthPx * front.elapsedFraction).toInt().coerceIn(1, barWidthPx)
        }
        stack.otpBackCard.isVisible = !front.behindHint.isNullOrBlank()
        stack.otpBehindText.text = front.behindHint.orEmpty()

        stack.otpCopy.setOnClickListener {
            val code = activeOtp?.code ?: return@setOnClickListener
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("otp", code))
            Snackbar.make(snackbarAnchor, R.string.camera_pill_copied_cd, Snackbar.LENGTH_SHORT).show()
        }
        stack.otpOpen.setOnClickListener {
            val id = activeOtp?.conversationId ?: return@setOnClickListener
            navigator.showConversation(id)
        }
    }

    private fun bindCalmStrip(binding: MaintenantInboxChromeBinding, tiles: List<MaintenantCalmTile>) {
        val strip = binding.calmStrip
        strip.root.isVisible = tiles.isNotEmpty()
        bindCalmTile(
            tileRoot = strip.calmTile0,
            dot = strip.calmTile0Dot,
            name = strip.calmTile0Name,
            meta = strip.calmTile0Meta,
            tile = tiles.getOrNull(0),
        )
        bindCalmTile(
            tileRoot = strip.calmTile1,
            dot = strip.calmTile1Dot,
            name = strip.calmTile1Name,
            meta = strip.calmTile1Meta,
            tile = tiles.getOrNull(1),
        )
    }

    private fun bindCalmTile(
        tileRoot: android.view.View,
        dot: android.view.View,
        name: dev.octoshrimpy.quik.common.widget.QkTextView,
        meta: dev.octoshrimpy.quik.common.widget.QkTextView,
        tile: MaintenantCalmTile?,
    ) {
        tileRoot.isVisible = tile != null
        if (tile == null) {
            return
        }
        name.text = tile.name
        val stamp = tile.lastMessageDate.takeIf { it > 0 }?.let(dateFormatter::getConversationTimestamp).orEmpty()
        meta.text = context.getString(R.string.nulla_maintenant_calm_meta, stamp)
        dot.setBackgroundColor(colors.accentForThread(tile.conversationId))
        tileRoot.setOnClickListener { navigator.showConversation(tile.conversationId) }
    }
}