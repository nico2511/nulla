/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.widget.AvatarView
import dev.octoshrimpy.quik.feature.compose.sessions.HellobankSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
  sdk = [33],
  qualifiers = "fr-rFR",
  application = android.app.Application::class,
  manifest = Config.NONE,
)
class ComposeSessionFullScreenshotTest {

  companion object {
    private const val SCREEN_W = 1080
    private const val SCREEN_H = 2400
    val artifactDir: File = File("/opt/cursor/artifacts/0.2.59").apply { mkdirs() }
  }

  @Before
  fun initDagger() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
  }

  private fun prepare(themeRes: Int = R.style.AppTheme): Pair<AppCompatActivity, ConstraintLayout> {
    val activity =
      Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
    activity.setTheme(themeRes)
    activity.setContentView(R.layout.compose_activity)
    val root = activity.findViewById<ConstraintLayout>(R.id.contentView)
    return activity to root
  }

  private fun wireSessionsToolbar(root: ConstraintLayout, sessionsSubtitle: String) {
    ThreadSessionToolbar.applySessionsChrome(
      avatar = root.findViewById(R.id.toolbarAvatar),
      title = root.findViewById(R.id.toolbarTitle),
      subtitle = root.findViewById(R.id.toolbarSubtitle),
      displayName = "HELLOBANK",
      sessionsSubtitle = sessionsSubtitle,
      initials = "HB",
    )
  }

  private fun applyRamsEmptyDock(root: ConstraintLayout) {
    val message = root.findViewById<EditText>(R.id.message)
    message.setText("")
    root.findViewById<TextView>(R.id.counter).text = "0/160"
    val send = root.findViewById<ImageView>(R.id.send)
    send.setVisible(true)
    send.isEnabled = true
    send.setBackgroundResource(R.drawable.rams_compose_send)
    send.setImageResource(R.drawable.rams_ic_mic_stroke)
    send.setTint(root.context.getColor(R.color.tools_theme))
  }

  private fun layoutFull(root: ConstraintLayout) {
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
    ShadowLooper.idleMainLooper()
  }

  private fun renderFull(root: View): Bitmap {
    val bmp = Bitmap.createBitmap(SCREEN_W, SCREEN_H, Bitmap.Config.ARGB_8888)
    root.draw(Canvas(bmp))
    return bmp
  }

  private fun capture(root: View, name: String) {
    renderFull(root).let { bmp ->
      FileOutputStream(File(artifactDir, name)).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      bmp.recycle()
    }
  }

  private fun captureZoom2x(root: ConstraintLayout, target: View, name: String, padPx: Int = 24) {
    val full = renderFull(root)
    val left = (target.left - padPx).coerceAtLeast(0)
    val top = (target.top - padPx).coerceAtLeast(0)
    val right = (target.right + padPx).coerceAtMost(root.width)
    val bottom = (target.bottom + padPx).coerceAtMost(root.height)
    val w = (right - left).coerceAtLeast(1)
    val h = (bottom - top).coerceAtLeast(1)
    val crop = Bitmap.createBitmap(full, left, top, w, h)
    val zoomed = Bitmap.createScaledBitmap(crop, w * 2, h * 2, true)
    FileOutputStream(File(artifactDir, name)).use { out ->
      zoomed.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    full.recycle()
    crop.recycle()
    zoomed.recycle()
  }

  private fun findMessageListChild(
    messageList: RecyclerView,
    predicate: (View) -> Boolean,
  ): View? {
    for (i in 0 until messageList.childCount) {
      val child = messageList.getChildAt(i)
      if (predicate(child)) return child
    }
    return null
  }

  private fun scrollToRow(root: ConstraintLayout, messageList: RecyclerView, position: Int) {
    val lm = messageList.layoutManager as LinearLayoutManager
    lm.scrollToPositionWithOffset(position, root.height / 4)
    ShadowLooper.idleMainLooper()
    layoutFull(root)
  }

  private fun captureSessionDetailZooms(
    root: ConstraintLayout,
    messageList: RecyclerView,
    adapter: SessionThreadScreenshotAdapter,
  ) {
    val lm = messageList.layoutManager as LinearLayoutManager
    val last = adapter.itemCount - 1
    val audioIds = HellobankSessionFixture.messages().filter { it.showAudioPart }.map { it.id }.toSet()
    val vocalIndex = adapter.sessionRows.indexOfFirst { row ->
      val id = (row as? dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.Message)?.slice?.id
      id != null && id in audioIds
    }
    val silence7 = adapter.sessionRows.indexOfFirst {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.Silence &&
        it.label.contains("7 j")
    }
    val sansRep = adapter.sessionRows.indexOfLast {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SansReponse
    }
    val outgoing = adapter.sessionRows.indexOfFirst {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.Message && it.slice.isMe
    }
    val headerToday = adapter.sessionRows.indexOfFirst {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader && it.isToday
    }
    mapOf(
      "zoom_row_outgoing.png" to outgoing,
      "zoom_row_vocal.png" to vocalIndex,
      "zoom_silence_7j.png" to silence7,
      "zoom_sans_reponse.png" to sansRep,
      "zoom_session_header.png" to headerToday,
    ).forEach { (file, position) ->
      if (position < 0) return@forEach
      scrollToRow(root, messageList, position)
      val target = findMessageListChild(messageList) { v ->
        when (file) {
          "zoom_row_outgoing.png" -> v.findViewById<TextView>(R.id.body)?.text?.contains("Merci") == true
          "zoom_row_vocal.png" -> v.findViewById<View>(R.id.sessionAudioRoot) != null
          "zoom_silence_7j.png" -> v.findViewById<TextView>(R.id.silenceLabel)?.text?.contains("7 j") == true
          "zoom_session_header.png" -> v.findViewById<TextView>(R.id.sessionTitle) != null
          else -> v.findViewById<TextView>(R.id.sansReponseWait) != null
        }
      } ?: return@forEach
      captureZoom2x(root, target, file)
    }
    root.findViewById<View>(R.id.toolbar)?.let { captureZoom2x(root, it, "zoom_toolbar.png", padPx = 8) }
    lm.scrollToPositionWithOffset(last, 0)
    layoutFull(root)
  }

  private fun wireSessions(root: ConstraintLayout): SessionThreadScreenshotAdapter {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val now = System.currentTimeMillis()
    val adapter = SessionThreadScreenshotAdapter(
      root.context,
      DateFormatter(root.context),
      HellobankSessionFixture.messages(now),
      nowMillis = now,
    )
    wireSessionsToolbar(root, adapter.toolbarSubtitle ?: "")
    messageList.addItemDecoration(ThreadSessionAxisLineDecoration(root.resources))
    messageList.layoutManager = LinearLayoutManager(root.context).apply { stackFromEnd = true }
    messageList.adapter = adapter
    val last = adapter.itemCount - 1
    if (last >= 0) {
      messageList.scrollToPosition(last)
      (messageList.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(last, 0)
    }
    ShadowLooper.idleMainLooper()
    return adapter
  }

  @Test
  fun sessions_multi_fullScreen_light() {
    assertTrue(ThreadChrome.SESSIONS_LAYOUT)
    val (_, root) = prepare()
    applyRamsEmptyDock(root)
    val adapter = wireSessions(root)
    assertNotNull(adapter.toolbarSubtitle)
    layoutFull(root)
    capture(root, "sessions_multi.png")
    captureSessionDetailZooms(root, root.findViewById(R.id.messageList), adapter)
    assertTrue(adapter.itemCount > 15)
  }

  @Test
  fun sessions_multi_fullScreen_graphite() {
    val (_, root) = prepare(R.style.AppTheme_Graphite)
    applyRamsEmptyDock(root)
    wireSessions(root)
    layoutFull(root)
    capture(root, "sessions_multi_graphite.png")
  }
}