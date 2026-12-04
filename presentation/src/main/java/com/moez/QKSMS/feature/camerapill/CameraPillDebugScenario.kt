/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CameraPillEvent
import dev.octoshrimpy.quik.camerapill.CameraPillBridgeImpl

/** Actions déclenchables depuis Paramètres > À propos (debug). */
enum class CameraPillDebugScenario {
    REST_RING,
    SENDING,
    SENT,
    SEND_FAILED,
    INCOMING_HOLD,
    INCOMING_EXPAND,
    OTP_RECEIVED,
    OTP_COPIED,
    QUICK_REPLY_CARD,
    HIDE,
    ;

    fun expectedPhase(): CameraPillController.Phase = when (this) {
        REST_RING -> CameraPillController.Phase.REST
        SENDING -> CameraPillController.Phase.SENDING
        SENT -> CameraPillController.Phase.SENT
        SEND_FAILED -> CameraPillController.Phase.REST
        INCOMING_HOLD -> CameraPillController.Phase.INCOMING_HOLD
        INCOMING_EXPAND -> CameraPillController.Phase.INCOMING_EXPAND
        OTP_RECEIVED -> CameraPillController.Phase.OTP
        OTP_COPIED -> CameraPillController.Phase.OTP_COPIED
        QUICK_REPLY_CARD -> CameraPillController.Phase.EXPANDED_CARD
        HIDE -> CameraPillController.Phase.REST
    }

    fun apply(bridge: CameraPillBridgeImpl) {
        when (this) {
            REST_RING -> bridge.forceRest()
            SENDING -> bridge.forceDispatch(CameraPillEvent.SendStarted)
            SENT -> {
                bridge.forceDispatch(CameraPillEvent.SendStarted)
                bridge.forceDispatch(CameraPillEvent.SendSucceeded)
            }
            SEND_FAILED -> {
                bridge.forceDispatch(CameraPillEvent.SendStarted)
                bridge.forceRest()
            }
            INCOMING_HOLD -> bridge.forceIncomingHold(
                CameraPillDebugFixtures.MOCK_THREAD_ID,
                CameraPillDebugFixtures.MOCK_INITIALS,
                CameraPillDebugFixtures.MOCK_FIRST_NAME,
                CameraPillDebugFixtures.MOCK_PREVIEW,
            )
            INCOMING_EXPAND -> bridge.forceIncomingExpand(
                CameraPillDebugFixtures.MOCK_THREAD_ID,
                CameraPillDebugFixtures.MOCK_INITIALS,
                CameraPillDebugFixtures.MOCK_FIRST_NAME,
                CameraPillDebugFixtures.MOCK_PREVIEW,
            )
            OTP_RECEIVED -> bridge.forceDispatch(
                CameraPillEvent.IncomingOtp(
                    threadId = CameraPillDebugFixtures.MOCK_THREAD_ID,
                    code = CameraPillDebugFixtures.MOCK_OTP_CODE,
                    fullText = CameraPillDebugFixtures.MOCK_OTP_FULL_TEXT,
                ),
            )
            OTP_COPIED -> {
                bridge.forceDispatch(
                    CameraPillEvent.IncomingOtp(
                        threadId = CameraPillDebugFixtures.MOCK_THREAD_ID,
                        code = CameraPillDebugFixtures.MOCK_OTP_CODE,
                        fullText = CameraPillDebugFixtures.MOCK_OTP_FULL_TEXT,
                    ),
                )
                bridge.forceDispatch(CameraPillEvent.OtpCopied)
            }
            QUICK_REPLY_CARD -> bridge.forceDispatch(
                CameraPillEvent.LongPress(
                    threadId = CameraPillDebugFixtures.MOCK_THREAD_ID,
                    preview = CameraPillDebugFixtures.MOCK_PREVIEW,
                    replyLabel = CameraPillDebugFixtures.MOCK_REPLY_LABEL,
                ),
            )
            HIDE -> {
                bridge.forceDispatch(CameraPillEvent.Dismiss)
                bridge.forceRest()
            }
        }
    }

    fun apply(bridge: CameraPillBridge) {
        require(bridge is CameraPillBridgeImpl) { "debug scenarios need CameraPillBridgeImpl" }
        apply(bridge)
    }
}