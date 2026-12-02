/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.feature.compose.sessions.CamilleRouxSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.HellobankSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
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
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class ComposeThreadSessionsScreenshotTest {

  companion object {
    val artifactDir: File = File("/opt/cursor/artifacts/0.2.60").apply { mkdirs() }
  }

  @Test
  fun sessionRows_multiSessionPreview_listOnly() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
    val activity = Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val now = CamilleRouxSessionFixture.captureNowMillis()
    val adapter = SessionThreadScreenshotAdapter(
      activity,
      DateFormatter(activity),
      CamilleRouxSessionFixture.messages(),
      nowMillis = now,
    )
    val list = RecyclerView(activity).apply {
      layoutManager = LinearLayoutManager(activity)
      this.adapter = adapter
    }
    assertTrue(list.adapter!!.itemCount > 12)
    val silences = adapter.sessionRows.filterIsInstance<ThreadSessionEngine.Row.Silence>()
    assertTrue(silences.isNotEmpty())
    assertEquals("SansReponse", adapter.sessionRows.last()::class.java.simpleName)

    val hb = SessionThreadScreenshotAdapter(
      activity,
      DateFormatter(activity),
      HellobankSessionFixture.messages(),
    )
    val hbSilences = hb.sessionRows.filterIsInstance<ThreadSessionEngine.Row.Silence>()
    assertTrue(hbSilences.any { it.zigzag })
  }
}