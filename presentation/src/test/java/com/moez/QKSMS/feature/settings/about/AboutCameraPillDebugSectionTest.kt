/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.settings.about

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.ScrollView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import dev.octoshrimpy.quik.feature.settings.about.AboutActivity
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w1080dp-h2392dp-xxhdpi", application = RobolectricQKApplication::class)
class AboutCameraPillDebugSectionTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val storeDir = File("/opt/cursor/artifacts/0.2.94").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.94").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        NullaCrashReporter.installEarly(app)
    }

    @Test
    fun debugSection_hiddenWhenReleaseLike() {
        assertFalse(AboutCameraPillDebugVisibility.showCameraPillDebugSection(isDebugBuild = false))
    }

    @Test
    fun debugSection_visibleInDebugBuild() {
        assertTrue(AboutCameraPillDebugVisibility.showCameraPillDebugSection(isDebugBuild = true))
    }

    @Test
    fun aboutLayout_debugSection_capture1080x2400() {
        val activity = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        val prefs = activity.findViewById<View>(R.id.preferences)
        val scroll = prefs.parent as ScrollView
        val section = scroll.findViewById<View>(R.id.cameraPillDebugSection)
        section.visibility = View.VISIBLE
        val dm = activity.resources.displayMetrics
        dm.widthPixels = W
        dm.heightPixels = H
        scroll.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        scroll.layout(0, 0, W, H)

        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply { scroll.draw(this) }
        val file = "about_camera_pill_debug_section_1080x2400.png"
        listOf(storeDir, repoDir).forEach { dir ->
            FileOutputStream(File(dir, file)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bmp.recycle()
        assertEquals(View.VISIBLE, section.visibility)
    }
}