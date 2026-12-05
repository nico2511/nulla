/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.RectF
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
import org.junit.Assert.assertEquals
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
class CameraPillCardVerticalAlign109Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)

        private val cardPhases = listOf(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_EXPAND,
                threadId = MOCK_THREAD_ID,
                initials = MOCK_INITIALS,
                firstName = MOCK_DISPLAY_NAME,
                preview = MOCK_PREVIEW,
                expandProgress = 1f,
            ),
            CameraPillController.UiModel(phase = CameraPillController.Phase.OTP, otpCode = MOCK_OTP_CODE),
            CameraPillController.UiModel(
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
    fun nothing3aDefaults_eachCardTopMatchesCompactAnchor_andCoversHole() {
        val overlay = setupOverlay()
        val placement = requireNotNull(overlay.currentPlacement())
        val density = overlay.resources.displayMetrics.density
        val hole = requireNotNull(placement.holeRectInOverlay)
        val expectedTop = CameraPillIslandGeometry.compactAlignedIslandTopPx(
            placement,
            placement.ringDiameterPx,
            density,
        )
        val legacyTop = CameraPillIslandGeometry.legacyExpandedIslandTopPx(placement, density)
        assertTrue(
            "card tops should move up vs 0.2.108 hole-top anchor (legacy=$legacyTop expected=$expectedTop)",
            expectedTop <= legacyTop - 10,
        )
        val compactHold = CameraPillController.UiModel(
            phase = CameraPillController.Phase.INCOMING_HOLD,
            threadId = MOCK_THREAD_ID,
            initials = MOCK_INITIALS,
            firstName = MOCK_FIRST_NAME,
        )
        val compactTop = requireNotNull(overlay.computeHostRectForTest(compactHold)).top
        assertEquals("INCOMING_HOLD compact anchor", expectedTop, compactTop)

        cardPhases.forEach { model ->
            layout(overlay, model)
            val host = requireNotNull(overlay.committedHostRectForTest())
            assertEquals("top for ${model.phase}", expectedTop, host.top)
            assertTrue(
                "${model.phase}: island must start above physical hole top=${hole.top}",
                host.top < hole.top,
            )
            assertTrue(
                "${model.phase}: island must extend below hole bottom=${hole.bottom}",
                host.top + host.height > hole.bottom,
            )
            assertHoleNotOverlappedByContent(overlay, hole)
        }
    }

    @Test
    fun debugOffsetY_nudgesCompactsAndCardsTogether() {
        val overlay = setupOverlay()
        val prefs = requireNotNull(overlay.debugPreferences)
        val before = prefs.offsetY
        prefs.offsetY = before - 3
        overlay.applyPlacementForTest(
            cutoutRects = listOf(CutoutRect(coarseRect.left, coarseRect.top, coarseRect.right, coarseRect.bottom)),
            cutoutPathBounds = pathBounds,
            statusBarInsetTop = 126,
        )
        val placement = requireNotNull(overlay.currentPlacement())
        val density = overlay.resources.displayMetrics.density
        val anchorAfterNudge = CameraPillIslandGeometry.compactAlignedIslandTopPx(
            placement,
            placement.ringDiameterPx,
            density,
        )
        val expand = cardPhases.first()
        layout(overlay, expand)
        val cardTop = requireNotNull(overlay.committedHostRectForTest()).top
        val holdTop = requireNotNull(
            overlay.computeHostRectForTest(
                CameraPillController.UiModel(
                    phase = CameraPillController.Phase.INCOMING_HOLD,
                    threadId = MOCK_THREAD_ID,
                    initials = MOCK_INITIALS,
                    firstName = MOCK_FIRST_NAME,
                ),
            ),
        ).top
        assertEquals(anchorAfterNudge, cardTop)
        assertEquals(anchorAfterNudge, holdTop)
        assertEquals(before - 3, prefs.offsetY)
    }

    private fun assertHoleNotOverlappedByContent(overlay: CameraPillOverlay, hole: CutoutRect) {
        val safe: RectF = overlay.holeSafeZoneInOverlay()
        val contentTop = listOf(
            overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillCardName),
            overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillPreview),
            overlay.findViewById<View>(dev.octoshrimpy.quik.R.id.cameraPillOtpCode),
        ).filter { it.isShown }.minOfOrNull { view ->
            val loc = IntArray(2)
            view.getLocationInWindow(loc)
            val overlayLoc = IntArray(2)
            overlay.getLocationInWindow(overlayLoc)
            loc[1] - overlayLoc[1] + view.paddingTop
        } ?: return
        assertTrue(
            "content should start below hole-safe band (contentTop=$contentTop safeBottom=${safe.bottom})",
            contentTop >= safe.bottom - 1f,
        )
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