/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.dpToPx

class ComposeVoiceRecordTouch(
    private val send: View,
    private val cancelHint: TextView,
    private val onHoldStart: () -> Unit,
    private val onHoldEnd: (cancelled: Boolean) -> Unit,
    private val onTapHint: () -> Unit,
) {

    private val handler = Handler(Looper.getMainLooper())
    private var armed = false
    private var recording = false
    private var downX = 0f
    private var dragCancel = false
    private var downAtMs = 0L

    private val holdDelayMs = 180L
    private val tapMaxMs = 220L

    private val startRunnable = Runnable {
        armed = false
        recording = true
        onHoldStart()
    }

    fun setMicMode(enabled: Boolean) {
        if (!enabled) {
            handler.removeCallbacks(startRunnable)
            armed = false
            recording = false
            send.setOnTouchListener(null)
            return
        }
        val slop = 72.dpToPx(send.context)
        send.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    dragCancel = false
                    armed = true
                    downAtMs = SystemClock.elapsedRealtime()
                    handler.removeCallbacks(startRunnable)
                    handler.postDelayed(startRunnable, holdDelayMs)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (recording) {
                        dragCancel = event.rawX < downX - slop
                        val accent = ContextCompat.getColor(send.context, R.color.accent)
                        val meta = ContextCompat.getColor(send.context, R.color.ramsTextMeta)
                        cancelHint.setTextColor(if (dragCancel) accent else meta)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(startRunnable)
                    val tap = SystemClock.elapsedRealtime() - downAtMs < tapMaxMs
                    when {
                        tap && !recording -> {
                            onTapHint()
                            armed = false
                        }
                        recording -> {
                            onHoldEnd(dragCancel)
                            recording = false
                        }
                        armed -> {
                            armed = false
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }
}