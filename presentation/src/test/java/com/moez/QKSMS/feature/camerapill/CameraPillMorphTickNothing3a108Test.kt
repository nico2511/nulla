/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class CameraPillMorphTickNothing3a108Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)
        private const val FRAME_NANO = 16_000_000L
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        Settings.Global.putFloat(
            app.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @Test
    fun openAnimation_identicalPublishAndInsetsChange_midFlight_keepsSpringAndWidthProgress() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        val finalSending = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING)
        overlay.renderModelAnimatedForTest(finalSending)

        var widthAtDisrupt = 0
        var disruptFrame = -1
        repeat(40) { step ->
            overlay.advanceSpringFrameForTest(step * FRAME_NANO)
            if (!overlay.springsRunningForTest()) return@repeat
            overlay.replayIdenticalUiModelPublishForTest()
            val insetsWhenHidden = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 0, 0, 0))
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, 0, 0, 0))
                .build()
            overlay.applyWindowInsetsForPlacement(insetsWhenHidden)
            if (overlay.layoutPillPreservedMorphForTest && overlay.springsRunningForTest()) {
                widthAtDisrupt = overlay.pillHostWidthPxForTest()
                disruptFrame = step
                return@repeat
            }
        }
        assertTrue(
            "could not find frame where replay+insets preserve spring (width=$widthAtDisrupt frame=$disruptFrame preserved=${overlay.layoutPillPreservedMorphForTest})",
            disruptFrame >= 0 && widthAtDisrupt > 0 && overlay.layoutPillPreservedMorphForTest,
        )

        val widthAfterDisrupt = overlay.pillHostWidthPxForTest()
        val restWidth = requireNotNull(
            overlay.computeHostRectForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST)),
        ).width
        if (widthAtDisrupt < widthAfterDisrupt - 2) {
            assertNotEquals(
                "width must not jump forward after snap (before=$widthAtDisrupt after=$widthAfterDisrupt)",
                widthAfterDisrupt,
                widthAtDisrupt,
            )
        }

        overlay.advanceSpringFrameForTest((disruptFrame + 2) * FRAME_NANO)
        val widthAfterStep = overlay.pillHostWidthPxForTest()
        assertTrue(
            "width should progress or hold (rest=$restWidth disrupt=$widthAtDisrupt afterDisrupt=$widthAfterDisrupt afterStep=$widthAfterStep)",
            widthAfterStep >= widthAtDisrupt || (widthAtDisrupt <= restWidth + 8 && widthAfterStep > widthAtDisrupt),
        )
    }

    private fun setupOverlay(): CameraPillOverlay {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.resources.displayMetrics.apply {
            density = 2.34375f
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
        overlay.resetPhaseAnimationStateForTest()
        return overlay
    }
}