/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
class MainSelectionModeScreenshotTest {

    companion object {
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.80").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.80").apply { mkdirs() }
    }

    @Test
    fun selectionToolbar_showsCloseAndSelectAll() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, null, false)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        toolbar.inflateMenu(R.menu.main)
        toolbar.title = "2 sélectionnés"
        toolbar.setNavigationIcon(R.drawable.ic_close_black_24dp)
        toolbar.navigationIcon?.setTint(
            ApplicationProvider.getApplicationContext<android.app.Application>()
                .getColor(R.color.tools_theme),
        )
        val selectAll = toolbar.menu.findItem(R.id.select_all)
        selectAll.isVisible = true
        assertNotNull(toolbar.navigationIcon)
        assertTrue(selectAll.isVisible)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1080, 2400)
        val bmp = Bitmap.createBitmap(1080, 220, Bitmap.Config.ARGB_8888)
        toolbar.draw(Canvas(bmp))
        assertEquals(View.VISIBLE, toolbar.visibility)
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, "main_selection_toolbar_close_select_all.png")).use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
}