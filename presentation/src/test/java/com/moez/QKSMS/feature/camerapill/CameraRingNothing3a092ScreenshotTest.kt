/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.DisplayCutoutCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacementCalculator
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.common.util.EdgeToEdge
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertEquals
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
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class CameraRingNothing3a092ScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private val storeDir = File("/opt/cursor/artifacts/0.2.92").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.92").apply { mkdirs() }

        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun ring_centeredOnNothing3aPath_1080x2392() {
        val density = 2.34375f
        val margin6Px = (6f * density).toInt()

        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        EdgeToEdge.enable(activity)
        activity.setContentView(FrameLayout(activity))

        val decor = activity.window.decorView as ViewGroup
        val overlay = CameraPillOverlay(activity).apply {
            layoutParams = FrameLayout.LayoutParams(W, H)
        }
        decor.addView(overlay)

        val cutout = DisplayCutoutCompat(android.graphics.Rect(0, 126, 0, 0), listOf(coarseRect))
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 126, 0, 0))
            .setDisplayCutout(cutout)
            .build()
        ViewCompat.dispatchApplyWindowInsets(decor, insets)
        ViewCompat.dispatchApplyWindowInsets(overlay, insets)

        decor.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, W, H)

        val placementFromCalc = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = W,
            cutoutPathBounds = pathBounds,
            statusBarInsetTop = 126,
            ringMarginPerSidePx = margin6Px,
            ringMarginMinPerSidePx = (4f * density).toInt(),
            cutoutSource = "test",
        )
        assertEquals(540f, placementFromCalc.holeCenterWindowX, 1f)
        assertEquals(68.6f, placementFromCalc.holeCenterWindowY, 1f)

        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = pathBounds,
            statusBarInsetTop = 126,
        )
        val placement = overlay.currentPlacement()!!
        assertEquals(540f, placement.holeCenterWindowX, 1f)
        assertEquals(68.6f, placement.holeCenterWindowY, 1f)

        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#F7F6F2"))
        drawPathHoleReference(canvas, pathBounds)

        overlay.draw(canvas)

        val file = "camera_ring_nothing3a_path_1080x2392.png"
        listOf(storeDir, repoDir).forEach { dir ->
            FileOutputStream(File(dir, file)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        val decoded = BitmapFactory.decodeFile(File(storeDir, file).absolutePath)
        assertEquals(W, decoded.width)
        assertEquals(H, decoded.height)
        assertTrue(abs(decoded.width - 1080) == 0 && abs(decoded.height - 2392) == 0)
        bmp.recycle()
        decoded.recycle()
    }

    private fun drawPathHoleReference(canvas: Canvas, path: CutoutPathBounds) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        canvas.drawCircle(path.centerX, path.centerY, path.diameterPx / 2f, paint)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 255, 0, 0)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawCircle(path.centerX, path.centerY, path.diameterPx / 2f + 6f, ring)
        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 0, 0, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(RectF(path.left, path.top, path.right, path.bottom), box)
    }
}