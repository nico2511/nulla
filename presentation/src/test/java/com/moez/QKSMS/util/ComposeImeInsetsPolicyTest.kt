package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.ComposeImeInsetsPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class ComposeImeInsetsPolicyTest {

    @Test
    fun composePadding_constants() {
        assertEquals(12f, ComposeImeInsetsPolicy.ROOT_BOTTOM_BASE_DP)
        assertEquals(12f, ComposeImeInsetsPolicy.MESSAGE_LIST_PADDING_IDLE_DP)
        assertEquals(8f, ComposeImeInsetsPolicy.MESSAGE_LIST_PADDING_IME_DP)
    }
}