/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import dev.octoshrimpy.quik.R

object DetectedClipboard {

    fun copy(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("detected", text))
        Toast.makeText(context, R.string.camera_pill_copied_cd, Toast.LENGTH_SHORT).show()
    }

    fun copyOtpCode(context: Context, code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("otp", code))
        Toast.makeText(context, R.string.thread_detected_code_copied, Toast.LENGTH_SHORT).show()
    }
}