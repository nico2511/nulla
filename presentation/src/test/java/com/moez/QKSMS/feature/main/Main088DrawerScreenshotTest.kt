/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.EdgeToEdge
import dev.octoshrimpy.quik.injection.AppComponentManager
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
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Main088DrawerScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private const val STATUS_BAR_PX = 72
        private val storeDir = File("/opt/cursor/artifacts/0.2.88").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.88").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun openDrawer_statusBarInset_1080x2400() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        EdgeToEdge.enable(activity)
        val drawerScroll = activity.layoutInflater.inflate(R.layout.drawer_view, null, false)
        activity.setContentView(drawerScroll)
        EdgeToEdge.applyDrawerInsets(activity)

        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, STATUS_BAR_PX, 0, 0))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, STATUS_BAR_PX, 0, 0))
            .build()
        ViewCompat.dispatchApplyWindowInsets(drawerScroll, insets)

        drawerScroll.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        drawerScroll.layout(0, 0, W, H)

        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawerScroll.draw(canvas)
        drawSimulatedStatusBar(canvas)

        writePng(bmp, "main_drawer_open_status_bar_inset_1080x2400.png")
    }

    private fun drawSimulatedStatusBar(canvas: Canvas) {
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 32, 32, 32) }
        canvas.drawRect(0f, 0f, W.toFloat(), STATUS_BAR_PX.toFloat(), barPaint)
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
        }
        canvas.drawText("10:15", 48f, 48f, iconPaint)
    }

    private fun writePng(bmp: Bitmap, name: String) {
        listOf(storeDir, repoDir).forEach { dir ->
            FileOutputStream(File(dir, name)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bmp.recycle()
    }
}