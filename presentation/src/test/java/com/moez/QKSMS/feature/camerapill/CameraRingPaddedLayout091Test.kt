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
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.DisplayCutoutCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacementCalculator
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
class CameraRingPaddedLayout091Test {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val storeDir = File("/opt/cursor/artifacts/0.2.91").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.91").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun ringCenterMatchesCutout_whenContentPaddedAndToolbarPresent() {
        val holeCenterX = 540
        val holeY = 60
        val half = 30
        val hole = Rect(holeCenterX - half, holeY - half, holeCenterX + half, holeY + half)

        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        EdgeToEdge.enable(activity)

        activity.setContentView(FrameLayout(activity))

        val decor = activity.window.decorView as ViewGroup
        val overlay = CameraPillOverlay(activity).apply {
            id = R.id.cameraPillOverlay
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

        val paddingPx = (16 * activity.resources.displayMetrics.density).roundToInt()
        val toolbarPx = (56 * activity.resources.displayMetrics.density).roundToInt()
        val contentHost = activity.findViewById<FrameLayout>(android.R.id.content)
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(paddingPx, 0, paddingPx, 0)
        }
        content.addView(
            View(activity),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, toolbarPx),
        )
        content.addView(
            FrameLayout(activity),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        contentHost.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )

        overlay.applyWindowInsetsForPlacement(insets)

        val placement = overlay.currentPlacement()
        assertTrue("placement=$placement", placement != null && placement.showRing)
        val overlayLoc = IntArray(2)
        overlay.getLocationOnScreen(overlayLoc)
        assertTrue(
            CameraCutoutPlacementCalculator.ringCenterMatchesCutout(
                placement!!,
                overlayLoc[0],
                overlayLoc[1],
            ),
        )

        val touch = overlay.findViewById<View>(R.id.cameraPillTouch)
        val touchLoc = IntArray(2)
        touch.getLocationOnScreen(touchLoc)
        val centerX = touchLoc[0] + touch.width / 2f
        val centerY = touchLoc[1] + touch.height / 2f
        assertEquals(holeCenterX.toFloat(), centerX, 1f)
        assertEquals(holeY.toFloat(), centerY, 1f)

        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#F7F6F2"))
        drawHoleReference(canvas, hole)
        overlay.draw(canvas)

        val file = "camera_ring_padded_layout_center_1080x2400.png"
        listOf(storeDir, repoDir).forEach { dir ->
            FileOutputStream(File(dir, file)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        val decoded = BitmapFactory.decodeFile(File(storeDir, file).absolutePath)
        assertEquals(W, decoded.width)
        assertEquals(H, decoded.height)
        assertTrue(abs(decoded.width - 1080) == 0 && abs(decoded.height - 2400) == 0)
        bmp.recycle()
        decoded.recycle()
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
}