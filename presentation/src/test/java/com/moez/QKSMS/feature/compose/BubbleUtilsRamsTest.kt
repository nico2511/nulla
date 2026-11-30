package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.R
import org.junit.Assert.assertEquals
import org.junit.Test

class BubbleUtilsRamsTest {

    @Test
    fun bubblesUseUniformRamsShapes() {
        assertEquals(
            R.drawable.message_in_only,
            BubbleUtils.getBubble(emojiOnly = false, canGroupWithPrevious = true, canGroupWithNext = true, isMe = false),
        )
        assertEquals(
            R.drawable.message_out_only,
            BubbleUtils.getBubble(emojiOnly = false, canGroupWithPrevious = false, canGroupWithNext = true, isMe = true),
        )
        assertEquals(R.drawable.message_emoji, BubbleUtils.getBubble(emojiOnly = true, canGroupWithPrevious = false, canGroupWithNext = false, isMe = false))
    }
}