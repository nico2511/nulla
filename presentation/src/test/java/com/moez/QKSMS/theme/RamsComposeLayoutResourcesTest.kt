/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.theme

import dev.octoshrimpy.quik.R
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Vérifie que les layouts Rams conversation existent (régression Inflate). */
class RamsComposeLayoutResourcesTest {

  @Test
  fun ramsConversationLayoutsArePackaged() {
    val layouts = listOf(
      R.layout.message_list_item_in,
      R.layout.message_list_item_out,
      R.layout.mms_image_preview_rams,
      R.layout.mms_image_preview_list_item,
      R.layout.thread_detected_card_rams,
      R.layout.conversation_memory_strip,
    )
    layouts.forEach { id ->
      assertNotEquals(0, id)
    }
    assertNotEquals(R.layout.mms_image_preview_rams, R.layout.mms_image_preview_list_item)
  }
}