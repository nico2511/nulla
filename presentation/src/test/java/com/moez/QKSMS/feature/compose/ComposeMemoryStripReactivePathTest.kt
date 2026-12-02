/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.feature.compose.ondevice.OnDeviceMessageSnapshot
import dev.octoshrimpy.quik.feature.compose.ondevice.OnDeviceMessageSnapshotFactory
import dev.octoshrimpy.quik.model.Message
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Reproduit le chemin vue : snapshots construits depuis les messages du fil.
 */
class ComposeMemoryStripReactivePathTest {

    @Test
    fun emptyListYieldsZeroSnapshots() {
        val batch = OnDeviceMessageSnapshotFactory.fromMessages(emptyList())
        assertEquals(0, batch.messageCount)
        assertEquals(0, batch.snapshots.size)
    }

    @Test
    fun loadedMessagesProduceSnapshots() {
        val msg = Message().apply {
            id = 1L
            threadId = 42L
            body = "code AB12CD34 jusqu'au 30/11 exemple boutique.test"
            type = Message.TYPE_SMS
        }
        val batch = OnDeviceMessageSnapshotFactory.fromMessages(listOf(msg))
        assertEquals(1, batch.messageCount)
        assertEquals(42L, batch.threadId)
        assertEquals(msg.body, batch.snapshots.single().text)
    }
}