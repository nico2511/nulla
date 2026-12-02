/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.model.Message
import io.realm.RealmResults
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

class ComposeConversationGateTest {

    @Test
    fun evaluate_transientInvalidBeforeEverValid_waits() {
        val d1 = ComposeConversationGate.evaluate(
            conversationId = 48L,
            loaded = false,
            valid = false,
            everValidForSession = false,
            lookupExists = true,
        )
        assertFalse(d1.finish)

        val d2 = ComposeConversationGate.evaluate(
            conversationId = 48L,
            loaded = true,
            valid = false,
            everValidForSession = false,
            lookupExists = true,
        )
        assertFalse(d2.finish)
        assertNull(d2.reason)
    }

    @Test
    fun evaluate_afterEverValid_invalidFinishesDeleted() {
        val d = ComposeConversationGate.evaluate(
            conversationId = 48L,
            loaded = true,
            valid = false,
            everValidForSession = true,
            lookupExists = false,
        )
        assertTrue(d.finish)
        assertTrue(d.reason!!.contains("conversation_deleted"))
    }

    @Test
    fun evaluate_loadedInvalidAndLookupMissing_finishes() {
        val d = ComposeConversationGate.evaluate(
            conversationId = 99L,
            loaded = true,
            valid = false,
            everValidForSession = false,
            lookupExists = false,
        )
        assertTrue(d.finish)
        assertTrue(d.reason!!.contains("conversation_missing"))
    }

    @Test
    fun evaluate_valid_allowsStream() {
        val d = ComposeConversationGate.evaluate(
            conversationId = 48L,
            loaded = true,
            valid = true,
            everValidForSession = false,
            lookupExists = true,
        )
        assertFalse(d.finish)
    }

    @Test
    fun shouldDeferUserExit_whileLoadingMessagesForThread() {
        val state = ComposeState(
            threadId = 48L,
            loading = true,
            messages = null,
        )
        assertTrue(ComposeConversationGate.shouldDeferUserExit(state, intentThreadId = 48L))
    }

    @Test
    fun shouldDeferUserExit_falseWhenReady() {
        @Suppress("UNCHECKED_CAST")
        val rows = mock(RealmResults::class.java) as RealmResults<Message>
        val state = ComposeState(
            threadId = 48L,
            loading = false,
            messages = mock(dev.octoshrimpy.quik.model.Conversation::class.java) to rows,
        )
        assertFalse(ComposeConversationGate.shouldDeferUserExit(state, intentThreadId = 48L))
    }
}