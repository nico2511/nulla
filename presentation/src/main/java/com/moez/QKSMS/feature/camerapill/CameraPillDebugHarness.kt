/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import dev.octoshrimpy.quik.BuildConfig
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CameraPillBridgeImpl
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraPillDebugHarness @Inject constructor(
    private val bridge: CameraPillBridgeImpl,
    private val delegate: CameraPillActivityDelegate,
    private val debugPreferences: CameraPillDebugPreferences,
) {

    private val handler = Handler(Looper.getMainLooper())
    private val tickRunnable = object : Runnable {
        override fun run() {
            bridge.tick()
            handler.postDelayed(this, TICK_MS)
        }
    }

    fun isEnabled(): Boolean = BuildConfig.DEBUG

    fun ensureHost(activity: AppCompatActivity) {
        if (!isEnabled()) return
        delegate.attachForDebug(activity)
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    fun runScenario(activity: AppCompatActivity, scenario: CameraPillDebugScenario) {
        if (!isEnabled()) return
        ensureHost(activity)
        handler.removeCallbacks(tickRunnable)
        scenario.apply(bridge)
        handler.post(tickRunnable)
    }

    fun nudgeHoleOffset(activity: AppCompatActivity, deltaX: Int, deltaY: Int) {
        if (!isEnabled()) return
        ensureHost(activity)
        delegate.nudgeDebugCalibration(deltaX, deltaY)
        CameraPillDebugScenario.REST_RING.apply(bridge)
        bridge.tick()
    }

    fun resetHoleOffset(activity: AppCompatActivity) {
        if (!isEnabled()) return
        ensureHost(activity)
        delegate.resetDebugCalibration()
        CameraPillDebugScenario.REST_RING.apply(bridge)
        bridge.tick()
    }

    fun slowAnimationsEnabled(): Boolean = debugPreferences.slowAnimations5x

    fun toggleSlowAnimations(): Boolean {
        if (!isEnabled()) return false
        debugPreferences.slowAnimations5x = !debugPreferences.slowAnimations5x
        return debugPreferences.slowAnimations5x
    }

    fun holeOffsetX(): Int = debugPreferences.offsetX

    fun holeOffsetY(): Int = debugPreferences.offsetY

    fun playFullSequence(activity: AppCompatActivity) {
        if (!isEnabled()) return
        ensureHost(activity)
        handler.removeCallbacksAndMessages(SEQ_TOKEN)
        val steps = sequenceSteps()
        var delay = 0L
        steps.forEach { (waitMs, scenario) ->
            delay += waitMs
            handler.postAtTime(
                { scenario.apply(bridge); bridge.tick() },
                SEQ_TOKEN,
                android.os.SystemClock.uptimeMillis() + delay,
            )
        }
    }

    private fun sequenceSteps(): List<Pair<Long, CameraPillDebugScenario>> {
        val c = CameraPillController
        return listOf(
            400L to CameraPillDebugScenario.REST_RING,
            600L to CameraPillDebugScenario.INCOMING_EXPAND,
            c.EXPAND_MS + 200L to CameraPillDebugScenario.INCOMING_HOLD,
            c.INCOMING_HOLD_MS + 400L to CameraPillDebugScenario.OTP_RECEIVED,
            c.OTP_HOLD_MS / 2 to CameraPillDebugScenario.OTP_COPIED,
            1_200L to CameraPillDebugScenario.REST_RING,
            400L to CameraPillDebugScenario.SENDING,
            1_200L to CameraPillDebugScenario.SENT,
            c.SENT_HOLD_MS + 300L to CameraPillDebugScenario.SEND_FAILED,
            800L to CameraPillDebugScenario.QUICK_REPLY_CARD,
            2_000L to CameraPillDebugScenario.HIDE,
        )
    }

    companion object {
        private const val TICK_MS = 250L
        private val SEQ_TOKEN = Any()
    }
}