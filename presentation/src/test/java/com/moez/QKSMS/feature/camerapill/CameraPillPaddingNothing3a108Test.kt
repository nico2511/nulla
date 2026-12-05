/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class CameraPillPaddingNothing3a108Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private const val DENSITY = 2.34375f
        private val MIN_COMPACT_OUTER_PX = (14f * DENSITY).roundToInt()
        private val MIN_CARD_OUTER_PX = (16f * DENSITY).roundToInt()
        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)

        private val phases = listOf(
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
                initials = MOCK_INITIALS,
                firstName = MOCK_DISPLAY_NAME,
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
                initials = MOCK_INITIALS,
                firstName = MOCK_DISPLAY_NAME,
                preview = MOCK_PREVIEW,
                replyLabel = MOCK_REPLY_LABEL,
            ),
        )
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    @Test
    fun eachPhase_outerInkMarginsMeetMinimumOnBitmap() {
        phases.forEach { (slug, model) ->
            val overlay = setupOverlay()
            layout(overlay, model)
            val bmp = captureBitmap(overlay)
            val host = CameraPillCaptureProbes.viewRectInAncestor(overlay.islandInkView(), overlay)
            val (startPx, endPx) = CameraPillCaptureProbes.measureOuterInkMarginsOnBitmap(bmp, overlay, host)
            val minPx = if (CameraPillIslandGeometry.isCompactPhase(model.phase)) {
                MIN_COMPACT_OUTER_PX
            } else {
                MIN_CARD_OUTER_PX
            }
            val minDp = if (CameraPillIslandGeometry.isCompactPhase(model.phase)) 14 else 16
            assertTrue(
                "$slug start=${startPx}px end=${endPx}px need >=${minPx}px (~${minDp}dp @ density=$DENSITY)",
                startPx >= minPx - 1 && endPx >= minPx - 1,
            )
            if (CameraPillIslandGeometry.isCompactPhase(model.phase)) {
                CameraPillCaptureProbes.assertCompactIslandInkMeasuredOnBitmap(
                    bmp,
                    maxWidthPx = CameraPillOverlay.COMPACT_DEFAULT_MAX_WIDTH_PX,
                    hostRectHint = host,
                    debugLabel = slug,
                )
            }
            bmp.recycle()
        }
    }

    private fun setupOverlay(): CameraPillOverlay {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.resources.displayMetrics.apply {
            density = DENSITY
            densityDpi = (density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
            scaledDensity = density
        }
        activity.setContentView(FrameLayout(activity))
        val decor = activity.window.decorView as FrameLayout
        val overlay = CameraPillOverlay(activity).apply {
            layoutParams = FrameLayout.LayoutParams(W, H)
            setAnimatorScaleOverrideForTest(1f)
        }
        decor.addView(overlay)
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, W, H)
        CameraPillNothing3aTestSupport.attachDefaultDebugCalibration(overlay, activity.applicationContext)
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

    private fun drawBlackHole(canvas: Canvas, b: CutoutPathBounds) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        canvas.drawCircle((b.left + b.right) / 2f, (b.top + b.bottom) / 2f, b.width / 2f, paint)
    }
}