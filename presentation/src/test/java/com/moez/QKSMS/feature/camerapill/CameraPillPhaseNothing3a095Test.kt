/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_DISPLAY_NAME
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_FIRST_NAME
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_INITIALS
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_OTP_CODE
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_PREVIEW
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_REPLY_LABEL
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_THREAD_ID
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
class CameraPillPhaseNothing3a095Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private const val HOLE_CX = 540f
        private const val RING_DIAMETER = 71

        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)

        private val storeDir = File("/opt/cursor/artifacts/0.2.95").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.95").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun rest_ringSizeAtHole() {
        val model = CameraPillController.UiModel(phase = CameraPillController.Phase.REST)
        val overlay = setupOverlay()
        layout(overlay, model)
        val metrics = requireNotNull(overlay.pillLayoutMetrics())
        assertTrue(abs(metrics.widthPx - RING_DIAMETER) <= 5)
        assertTrue(abs(metrics.heightPx - RING_DIAMETER) <= 5)
        assertEquals(HOLE_CX, metrics.centerXInOverlay, 2f)
        capturePhase(overlay, "rest")
    }

    @Test
    fun sending_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING),
            slug = "sending",
        )
    }

    @Test
    fun sent_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(phase = CameraPillController.Phase.SENT),
            slug = "sent",
        )
    }

    @Test
    fun sendFailed_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(phase = CameraPillController.Phase.SEND_FAILED),
            slug = "send_failed",
        )
    }

    @Test
    fun incomingHold_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_HOLD,
                threadId = MOCK_THREAD_ID,
                initials = MOCK_INITIALS,
                firstName = MOCK_FIRST_NAME,
                preview = MOCK_PREVIEW,
                contentDescription = MOCK_DISPLAY_NAME,
            ),
            slug = "incoming_hold",
        )
    }

    @Test
    fun incomingExpand_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_EXPAND,
                threadId = MOCK_THREAD_ID,
                firstName = MOCK_FIRST_NAME,
                preview = MOCK_PREVIEW,
                expandProgress = 1f,
                contentDescription = MOCK_FIRST_NAME,
            ),
            slug = "incoming_expand",
        )
    }

    @Test
    fun otp_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(
                phase = CameraPillController.Phase.OTP,
                threadId = MOCK_THREAD_ID,
                otpCode = MOCK_OTP_CODE,
                contentDescription = MOCK_OTP_CODE,
            ),
            slug = "otp",
        )
    }

    @Test
    fun otpCopied_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(
                phase = CameraPillController.Phase.OTP_COPIED,
                threadId = MOCK_THREAD_ID,
                otpCode = MOCK_OTP_CODE,
            ),
            slug = "otp_copied",
        )
    }

    @Test
    fun expandedCard_pillWiderThanRing() {
        assertExpandedPhase(
            model = CameraPillController.UiModel(
                phase = CameraPillController.Phase.EXPANDED_CARD,
                threadId = MOCK_THREAD_ID,
                preview = MOCK_PREVIEW,
                replyLabel = MOCK_REPLY_LABEL,
            ),
            slug = "expanded_card",
        )
    }

    @Test
    fun contactSheet_allPhases() {
        val slugs = listOf(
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
        val cellH = H / 3
        val cellW = W / 3
        val sheet = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.parseColor("#E8E6E0"))
        var i = 0
        val overlay = setupOverlay()
        slugs.forEach { (_, model) ->
            layout(overlay, model)
            val frame = captureBitmap(overlay)
            val col = i % 3
            val row = i / 3
            canvas.drawBitmap(
                frame,
                null,
                Rect(col * cellW, row * cellH, (col + 1) * cellW, (row + 1) * cellH),
                null,
            )
            frame.recycle()
            i++
        }
        savePng(sheet, "camera_pill_phases_contact_sheet_1080x2392.png")
        sheet.recycle()
    }

    private fun assertExpandedPhase(model: CameraPillController.UiModel, slug: String) {
        val overlay = setupOverlay()
        layout(overlay, model)
        val metrics = requireNotNull(overlay.pillLayoutMetrics()) { slug }
        assertTrue("${slug}: width ${metrics.widthPx} vs ring $RING_DIAMETER", metrics.widthPx > RING_DIAMETER)
        assertTrue("${slug}: height ${metrics.heightPx}", metrics.heightPx > RING_DIAMETER / 2)
        assertEquals("${slug}: centerX", HOLE_CX, metrics.centerXInOverlay, 2f)
        assertTrue("${slug}: clipped horizontally", metrics.centerXInOverlay - metrics.widthPx / 2f >= -1f)
        assertTrue(
            "${slug}: clipped horizontally",
            metrics.centerXInOverlay + metrics.widthPx / 2f <= W + 1f,
        )
        assertTrue("${slug}: text visible", metrics.primaryTextVisible || model.phase == CameraPillController.Phase.REST)
        if (model.phase != CameraPillController.Phase.REST) {
            assertTrue("${slug}: primary text", metrics.primaryTextVisible)
        }
        capturePhase(overlay, slug)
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
            android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY),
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
        overlay.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY),
        )
        overlay.layout(0, 0, W, H)
        overlay.renderModelForTest(model)
        overlay.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY),
        )
        overlay.layout(0, 0, W, H)
    }

    private fun capturePhase(overlay: CameraPillOverlay, slug: String) {
        val bmp = captureBitmap(overlay)
        savePng(bmp, "camera_pill_phase_${slug}_1080x2392.png")
        bmp.recycle()
    }

    private fun captureBitmap(overlay: CameraPillOverlay): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#F7F6F2"))
        drawBlackHole(canvas, pathBounds)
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