/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.recyclerview.widget.RecyclerView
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

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeThreadLayoutRobolectricTest {

  @Before
  fun initDaggerForWidgets() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
  }

  private fun prepareActivity(): Pair<Activity, ConstraintLayout> {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    activity.setContentView(R.layout.compose_activity)
    val root = activity.findViewById<ConstraintLayout>(R.id.contentView)
    return activity to root
  }

  private fun applyAutomaticSenderLayout(root: ConstraintLayout) {
    root.findViewById<View>(R.id.composeBar).visibility = View.GONE
    root.findViewById<View>(R.id.composeInputTray).visibility = View.GONE
    root.findViewById<View>(R.id.composeContextChips).visibility = View.GONE
    root.findViewById<View>(R.id.noValidRecipients).visibility = View.VISIBLE
    ConstraintSet().apply {
      clone(root)
      connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.noValidRecipients, ConstraintSet.TOP, 0)
      applyTo(root)
    }
  }

  private fun applyNormalReplyLayout(root: ConstraintLayout) {
    root.findViewById<View>(R.id.composeBar).visibility = View.VISIBLE
    root.findViewById<View>(R.id.composeInputTray).visibility = View.VISIBLE
    root.findViewById<View>(R.id.noValidRecipients).visibility = View.GONE
    root.findViewById<View>(R.id.quoteBar).visibility = View.GONE
    root.findViewById<View>(R.id.messageAttachments).visibility = View.GONE
    ConstraintSet().apply {
      clone(root)
      connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.composeInputTray, ConstraintSet.TOP, 0)
      applyTo(root)
    }
  }

  private fun wireAdapter(messageList: RecyclerView, itemCount: Int) {
    messageList.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
      override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int) =
          object : RecyclerView.ViewHolder(View(parent.context)) {}

      override fun getItemCount() = itemCount

      override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {}
    }
  }

  private fun measureComposeThread(root: ConstraintLayout) {
    val wSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
  }

  private fun assertMessageListAnchors(
      root: ConstraintLayout,
      modeLabel: String,
      bottomAnchorId: Int,
      itemCount: Int,
  ) {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val toolbar = root.findViewById<View>(R.id.toolbar)
    wireAdapter(messageList, itemCount)
    measureComposeThread(root)

    val params = messageList.layoutParams as ConstraintLayout.LayoutParams
    assertEquals("$modeLabel bottom anchor", bottomAnchorId, params.bottomToTop)
    assertEquals("$modeLabel adapter item count", itemCount, messageList.adapter?.itemCount)

    if (messageList.height > 0) {
      assertTrue(
        "$modeLabel messageList.top below toolbar",
        messageList.top >= toolbar.bottom,
      )
      val footer = root.findViewById<View>(bottomAnchorId)
      assertTrue(
        "$modeLabel messageList.bottom above footer",
        messageList.bottom <= footer.top,
      )
    }
  }

  @Test
  fun automaticSenderLayout_messageListAnchoredAboveFooter() {
    val (_, root) = prepareActivity()
    applyAutomaticSenderLayout(root)
    assertMessageListAnchors(root, "automaticSender", R.id.noValidRecipients, itemCount = 12)
  }

  @Test
  fun normalReplyLayout_messageListAnchoredAboveDock() {
    val (_, root) = prepareActivity()
    applyNormalReplyLayout(root)
    assertMessageListAnchors(root, "normalReply", R.id.composeInputTray, itemCount = 8)
  }
}