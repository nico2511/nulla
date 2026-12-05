/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowLooper
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class CameraPillMorphContentOrder107Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    @Test
    fun openMorph_incomingAlphaZeroUntilWidthPast70Percent() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        overlay.renderModelAnimatedForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        assertEquals(CameraPillMorphSpringConfig.Profile.OPEN, overlay.morphSpringProfileForTest())
        assertEquals(CameraPillMorphSpringConfig.OPEN_STIFFNESS, overlay.morphSpringStiffnessForTest(), 1f)
        assertEquals(CameraPillMorphSpringConfig.OPEN_DAMPING_RATIO, overlay.morphSpringDampingForTest(), 0.001f)
        assertTrue(
            "incoming hidden at morph start",
            overlay.incomingContentAlphaForTest() < 0.05f,
        )
        repeat(40) { step ->
            overlay.advanceSpringFrameForTest(step * 16_000_000L)
            ShadowLooper.idleMainLooper()
            val p = overlay.widthMorphProgressForTest()
            if (p < CameraPillMorphSpringConfig.WIDTH_REVEAL_PROGRESS) {
                assertTrue(
                    "incoming should stay 0 below 70% width progress (p=$p)",
                    overlay.incomingContentAlphaForTest() < 0.05f,
                )
            }
        }
    }

    @Test
    fun closeMorph_outgoingFadesBeforeWidthShrinks() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        val widthBefore = overlay.committedHostRectForTest()?.width ?: 0
        assertTrue(widthBefore > 0)
        overlay.renderModelAnimatedForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        ShadowLooper.idleMainLooper()
        assertEquals(CameraPillMorphSpringConfig.Profile.CLOSE, overlay.morphSpringProfileForTest())
        var widthWhenOutgoingVisible = widthBefore
        repeat(12) { step ->
            ShadowLooper.idleMainLooper()
            overlay.advanceSpringFrameForTest(step * 16_000_000L)
            val outgoing = overlay.outgoingContentAlphaForTest()
            val widthNow = overlay.committedHostRectForTest()?.width ?: widthBefore
            if (outgoing > 0.1f) {
                widthWhenOutgoingVisible = widthNow
                assertTrue(
                    "width should not shrink while outgoing still visible",
                    widthNow >= widthBefore - 2,
                )
            }
        }
        assertTrue(widthWhenOutgoingVisible >= widthBefore - 2)
    }

    @Test
    fun sendingToSent_usesOpenResizeOrNoWidthJump() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        val w0 = overlay.committedHostRectForTest()?.width ?: 0
        overlay.renderModelAnimatedForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENT))
        val w1 = overlay.committedHostRectForTest()?.width ?: 0
        assertTrue(abs(w1 - w0) <= 2)
        repeat(20) {
            ShadowLooper.idleMainLooper()
        }
        assertTrue(overlay.incomingContentAlphaForTest() >= 0.9f || overlay.outgoingContentAlphaForTest() < 0.1f)
    }

    private fun setupOverlay(): CameraPillOverlay {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.resources.displayMetrics.apply {
            density = 2.34375f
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
        CameraPillNothing3aTestSupport.attachDefaultDebugCalibration(overlay, activity.applicationContext)
        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = pathBounds,
            statusBarInsetTop = 126,
        )
        overlay.setAnimatorScaleOverrideForTest(1f)
        overlay.resetPhaseAnimationStateForTest()
        return overlay
    }
}