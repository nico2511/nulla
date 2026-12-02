/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.model.Conversation

/**
 * Décide si [ComposeActivity] doit se fermer après une émission Realm « invalide »,
 * sans réagir aux états transitoires avant le premier objet valide.
 */
object ComposeConversationGate {

    data class Decision(
        val finish: Boolean,
        val reason: String?,
    )

    fun evaluate(
        conversation: Conversation,
        everValidForSession: Boolean,
        lookupExists: Boolean,
    ): Decision = evaluate(
        conversationId = conversation.id,
        loaded = conversation.isLoaded,
        valid = conversation.isValid,
        everValidForSession = everValidForSession,
        lookupExists = lookupExists,
    )

    fun evaluate(
        conversationId: Long,
        loaded: Boolean,
        valid: Boolean,
        everValidForSession: Boolean,
        lookupExists: Boolean,
    ): Decision {
        if (valid) {
            return Decision(finish = false, reason = null)
        }
        if (!loaded) {
            return Decision(finish = false, reason = null)
        }
        if (everValidForSession) {
            return Decision(
                finish = true,
                reason = "conversation_deleted id=$conversationId",
            )
        }
        if (!lookupExists) {
            return Decision(
                finish = true,
                reason = "conversation_missing id=$conversationId loaded=true valid=false",
            )
        }
        return Decision(finish = false, reason = null)
    }

    fun shouldDeferUserExit(state: ComposeState, intentThreadId: Long): Boolean {
        if (state.selectedMessages > 0 || state.reply != null) return false
        val targetThread = when {
            state.threadId != 0L -> state.threadId
            intentThreadId != 0L -> intentThreadId
            else -> 0L
        }
        if (targetThread == 0L && state.selectedChips.isEmpty()) return false
        val openingThread = targetThread != 0L
        val notReady = state.loading || state.messages == null
        return openingThread && notReady
    }
}

object ComposeFinishDiagnostics {
    fun format(state: ComposeState, flag: String): String {
        val conversation = state.messages?.first
        val messages = state.messages?.second
        val msgCount = when {
            messages == null -> -1
            !messages.isLoaded -> -2
            else -> messages.size
        }
        return buildString {
            append("flag=").append(flag)
            append(" threadId=").append(state.threadId)
            append(" loading=").append(state.loading)
            append(" messagesPairNull=").append(state.messages == null)
            if (conversation != null) {
                append(" convLoaded=").append(conversation.isLoaded)
                append(" convValid=").append(conversation.isValid)
                append(" convId=").append(conversation.id)
            } else {
                append(" convNull=true")
            }
            append(" msgCount=").append(msgCount)
            append(" queryEmpty=").append(state.query.isEmpty())
            append(" chips=").append(state.selectedChips.size)
            append(" editing=").append(state.editingMode)
        }
    }
}