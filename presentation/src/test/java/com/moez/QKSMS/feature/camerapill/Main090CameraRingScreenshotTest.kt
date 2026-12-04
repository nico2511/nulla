/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.DisplayCutoutCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacementCalculator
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
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Main090CameraRingScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val storeDir = File("/opt/cursor/artifacts/0.2.90").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.90").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun ring_centeredOnCutout_center540() {
        captureRing(holeCenterX = 540, holeY = 60, file = "camera_ring_cutout_center_540_1080x2400.png")
    }

    @Test
    fun ring_centeredOnCutout_right900() {
        captureRing(holeCenterX = 900, holeY = 60, file = "camera_ring_cutout_right_900_1080x2400.png")
    }

    private fun captureRing(holeCenterX: Int, holeY: Int, file: String) {
        val half = 30
        val hole = Rect(holeCenterX - half, holeY - half, holeCenterX + half, holeY + half)

        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        EdgeToEdge.enable(activity)

        activity.setContentView(FrameLayout(activity))

        val decor = activity.window.decorView as android.view.ViewGroup
        val overlay = CameraPillOverlay(activity).apply {
            layoutParams = FrameLayout.LayoutParams(W, H)
        }
        decor.addView(overlay)

        val cutout = DisplayCutoutCompat(Rect(0, hole.bottom, 0, 0), listOf(hole))
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, hole.bottom, 0, 0))
            .setDisplayCutout(cutout)
            .build()
        ViewCompat.dispatchApplyWindowInsets(decor, insets)
        ViewCompat.dispatchApplyWindowInsets(overlay, insets)

        decor.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, W, H)
        overlay.requestPlacementUpdate()

        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = listOf(CutoutRect(hole.left, hole.top, hole.right, hole.bottom)),
            overlayOriginScreenX = 0,
            overlayOriginScreenY = 0,
            overlayWidthPx = W,
        )
        assertTrue(placement.showRing)
        assertEquals(holeCenterX.toFloat(), placement.centerXInOverlay, 1f)
        assertEquals(holeY.toFloat(), placement.centerYInOverlay, 1f)

        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#F7F6F2"))
        drawHoleReference(canvas, hole)
        overlay.draw(canvas)

        val ringCenterX = placement.centerXInOverlay.roundToInt()
        val ringCenterY = placement.centerYInOverlay.roundToInt()
        val ringPx = bmp.getPixel(ringCenterX.coerceIn(0, W - 1), ringCenterY.coerceIn(0, H - 1))
        assertTrue("anneau visible au centre cutout", Color.alpha(ringPx) > 0)

        writePng(bmp, file)
        val decoded = BitmapFactory.decodeFile(File(storeDir, file).absolutePath)
        assertEquals(W, decoded.width)
        assertEquals(H, decoded.height)
        assertTrue(abs(decoded.width - 1080) == 0 && abs(decoded.height - 2400) == 0)
    }

    private fun drawHoleReference(canvas: Canvas, hole: Rect) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        canvas.drawCircle(hole.exactCenterX(), hole.exactCenterY(), hole.width() / 2f, paint)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 255, 0, 0)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawCircle(hole.exactCenterX(), hole.exactCenterY(), hole.width() / 2f + 6f, ring)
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