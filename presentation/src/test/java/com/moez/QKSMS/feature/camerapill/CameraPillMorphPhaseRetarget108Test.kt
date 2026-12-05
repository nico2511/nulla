/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_FIRST_NAME
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugFixtures.MOCK_INITIALS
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
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemClock
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class CameraPillMorphPhaseRetarget108Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private const val FRAME_NANO = 16_000_000L
        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)
        private val REST = CameraPillController.UiModel(phase = CameraPillController.Phase.REST)
        private val SENDING = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING)
        private val SENT = CameraPillController.UiModel(phase = CameraPillController.Phase.SENT)
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        AppComponentManager.init(app)
        CameraPillNothing3aTestSupport.prepareDeviceDefaults(app)
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    @Test
    fun sendingToSent_midOpenSpring_finishesOnSentLayoutAndContent() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(REST)
        val restWidth = requireNotNull(overlay.computeHostRectForTest(REST)).width
        overlay.renderModelAnimatedForTest(SENDING)
        advanceToMidSpring(overlay)
        overlay.renderModelAnimatedForTest(SENT)
        settleSprings(overlay)
        assertEquals(CameraPillController.Phase.SENT, overlay.currentPhaseForTest())
        val sentLabel = overlay.findViewById<TextView>(R.id.cameraPillStatusLabel)
        assertEquals(
            overlay.context.getString(R.string.camera_pill_sent_label),
            sentLabel.text.toString(),
        )
        val committed = requireNotNull(overlay.committedHostRectForTest())
        assertTrue(
            "island must finish expanded compact, not stuck mid-open (committed=${committed.width} rest=$restWidth)",
            committed.width >= 350,
        )
    }

    @Test
    fun incomingHoldToRest_midOpenSpring_finishesOnRest() {
        val overlay = setupOverlay()
        overlay.renderModelForTest(REST)
        val restWidth = requireNotNull(overlay.computeHostRectForTest(REST)).width
        val hold = CameraPillController.UiModel(
            phase = CameraPillController.Phase.INCOMING_HOLD,
            threadId = MOCK_THREAD_ID,
            initials = MOCK_INITIALS,
            firstName = MOCK_FIRST_NAME,
        )
        overlay.renderModelAnimatedForTest(hold)
        advanceToMidSpring(overlay)
        overlay.renderModelAnimatedForTest(REST)
        settleSprings(overlay)
        val committed = requireNotNull(overlay.committedHostRectForTest())
        assertEquals(CameraPillController.Phase.REST, overlay.currentPhaseForTest())
        assertTrue(
            "must collapse to REST (committed=${committed.width})",
            committed.width <= restWidth + 16,
        )
    }

    @Test
    fun afterSpringSettles_committedRectMatchesCurrentPhaseTarget() {
        val overlay = setupOverlay()
        val reference = setupOverlay()
        overlay.renderModelForTest(REST)
        overlay.renderModelAnimatedForTest(SENDING)
        settleSprings(overlay)
        assertCommittedMatchesLaidOutTarget(overlay, reference, SENDING)
        overlay.renderModelAnimatedForTest(SENT)
        settleSprings(overlay)
        assertCommittedMatchesLaidOutTarget(overlay, reference, SENT)
        overlay.renderModelAnimatedForTest(REST)
        settleSprings(overlay)
        assertCommittedMatchesLaidOutTarget(overlay, reference, REST)
    }

    private fun assertCommittedMatchesLaidOutTarget(
        overlay: CameraPillOverlay,
        reference: CameraPillOverlay,
        model: CameraPillController.UiModel,
    ) {
        val expected = laidOutTargetWidth(reference, model)
        val committed = requireNotNull(overlay.committedHostRectForTest())
        assertEquals("width for ${model.phase}", expected, committed.width)
        assertEquals(model.phase, overlay.currentPhaseForTest())
    }

    private fun laidOutTargetWidth(reference: CameraPillOverlay, model: CameraPillController.UiModel): Int {
        reference.resetPhaseAnimationStateForTest()
        reference.renderModelForTest(REST)
        reference.renderModelForTest(model)
        repeat(2) {
            reference.measure(
                View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
            )
            reference.layout(0, 0, W, H)
            reference.renderModelForTest(model)
        }
        return requireNotNull(reference.committedHostRectForTest()).width
    }

    private fun advanceToMidSpring(overlay: CameraPillOverlay) {
        var frameNano = 0L
        repeat(80) {
            ShadowSystemClock.advanceBy(FRAME_NANO, TimeUnit.NANOSECONDS)
            overlay.advanceSpringFrameForTest(frameNano)
            frameNano += FRAME_NANO
            if (overlay.springsRunningForTest() || overlay.morphContentAnimatingForTest()) return
        }
        assertTrue("expected active morph", overlay.springsRunningForTest() || overlay.morphContentAnimatingForTest())
    }

    private fun settleSprings(overlay: CameraPillOverlay) {
        var frameNano = 0L
        var settledAfter = 0
        repeat(720) {
            if (overlay.springsRunningForTest() || overlay.morphContentAnimatingForTest()) {
                settledAfter = 0
            } else if (settledAfter++ >= 8) {
                ShadowLooper.idleMainLooper()
                return
            }
            ShadowSystemClock.advanceBy(FRAME_NANO, TimeUnit.NANOSECONDS)
            overlay.advanceSpringFrameForTest(frameNano)
            frameNano += FRAME_NANO
            ShadowLooper.idleMainLooper()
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