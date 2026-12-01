/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeDockAlignmentRobolectricTest {

  @Before
  fun initDaggerForWidgets() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
  }

  @Test
  fun singleLineDock_attachFieldSend_shareTopAndBottom() {
    val activityController: ActivityController<Activity> =
        Robolectric.buildActivity(Activity::class.java)
    activityController.setup()
    val activity = activityController.get()
    activity.setTheme(R.style.AppTheme)

    val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
    val attach = root.findViewById<View>(R.id.attach)
    val field = root.findViewById<View>(R.id.messageBackground)
    val send = root.findViewById<View>(R.id.send)
    val message = root.findViewById<View>(R.id.message)
    send.visibility = View.VISIBLE
    root.findViewById<View>(R.id.quoteBar).visibility = View.GONE
    root.findViewById<View>(R.id.messageAttachments).visibility = View.GONE

    val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
    val height = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST)
    root.measure(width, height)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)

    val slot = activity.resources.getDimensionPixelSize(R.dimen.rams_compose_slot_height)
    assertEquals(attach.bottom, message.bottom)
    assertEquals(send.bottom, message.bottom)
    assertEquals(attach.top, send.top)
    assertEquals(attach.bottom, send.bottom)
    assertEquals(slot, attach.height)
    assertEquals(slot, send.height)
    assertTrue(message.height >= slot)
  }
}