/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionRowBinder
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "fr-rFR", application = android.app.Application::class, manifest = Config.NONE)
class ComposeThreadSessionsScreenshotTest {

  companion object {
    val artifactDir: File = File("/opt/cursor/artifacts/0.2.55").apply { mkdirs() }
  }

  private fun capture(view: View, name: String) {
    val bmp = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bmp))
    FileOutputStream(File(artifactDir, name)).use { out ->
      bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
  }

  @Test
  fun sessionRows_multiSessionPreview() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val inflater = LayoutInflater.from(activity)
    val binder = ThreadSessionRowBinder(activity, DateFormatter(activity))
    val base = System.currentTimeMillis() - 14 * 24 * 3_600_000L
    val slices = listOf(
      ThreadSessionEngine.MessageSlice(1, base, false),
      ThreadSessionEngine.MessageSlice(2, base + 10 * 60_000, false),
      ThreadSessionEngine.MessageSlice(3, base + 11 * 60_000, true),
      ThreadSessionEngine.MessageSlice(4, base + 8 * 24 * 3_600_000L, false),
      ThreadSessionEngine.MessageSlice(5, base + 14 * 24 * 3_600_000L, false),
    )
    val rows = ThreadSessionEngine.buildRows(
      messages = slices,
      nowMillis = base + 14 * 24 * 3_600_000L + 26 * 60_000,
      todayStartMillis = base + 14 * 24 * 3_600_000L,
      formatTime = { "19:42" },
      formatSessionDayTitle = { _, isToday -> if (isToday) "Aujourd'hui" else "Dim. 29 nov." },
      silenceLabel = ThreadSessionEngine::defaultSilenceLabel,
    )
    val column = LinearLayout(activity).apply {
      orientation = LinearLayout.VERTICAL
      layoutParams = LinearLayout.LayoutParams(1080, LinearLayout.LayoutParams.WRAP_CONTENT)
    }
  rows.forEach { row ->
      when (row) {
        is ThreadSessionEngine.Row.SessionHeader -> {
          val v = inflater.inflate(R.layout.thread_list_session_header, column, false)
          binder.bindHeader(v, row)
          column.addView(v)
        }
        is ThreadSessionEngine.Row.Silence -> {
          val v = inflater.inflate(R.layout.thread_list_session_silence, column, false)
          binder.bindSilence(v, row)
          column.addView(v)
        }
        is ThreadSessionEngine.Row.SansReponse -> {
          val v = inflater.inflate(R.layout.thread_list_sans_reponse, column, false)
          binder.bindSansReponse(v, row)
          column.addView(v)
        }
        is ThreadSessionEngine.Row.Message -> Unit
      }
    }
    column.measure(
      View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
    )
    column.layout(0, 0, column.measuredWidth, column.measuredHeight)
    capture(column, "sessions_multi_preview.png")
    val silences = rows.filterIsInstance<ThreadSessionEngine.Row.Silence>()
    assertTrue(silences.isNotEmpty())
    assertTrue(silences.any { it.zigzag })
    assertEquals("SansReponse", rows.last()::class.java.simpleName)
  }
}