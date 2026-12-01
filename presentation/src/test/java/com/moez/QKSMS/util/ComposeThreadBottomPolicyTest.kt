/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.ComposeThreadBottomPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeThreadBottomPolicyTest {

    @Test fun bottomIndexIsLast() {
        assertEquals(9, ComposeThreadBottomPolicy.bottomAdapterPosition(10))
    }

    @Test fun atBottomWhenLastVisible() {
        assertTrue(ComposeThreadBottomPolicy.isAtBottom(lastVisiblePosition = 9, itemCount = 10))
        assertFalse(ComposeThreadBottomPolicy.isAtBottom(lastVisiblePosition = 5, itemCount = 10))
    }

    @Test fun jumpVisibleWhenMoreThanScreenAway() {
        assertTrue(
            ComposeThreadBottomPolicy.shouldShowJumpToBottom(
                lastCompletelyVisiblePosition = 3,
                itemCount = 20,
                minItemsFromBottom = 5,
            ),
        )
        assertFalse(
            ComposeThreadBottomPolicy.shouldShowJumpToBottom(
                lastCompletelyVisiblePosition = 18,
                itemCount = 20,
                minItemsFromBottom = 5,
            ),
        )
    }

    @Test fun autoScrollOnlyAtBottom() {
        assertTrue(ComposeThreadBottomPolicy.shouldAutoScrollOnNewMessage(userAtBottom = true))
        assertFalse(ComposeThreadBottomPolicy.shouldAutoScrollOnNewMessage(userAtBottom = false))
    }
}