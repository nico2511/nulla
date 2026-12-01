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
import kotlin.math.abs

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

  private fun centerY(view: View) = (view.top + view.bottom) / 2

  private fun measureDock(
    activity: Activity,
    setupMultiline: Boolean,
  ): DockMeasure {
    val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
    val attach = root.findViewById<View>(R.id.attach)
    val field = root.findViewById<View>(R.id.messageBackground)
    val send = root.findViewById<View>(R.id.send)
    val message = root.findViewById<View>(R.id.message)
    send.visibility = View.VISIBLE
    root.findViewById<View>(R.id.quoteBar).visibility = View.GONE
    root.findViewById<View>(R.id.messageAttachments).visibility = View.GONE
  if (setupMultiline) {
      (message as android.widget.EditText).setText("Ligne une\nLigne deux\nLigne trois")
    }

    val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
    val height = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST)
    root.measure(width, height)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)

    val slot = activity.resources.getDimensionPixelSize(R.dimen.rams_compose_slot_height)
    val density = activity.resources.displayMetrics.density
    val tolerancePx = (1f * density).toInt()

    return DockMeasure(
      slotPx = slot,
      tolerancePx = tolerancePx,
      attachCenterY = centerY(attach),
      fieldCenterY = centerY(field),
      sendCenterY = centerY(send),
      messageBottom = message.bottom,
      attachBottom = attach.bottom,
      sendBottom = send.bottom,
      attachHeightPx = attach.height,
      sendHeightPx = send.height,
    )
  }

  private fun rootHeight(activity: Activity, setupMultiline: Boolean): Int {
    val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
    val message = root.findViewById<View>(R.id.message)
    root.findViewById<View>(R.id.quoteBar).visibility = View.GONE
    root.findViewById<View>(R.id.messageAttachments).visibility = View.GONE
    if (setupMultiline) {
      (message as android.widget.EditText).setText("Ligne une\nLigne deux\nLigne trois")
    }
    val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
    val height = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST)
    root.measure(width, height)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
    return message.height
  }

  data class DockMeasure(
    val slotPx: Int,
    val tolerancePx: Int,
    val attachCenterY: Int,
    val fieldCenterY: Int,
    val sendCenterY: Int,
    val messageBottom: Int,
    val attachBottom: Int,
    val sendBottom: Int,
    val attachHeightPx: Int,
    val sendHeightPx: Int,
  ) {
    fun singleLineReport(): String =
      "centresY attach=${attachCenterY}px field=${fieldCenterY}px send=${sendCenterY}px " +
        "(Δ attach-field=${abs(attachCenterY - fieldCenterY)}px, attach-send=${abs(attachCenterY - sendCenterY)}px)"

    fun multilineReport(): String =
      "multiline bas message=${messageBottom}px attach=${attachBottom}px send=${sendBottom}px"
  }

  @Test
  fun singleLineDock_attachFieldSend_alignedWithinOneDp() {
    val activityController: ActivityController<Activity> =
        Robolectric.buildActivity(Activity::class.java)
    activityController.setup()
    val activity = activityController.get()
    activity.setTheme(R.style.AppTheme)

    val m = measureDock(activity, setupMultiline = false)
    val messageHeightPx = rootHeight(activity, setupMultiline = false)
    assertTrue(
      "message height ${messageHeightPx}px should be ~slot ${m.slotPx}px",
      abs(messageHeightPx - m.slotPx) <= m.tolerancePx,
    )
    assertEquals(m.singleLineReport(), m.attachBottom, m.messageBottom)
    assertEquals(m.sendBottom, m.messageBottom)
    assertTrue(
      "${m.singleLineReport()} attach/send centres",
      abs(m.attachCenterY - m.sendCenterY) <= m.tolerancePx,
    )
    assertTrue(
      "${m.singleLineReport()} field Δ>${m.tolerancePx}px",
      abs(m.attachCenterY - m.fieldCenterY) <= m.tolerancePx,
    )
    assertEquals(m.slotPx, m.attachHeightPx)
    assertEquals(m.slotPx, m.sendHeightPx)
  }

  @Test
  fun multilineDock_buttonsPinnedToMessageBottom() {
    val activityController: ActivityController<Activity> =
        Robolectric.buildActivity(Activity::class.java)
    activityController.setup()
    val activity = activityController.get()
    activity.setTheme(R.style.AppTheme)

    val m = measureDock(activity, setupMultiline = true)
    assertEquals(m.multilineReport(), m.attachBottom, m.messageBottom)
    assertEquals(m.sendBottom, m.messageBottom)
    assertTrue(m.messageBottom > m.slotPx + m.tolerancePx)
  }

}