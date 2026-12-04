/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Assert.assertFalse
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
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class MainCrashBannerAbsentScreenshotTest {

    companion object {
        private val repoArtifacts = File("/agent/repos/nulla/artifacts/0.2.81").apply { mkdirs() }
        private val storeArtifacts = File("/cursor/stores/self/artifacts/0.2.81").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun capture_mainWithoutCrashBanner() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        NullaCrashReporter.installEarly(app)
        NullaCrashReporter.finishInstall(app)
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, null, false)
        val bannerStub = root.findViewById<View>(R.id.crashReportBanner)
        assertEquals(View.GONE, bannerStub.visibility)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1080, 2400)
        val bmp = Bitmap.createBitmap(1080, 400, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        savePng(bmp, "main_crash_banner_absent.png")
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(repoArtifacts, storeArtifacts)) {
            FileOutputStream(File(dir, name)).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
}