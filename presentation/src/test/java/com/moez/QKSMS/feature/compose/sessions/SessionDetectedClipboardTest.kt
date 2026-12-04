/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.feature.compose.DetectedClipboard
import dev.octoshrimpy.quik.model.ondevice.DetectionEntity
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import androidx.test.core.app.ApplicationProvider

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE, application = Application::class)
class SessionDetectedClipboardTest {

    private fun themedContext(): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        return ContextThemeWrapper(base, R.style.AppTheme)
    }

    @Test
    fun otp_tapCard_putsCodeOnClipboard_andShowsToast() {
        val context = themedContext()
        val entity = DetectionEntity(
            kind = Kind.OTP,
            labelKey = "code",
            displayValue = "562814",
            copyPayload = "562814",
            showInThread = true,
            score = 86,
        )
        val card = OnDeviceDetectionEngine.threadCard(1L, listOf(entity))!!
        val host = LayoutInflater.from(context).inflate(R.layout.thread_session_detected_compact, null)
        SessionDetectedCompact.bind(host, card, accent = 0xFF2457C5.toInt())
        host.findViewById<View>(R.id.sessionDetectedRoot).performClick()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("562814", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertEquals(context.getString(R.string.thread_detected_code_copied), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun otp_copyButtonHidden() {
        val context = themedContext()
        val entity = DetectionEntity(
            kind = Kind.OTP,
            labelKey = "code",
            displayValue = "562814",
            copyPayload = "562814",
            showInThread = true,
            score = 86,
        )
        val card = OnDeviceDetectionEngine.threadCard(1L, listOf(entity))!!
        val host = LayoutInflater.from(context).inflate(R.layout.thread_session_detected_compact, null)
        SessionDetectedCompact.bind(host, card, accent = 0xFF2457C5.toInt())
        assertEquals(View.GONE, host.findViewById<View>(R.id.sessionDetectedAdd).visibility)
    }

    @Test
    fun detected_clipboard_helper() {
        val context = themedContext()
        DetectedClipboard.copy(context, "998877")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("998877", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }
}