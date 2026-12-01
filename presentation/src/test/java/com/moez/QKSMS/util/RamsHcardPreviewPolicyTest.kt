/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.RamsHcardPreviewPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class RamsHcardPreviewPolicyTest {

    private fun msg(
        id: Long,
        unread: Boolean = false,
        fromMe: Boolean = false,
    ) = RamsHcardPreviewPolicy.MessageInput(
        messageId = id,
        fromMe = fromMe,
        unreadIncoming = unread && !fromMe,
        dateMillis = id,
        body = "m$id",
    )

    @Test
    fun preferThreeUnreadNewest() {
        val list = listOf(
            msg(1),
            msg(2, unread = true),
            msg(3, unread = true),
            msg(4, unread = true),
            msg(5, unread = true),
        )
        val picked = RamsHcardPreviewPolicy.select(list)
        assertEquals(listOf(3L, 4L, 5L), picked.map { it.messageId })
    }

    @Test
    fun fallbackToLastThreeWhenNoUnread() {
        val list = listOf(msg(1), msg(2), msg(3), msg(4), msg(5))
        val picked = RamsHcardPreviewPolicy.select(list)
        assertEquals(listOf(3L, 4L, 5L), picked.map { it.messageId })
    }

    @Test
    fun maxThree() {
        val list = (1L..10L).map { msg(it, unread = true) }
        assertEquals(3, RamsHcardPreviewPolicy.select(list).size)
    }
}