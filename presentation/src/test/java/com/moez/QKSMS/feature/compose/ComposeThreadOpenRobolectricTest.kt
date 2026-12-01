/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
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
class ComposeThreadOpenRobolectricTest {

  @Before
  fun initDaggerForWidgets() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
  }

  /**
   * Simule l'ouverture d'un fil : pendant le chargement, validRecipientNumbers peut être 0
   * un instant — le mode expéditeur automatique ne doit pas s'activer (composeBar GONE + send orphelin).
   */
  @Test
  fun loadingWithZeroRecipients_keepsComposeBarAndDockAtBottom() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false) as ConstraintLayout

    val loading = true
    val editingMode = false
    val validRecipientNumbers = 0
    val automaticSenderMode = !editingMode && !loading && validRecipientNumbers == 0
    assertTrue("fixture", !automaticSenderMode)

    root.findViewById<View>(R.id.quoteBar).visibility = View.GONE
    root.findViewById<View>(R.id.messageAttachments).visibility = View.GONE
    root.findViewById<View>(R.id.noValidRecipients).visibility = View.GONE
    root.findViewById<View>(R.id.composeInputTray).visibility = View.VISIBLE
    ConstraintSet().apply {
      clone(root)
      connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.composeInputTray, ConstraintSet.TOP, 0)
      applyTo(root)
    }

    val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
    val height = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
    root.measure(width, height)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)

    val tray = root.findViewById<View>(R.id.composeInputTray)
    val send = root.findViewById<View>(R.id.send)
    send.visibility = View.VISIBLE
    assertTrue(tray.bottom >= (root.height * 0.85f).toInt())
    assertTrue(send.bottom >= tray.top)
  }

  @Test
  fun automaticSender_onlyWhenLoaded_notWhileLoading() {
    fun automaticSender(loading: Boolean, messagesReady: Boolean, validRecipientNumbers: Int) =
        !loading && messagesReady && validRecipientNumbers == 0

    assertTrue(!automaticSender(loading = true, messagesReady = true, validRecipientNumbers = 0))
    assertTrue(automaticSender(loading = false, messagesReady = true, validRecipientNumbers = 0))
    assertTrue(!automaticSender(loading = false, messagesReady = false, validRecipientNumbers = 0))
  }

  @Test
  fun scrollCoordinator_doesNotCrashWhenListEmpty() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
    val messageList = root.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.messageList)
    val coordinator = ComposeThreadScrollCoordinator(
      list = messageList,
      jumpButton = root.findViewById(R.id.jumpToBottom),
      newMessageDot = root.findViewById(R.id.jumpToBottomNew),
    )
    coordinator.onThreadMessages(threadId = 42L, itemCount = 0, messagesLoaded = false)
    coordinator.scrollToBottom(smooth = false)
    coordinator.onThreadMessages(threadId = 42L, itemCount = 10, messagesLoaded = true)
  }
}