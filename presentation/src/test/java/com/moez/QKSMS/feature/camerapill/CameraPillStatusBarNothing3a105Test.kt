/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.common.util.EdgeToEdge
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
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowSystemClock
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class CameraPillStatusBarNothing3a105Test {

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
        Settings.Global.putFloat(
            app.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @Test
    fun nonRestPhases_hideStatusBars_restShows() {
        val (overlay, coordinator) = setupHost()
        listOf(
            CameraPillController.Phase.SENDING,
            CameraPillController.Phase.SENT,
            CameraPillController.Phase.SEND_FAILED,
            CameraPillController.Phase.INCOMING_HOLD,
            CameraPillController.Phase.INCOMING_EXPAND,
            CameraPillController.Phase.OTP,
            CameraPillController.Phase.OTP_COPIED,
            CameraPillController.Phase.EXPANDED_CARD,
        ).forEach { phase ->
            coordinator.forceShowForLifecycle()
            coordinator.resetInvocationCountsForTest()
            layout(overlay, CameraPillController.UiModel(phase = phase))
            assertTrue("${phase.name} should hide status bars", coordinator.statusBarsHiddenForTest())
            assertEquals("${phase.name} hide once", 1, coordinator.hideInvocations)
            layout(overlay, CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
            assertFalse("${phase.name} rest shows", coordinator.statusBarsHiddenForTest())
            assertEquals("${phase.name} show once", 1, coordinator.showInvocations)
        }
    }

    @Test
    fun sendingSentRest_hideOnceShowOnceAfterCollapse() {
        val (overlay, coordinator) = setupHost()
        layout(overlay, CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        overlay.renderModelAnimatedForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        assertEquals(1, coordinator.hideInvocations)
        overlay.renderModelAnimatedForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.SENT))
        assertEquals("no second hide", 1, coordinator.hideInvocations)
        overlay.renderModelAnimatedForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        var steps = 0
        while (steps < 480 && (overlay.springsRunningForTest() || coordinator.statusBarsHiddenForTest())) {
            ShadowSystemClock.advanceBy(16, TimeUnit.MILLISECONDS)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            overlay.advanceSpringFrameForTest(steps * 16_000_000L)
            steps++
        }
        assertEquals("single show after collapse", 1, coordinator.showInvocations)
        assertFalse(coordinator.statusBarsHiddenForTest())
    }

    @Test
    fun toolbarTopUnchangedWhileIslandOpen() {
        val (overlay, coordinator) = setupHost()
        val activity = overlay.context as AppCompatActivity
        val toolbar = requireNotNull(activity.findViewById<View>(R.id.toolbar))
        layout(overlay, CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        val restTop = toolbar.top
        layout(overlay, CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        assertTrue(coordinator.statusBarsHiddenForTest())
        assertEquals("toolbar Y stable", restTop, toolbar.top)
        assertNotNull(EdgeToEdge.statusBarInsetOverridePx(activity))
    }

    @Test
    fun sending_compactLayoutNoArcAndIconTextGap() {
        val (overlay, _) = setupHost()
        layout(overlay, CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        val bmp = captureBitmap(overlay)
        val hole = requireNotNull(overlay.currentPlacement()?.holeRectInOverlay)
        CameraPillCaptureProbes.assertCompactLobedLayout(
            overlay,
            hole,
            overlay.holeSafeZoneInOverlay(),
        )
        val host = CameraPillCaptureProbes.viewRectInAncestor(overlay.islandInkView(), overlay)
        CameraPillCaptureProbes.assertCompactIslandInkMeasuredOnBitmap(
            bmp,
            maxWidthPx = CameraPillOverlay.COMPACT_DEFAULT_MAX_WIDTH_PX,
            hostRectHint = host,
        )
        CameraPillCaptureProbes.assertCompactLobedInkSides(bmp, overlay)
        CameraPillCaptureProbes.assertNoPaperArcOnCompactStatusLabel(bmp, overlay)
        bmp.recycle()
    }

    private fun setupHost(): Pair<CameraPillOverlay, CameraPillStatusBarCoordinator> {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        activity.setContentView(R.layout.main_activity)
        EdgeToEdge.enable(activity)
        EdgeToEdge.attachDefault(activity)
        val decor = activity.window.decorView as FrameLayout
        val coordinator = CameraPillStatusBarCoordinator(activity)
        val overlay = CameraPillOverlay(activity).apply {
            layoutParams = FrameLayout.LayoutParams(W, H)
            statusBarHost = coordinator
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
        val controller = WindowCompat.getInsetsController(activity.window, decor)
        assertNotNull(controller)
        return overlay to coordinator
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

    private fun captureBitmap(overlay: CameraPillOverlay): android.graphics.Bitmap {
        val bmp = android.graphics.Bitmap.createBitmap(W, H, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(android.graphics.Color.parseColor("#F7F6F2"))
        overlay.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        overlay.draw(canvas)
        return bmp
    }
}