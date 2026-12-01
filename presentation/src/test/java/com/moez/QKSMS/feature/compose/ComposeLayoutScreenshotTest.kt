/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.EditText
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeLayoutScreenshotTest {

  companion object {
    private const val SCREEN_W = 1080
    private const val SCREEN_H = 2400
    val artifactDir: File = File("/opt/cursor/artifacts/screens-0.2.47").apply { mkdirs() }
  }

  @Before
  fun initDaggerForWidgets() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
  }

  private fun prepare(themeRes: Int = R.style.AppTheme): Pair<Activity, ConstraintLayout> {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(themeRes)
    activity.setContentView(R.layout.compose_activity)
    val root = activity.findViewById<ConstraintLayout>(R.id.contentView)
    return activity to root
  }

  private fun layoutFull(root: ConstraintLayout) {
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
  }

  private fun capturePng(root: ConstraintLayout, fileName: String): File {
    val out = File(artifactDir, fileName)
    val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    root.draw(canvas)
    FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    return out
  }

  private fun wireMessageList(root: ConstraintLayout, count: Int) {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    messageList.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
      override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int) =
          object : RecyclerView.ViewHolder(View(parent.context)) {}

      override fun getItemCount() = count

      override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {}
    }
  }

  private fun applyAutomaticSender(root: ConstraintLayout) {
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

  private fun applyNormalReply(root: ConstraintLayout) {
    root.findViewById<View>(R.id.composeBar).visibility = View.VISIBLE
    root.findViewById<View>(R.id.composeInputTray).visibility = View.VISIBLE
    root.findViewById<View>(R.id.noValidRecipients).visibility = View.GONE
    ConstraintSet().apply {
      clone(root)
      connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.composeInputTray, ConstraintSet.TOP, 0)
      applyTo(root)
    }
  }

  private fun assertThreadGeometry(root: ConstraintLayout, scenario: String) {
    val messageList = root.findViewById<View>(R.id.messageList)
    val messageBackground = root.findViewById<View>(R.id.messageBackground)
    val tray = root.findViewById<View>(R.id.composeInputTray)
    val toolbar = root.findViewById<View>(R.id.toolbar)

    assertTrue(
      "$scenario messageList height > 50% screen (was ${messageList.height})",
      messageList.height > SCREEN_H * 0.5f,
    )
    assertTrue(
      "$scenario compose field height < 25% screen (was ${messageBackground.height})",
      messageBackground.height < SCREEN_H * 0.25f,
    )
    val density = root.resources.displayMetrics.density
    when {
      tray.visibility == View.VISIBLE ->
        assertEquals("$scenario dock pinned to bottom", root.height, tray.bottom)
      else -> {
        val footer = root.findViewById<View>(R.id.noValidRecipients)
        val footerMarginBottom = (12f * density).toInt()
        assertEquals(
          "$scenario footer pinned to bottom",
          root.height,
          footer.bottom + footerMarginBottom,
        )
      }
    }
    assertTrue(
      "$scenario messageList below toolbar",
      messageList.top >= toolbar.bottom,
    )
  }

  @Test
  fun scenarioA_normalThread_tenMessages() {
    val (_, root) = prepare()
    applyNormalReply(root)
    wireMessageList(root, count = 10)
    layoutFull(root)
    capturePng(root, "a_normal_10messages.png")
    assertThreadGeometry(root, "A")
  }

  @Test
  fun scenarioB_automaticSender() {
    val (_, root) = prepare()
    applyAutomaticSender(root)
    wireMessageList(root, count = 10)
    layoutFull(root)
    capturePng(root, "b_automatic_sender.png")
    assertThreadGeometry(root, "B")
  }

  @Test
  fun scenarioC_normalThread_multilineDraft() {
    val (_, root) = prepare()
    applyNormalReply(root)
    wireMessageList(root, count = 10)
    root.findViewById<EditText>(R.id.message).setText(
      "Ligne une\nLigne deux\nLigne trois",
    )
    layoutFull(root)
    capturePng(root, "c_multiline_draft.png")
    assertThreadGeometry(root, "C")
    val field = root.findViewById<View>(R.id.messageBackground)
    assertTrue("multiline draft still compact dock", field.height < SCREEN_H * 0.25f)
  }

  @Test
  fun scenarioD_graphiteTheme() {
    val (_, root) = prepare(R.style.AppTheme_Black)
    applyNormalReply(root)
    wireMessageList(root, count = 10)
    layoutFull(root)
    capturePng(root, "d_graphite_theme.png")
    assertThreadGeometry(root, "D")
  }
}