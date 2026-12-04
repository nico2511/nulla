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
import dev.octoshrimpy.quik.common.widget.NullaDockView
import dev.octoshrimpy.quik.model.NullaDockMode
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertEquals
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
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class MainDock080ScreenshotTest {

    companion object {
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.80").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.80").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun capturesDockAndEachTabTitle() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, null, false)
        val dock = root.findViewById<NullaDockView>(R.id.nullaDock)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 0, services = 0))

        measure(root, 1080, 2400)
        saveDockCrop(dock, "main_dock_personnes_services_archives.png")

        val toolbarTitle = root.findViewById<android.widget.TextView>(R.id.toolbarTitle)
        toolbarTitle.visibility = View.VISIBLE

        dock.setActiveMode(NullaDockMode.PERSONNES)
        toolbarTitle.text = activity.getString(R.string.nulla_screen_personnes)
        saveTitleBar(root, "main_tab_personnes.png")

        dock.setActiveMode(NullaDockMode.SERVICES)
        toolbarTitle.text = activity.getString(R.string.nulla_screen_services)
        saveTitleBar(root, "main_tab_services.png")

        dock.setActiveMode(NullaDockMode.ARCHIVES)
        toolbarTitle.text = activity.getString(R.string.title_archived)
        saveTitleBar(root, "main_tab_archives.png")

        assertEquals(
            listOf(NullaDockMode.PERSONNES, NullaDockMode.SERVICES, NullaDockMode.ARCHIVES),
            dock.dockSegmentModes(),
        )
    }

    private fun measure(root: View, w: Int, h: Int) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, w, h)
    }

    private fun saveDockCrop(dock: View, name: String) {
        val bmp = Bitmap.createBitmap(dock.width, dock.height, Bitmap.Config.ARGB_8888)
        dock.draw(Canvas(bmp))
        writePng(bmp, name)
    }

    private fun saveTitleBar(root: View, name: String) {
        val bmp = Bitmap.createBitmap(root.width, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.translate(0f, 0f)
        root.findViewById<View>(R.id.toolbar).draw(canvas)
        root.findViewById<View>(R.id.nullaDock).draw(canvas)
        writePng(bmp, name)
    }

    private fun writePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}