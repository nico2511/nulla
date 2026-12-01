package dev.octoshrimpy.quik.feature.compose

import org.junit.Assert.assertEquals
import org.junit.Test

class ComposeCounterFormatTest {

    @Test
    fun ramsShowsUsedOver160() {
        assertEquals("0/160", ComposeCounterFormat.format(ramsCompose = true, messages = 1, codeUnitCount = 0, remaining = 160))
        assertEquals("12/160", ComposeCounterFormat.format(ramsCompose = true, messages = 1, codeUnitCount = 12, remaining = 148))
    }
}