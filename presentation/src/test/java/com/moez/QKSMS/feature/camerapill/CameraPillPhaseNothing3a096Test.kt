/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_FIRST_NAME
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_INITIALS
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_OTP_CODE
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_PREVIEW
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_REPLY_LABEL
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_THREAD_ID
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class CameraPillPhaseNothing3a096Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private const val CROP_H = 320
        private const val HOLE_CX = 540f
        private const val RING_DIAMETER = 71

        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)

        private val storeDir = File("/opt/cursor/artifacts/0.2.96").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.96").apply { mkdirs() }

        private val phases = listOf(
            "rest" to CameraPillController.UiModel(phase = CameraPillController.Phase.REST),
            "sending" to CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING),
            "sent" to CameraPillController.UiModel(phase = CameraPillController.Phase.SENT),
            "send_failed" to CameraPillController.UiModel(phase = CameraPillController.Phase.SEND_FAILED),
            "incoming_hold" to CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_HOLD,
                threadId = MOCK_THREAD_ID,
                initials = MOCK_INITIALS,
                firstName = MOCK_FIRST_NAME,
            ),
            "incoming_expand" to CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_EXPAND,
                threadId = MOCK_THREAD_ID,
                firstName = MOCK_FIRST_NAME,
                preview = MOCK_PREVIEW,
                expandProgress = 1f,
            ),
            "otp" to CameraPillController.UiModel(
                phase = CameraPillController.Phase.OTP,
                otpCode = MOCK_OTP_CODE,
            ),
            "otp_copied" to CameraPillController.UiModel(
                phase = CameraPillController.Phase.OTP_COPIED,
                otpCode = MOCK_OTP_CODE,
            ),
            "expanded_card" to CameraPillController.UiModel(
                phase = CameraPillController.Phase.EXPANDED_CARD,
                threadId = MOCK_THREAD_ID,
                preview = MOCK_PREVIEW,
                replyLabel = MOCK_REPLY_LABEL,
            ),
        )
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun eachPhase_capturesAndHoleSafe() {
        phases.forEach { (slug, model) ->
            val overlay = setupOverlay()
            layout(overlay, model)
            val bmp = captureBitmap(overlay)
            assertPhase(overlay, model, slug, bmp)
            savePng(bmp, "camera_pill_phase_${slug}_1080x2392.png")
            bmp.recycle()
        }
    }

    @Test
    fun statusPhases_iconsHaveVisiblePixels() {
        listOf(
            CameraPillController.Phase.SENDING to R.drawable.camera_pill_icon_sending,
            CameraPillController.Phase.SENT to R.drawable.camera_pill_icon_check,
            CameraPillController.Phase.SEND_FAILED to R.drawable.camera_pill_icon_failed,
            CameraPillController.Phase.OTP_COPIED to R.drawable.camera_pill_icon_check,
        ).forEach { (phase, iconRes) ->
            val model = when (phase) {
                CameraPillController.Phase.OTP_COPIED ->
                    CameraPillController.UiModel(phase = phase, otpCode = MOCK_OTP_CODE)
                else -> CameraPillController.UiModel(phase = phase)
            }
            val overlay = setupOverlay()
            layout(overlay, model)
            val icon = requireNotNull(overlay.phaseIconView()) { phase.name }
            assertEquals("${phase.name} visibility", View.VISIBLE, icon.visibility)
            val px = 32
            val iconBmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(iconBmp)
            canvas.drawColor(Color.parseColor("#1A1A18"))
            val drawable = requireNotNull(AppCompatResources.getDrawable(overlay.context, iconRes))
            drawable.setBounds(0, 0, px, px)
            drawable.draw(canvas)
            assertTrue(
                "${phase.name} drawable contrast",
                CameraPillCaptureProbes.hasIconPixels(
                    iconBmp,
                    Rect(0, 0, px, px),
                ),
            )
            iconBmp.recycle()
            if (icon.width > 0 && icon.height > 0) {
                val full = captureBitmap(overlay)
                val bounds = CameraPillCaptureProbes.viewRectInAncestor(icon, overlay)
                assertTrue(
                    "${phase.name} icon in capture",
                    CameraPillCaptureProbes.hasIconPixels(full, bounds),
                )
                full.recycle()
            }
        }
    }

    @Test
    fun contactSheet_top320PerPhase() {
        val cols = 3
        val rows = (phases.size + cols - 1) / cols
        val sheetW = W * cols
        val sheetH = CROP_H * rows
        val sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.parseColor("#E8E6E0"))
        val overlay = setupOverlay()
        phases.forEachIndexed { i, (_, model) ->
            layout(overlay, model)
            val frame = captureBitmap(overlay)
            val crop = Bitmap.createBitmap(frame, 0, 0, W, CROP_H.coerceAtMost(frame.height))
            val col = i % cols
            val row = i / cols
            canvas.drawBitmap(crop, null, Rect(col * W, row * CROP_H, (col + 1) * W, (row + 1) * CROP_H), null)
            crop.recycle()
            frame.recycle()
        }
        savePng(sheet, "camera_pill_phases_top320_contact_sheet.png")
        sheet.recycle()
    }

    private fun assertPhase(
        overlay: CameraPillOverlay,
        model: CameraPillController.UiModel,
        slug: String,
        bmp: Bitmap,
    ) {
        val metrics = requireNotNull(overlay.pillLayoutMetrics()) { slug }
        assertEquals("${slug}: centerX", HOLE_CX, metrics.centerXInOverlay, 2f)
        val safe = overlay.holeSafeZoneInOverlay()
        if (model.phase == CameraPillController.Phase.REST) {
            assertFalse(
                "$slug: glyph pixels in hole-safe",
                CameraPillCaptureProbes.glyphsIntersectHoleSafe(bmp, overlay, safe),
            )
        } else {
            assertFalse(
                "$slug: glyph pixels in hole-safe",
                CameraPillCaptureProbes.glyphsIntersectHoleSafe(bmp, overlay, safe),
            )
            assertFalse(
                "$slug: view bounds in hole-safe",
                CameraPillCaptureProbes.contentIntersectsHole(overlay, safe),
            )
        }
        if (model.phase == CameraPillController.Phase.REST) {
            assertTrue(abs(metrics.widthPx - RING_DIAMETER) <= 6)
        } else {
            assertTrue("${slug}: width", metrics.widthPx > RING_DIAMETER)
            val pillTop = metrics.centerYInOverlay - metrics.heightPx / 2f
            assertTrue("${slug}: shelf below hole (top=$pillTop safe=${safe.bottom})", pillTop >= safe.bottom - 2f)
            assertTrue("${slug}: text", metrics.primaryTextVisible)
        }
    }

    private fun setupOverlay(): CameraPillOverlay {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val density = 2.34375f
        activity.resources.displayMetrics.apply {
            this.density = density
            densityDpi = (density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
            scaledDensity = density
        }
        activity.setContentView(FrameLayout(activity))
        val decor = activity.window.decorView as ViewGroup
        val overlay = CameraPillOverlay(activity).apply {
            layoutParams = FrameLayout.LayoutParams(W, H)
        }
        decor.addView(overlay)
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, W, H)
        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = pathBounds,
            statusBarInsetTop = 126,
        )
        return overlay
    }

    private fun layout(overlay: CameraPillOverlay, model: CameraPillController.UiModel) {
        overlay.renderModelForTest(model)
        repeat(2) {
            overlay.measure(
                View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
            )
            overlay.layout(0, 0, W, H)
            overlay.renderModelForTest(model)
        }
    }

    private fun captureBitmap(overlay: CameraPillOverlay): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#F7F6F2"))
        drawBlackHole(canvas, pathBounds)
        overlay.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        overlay.draw(canvas)
        return bmp
    }

    private fun savePng(bmp: Bitmap, fileName: String) {
        listOf(storeDir, repoDir).forEach { dir ->
            FileOutputStream(File(dir, fileName)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }

    private fun drawBlackHole(canvas: Canvas, b: CutoutPathBounds) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        canvas.drawCircle((b.left + b.right) / 2f, (b.top + b.bottom) / 2f, b.width / 2f, paint)
    }
}