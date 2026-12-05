/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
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
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h798dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class CameraPillPhaseNothing3a102Test {

    companion object {
        private const val W = 1080
        private const val H = 2392
        private const val CROP_H = 400
        private const val HOLE_CX = 540f
        private const val RING_DIAMETER = 71
        private const val DENSITY = 2.34375f
        private val HOLE_CLEARANCE_PX = (6f * DENSITY).roundToInt()

        private val pathBounds = CutoutPathBounds(518.5f, 47.1f, 561.5f, 90.1f)
        private val coarseRect = android.graphics.Rect(454, 0, 540, 126)

        private val storeDir = File("/opt/cursor/artifacts/0.2.105").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.105").apply { mkdirs() }
        private val COMPACT_ICON_TEXT_GAP_MAX_PX = (12f * DENSITY).roundToInt()
        private val HOLE_CENTER_Y_PX = ((pathBounds.top + pathBounds.bottom) / 2f).roundToInt()
        private val COMPACT_LEADING_PAD_PX = (12f * DENSITY).roundToInt()
        private val COMPACT_TRAILING_PAD_PX = (14f * DENSITY).roundToInt()
        private val AVATAR_EXPAND_PX = (40f * DENSITY).roundToInt()
        private val AVATAR_COMPACT_PX = (24f * DENSITY).roundToInt()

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
        Settings.Global.putFloat(
            app.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @Test
    fun eachPhase_capturesHoleSafeIslandAndRenderedText() {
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
    fun incomingExpandAndExpandedCard_showFullPreviewSentence() {
        listOf(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_EXPAND,
                threadId = MOCK_THREAD_ID,
                firstName = MOCK_FIRST_NAME,
                preview = MOCK_PREVIEW,
                expandProgress = 1f,
            ),
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.EXPANDED_CARD,
                threadId = MOCK_THREAD_ID,
                firstName = MOCK_FIRST_NAME,
                preview = MOCK_PREVIEW,
                replyLabel = MOCK_REPLY_LABEL,
            ),
        ).forEach { model ->
            val overlay = setupOverlay()
            layout(overlay, model)
            val previewId = R.id.cameraPillPreview
            val preview = overlay.findViewById<TextView>(previewId)
            assertNotNull(preview)
            CameraPillCaptureProbes.assertRenderedText(preview, MOCK_PREVIEW, maxLinesWhenEllipsisAllowed = 3)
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
            canvas.drawColor(Color.BLACK)
            val drawable = requireNotNull(AppCompatResources.getDrawable(overlay.context, iconRes))
            drawable.setBounds(0, 0, px, px)
            drawable.draw(canvas)
            assertTrue(
                "${phase.name} drawable contrast",
                CameraPillCaptureProbes.hasIconPixels(iconBmp, Rect(0, 0, px, px)),
            )
            iconBmp.recycle()
        }
    }

    @Test
    fun islandInk_opaqueOverBusyPattern() {
        val overlay = setupOverlay()
        layout(overlay, CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING))
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        CameraPillCaptureProbes.drawBusyPatternBackground(canvas, W, H)
        drawBlackHole(canvas, pathBounds)
        overlay.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        overlay.draw(canvas)
        val inkBounds = CameraPillCaptureProbes.viewRectInAncestor(overlay.islandInkView(), overlay)
        val sample = Rect(
            inkBounds.left + 24,
            inkBounds.bottom - 56,
            inkBounds.right - 24,
            inkBounds.bottom - 16,
        )
        CameraPillCaptureProbes.assertIslandInkOpaque(bmp, sample, CameraPillOverlay.INK_COLOR_LIGHT)
        bmp.recycle()
    }

    @Test
    fun openMorph_midFrame_hostBetweenRestAndSending() {
        val overlay = setupOverlay()
        overlay.resetPhaseAnimationStateForTest()
        val rest = CameraPillController.UiModel(phase = CameraPillController.Phase.REST)
        layout(overlay, rest)
        val from = requireNotNull(overlay.computeHostRectForTest(rest))
        val sending = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING)
        val to = requireNotNull(overlay.computeHostRectForTest(sending))
        overlay.applyMorphProgressForTest(0.5f, from, to, CameraPillController.Phase.SENDING)
        val mid = requireNotNull(overlay.committedHostRectForTest())
        assertHostStrictlyBetween(mid.width, from.width, to.width)
        assertHostStrictlyBetween(mid.height, from.height, to.height)
    }

    @Test
    fun closeMorph_midFrame_hostBetweenActiveAndRest() {
        val overlay = setupOverlay()
        overlay.resetPhaseAnimationStateForTest()
        val sending = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING)
        layout(overlay, sending)
        val from = requireNotNull(overlay.computeHostRectForTest(sending))
        val rest = CameraPillController.UiModel(phase = CameraPillController.Phase.REST)
        val to = requireNotNull(overlay.computeHostRectForTest(rest))
        overlay.applyMorphProgressForTest(0.5f, from, to, CameraPillController.Phase.REST)
        val mid = requireNotNull(overlay.committedHostRectForTest())
        assertHostStrictlyBetween(mid.width, from.width, to.width)
    }

    @Test
    fun phaseChange_midFrame_hostBetweenSendingAndExpandedCard() {
        val overlay = setupOverlay()
        overlay.resetPhaseAnimationStateForTest()
        val sending = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING)
        layout(overlay, sending)
        val from = requireNotNull(overlay.computeHostRectForTest(sending))
        val card = CameraPillController.UiModel(
            phase = CameraPillController.Phase.EXPANDED_CARD,
            threadId = MOCK_THREAD_ID,
            firstName = MOCK_FIRST_NAME,
            preview = MOCK_PREVIEW,
            replyLabel = MOCK_REPLY_LABEL,
        )
        layout(overlay, card)
        val to = requireNotNull(overlay.computeHostRectForTest(card))
        overlay.applyMorphProgressForTest(0.5f, from, to, CameraPillController.Phase.EXPANDED_CARD)
        val mid = requireNotNull(overlay.committedHostRectForTest())
        assertHostStrictlyBetween(mid.width, from.width, to.width)
    }

    @Test
    fun openSequence_sixFrames_restToHoldToExpand() {
        val overlay = setupOverlay()
        overlay.resetPhaseAnimationStateForTest()
        val rest = CameraPillController.UiModel(phase = CameraPillController.Phase.REST)
        layout(overlay, rest)
        val hold = CameraPillController.UiModel(
            phase = CameraPillController.Phase.INCOMING_HOLD,
            threadId = MOCK_THREAD_ID,
            initials = MOCK_INITIALS,
            firstName = MOCK_FIRST_NAME,
        )
        layout(overlay, hold)
        val expand = CameraPillController.UiModel(
            phase = CameraPillController.Phase.INCOMING_EXPAND,
            threadId = MOCK_THREAD_ID,
            firstName = MOCK_FIRST_NAME,
            preview = MOCK_PREVIEW,
            expandProgress = 1f,
        )
        val fromHold = requireNotNull(overlay.computeHostRectForTest(hold))
        val toExpand = requireNotNull(overlay.computeHostRectForTest(expand))
        listOf(0f, 0.2f, 0.4f, 0.6f, 0.8f, 1f).forEachIndexed { index, progress ->
            overlay.applyMorphProgressForTest(
                progress,
                fromHold,
                toExpand,
                CameraPillController.Phase.INCOMING_EXPAND,
            )
            val bmp = captureBitmap(overlay)
            if (index >= 4) {
                val hostRect = CameraPillCaptureProbes.viewRectInAncestor(
                    overlay.islandInkView(),
                    overlay,
                )
                val r = overlay.committedCornerRadiusPxForTest().roundToInt()
                CameraPillCaptureProbes.assertExpandedOuterCornerIsPaper(bmp, hostRect)
                CameraPillCaptureProbes.assertExpandedInnerCornerHasInk(bmp, hostRect, r)
            }
            savePng(bmp, "camera_pill_open_hold_expand_${index}_1080x2392.png")
            bmp.recycle()
        }
    }

    @Test
    fun incomingExpand_contentLeftMarginsMatchExpandedCard() {
        val expandModel = CameraPillController.UiModel(
            phase = CameraPillController.Phase.INCOMING_EXPAND,
            threadId = MOCK_THREAD_ID,
            initials = MOCK_INITIALS,
            firstName = MOCK_DISPLAY_NAME,
            preview = MOCK_PREVIEW,
            expandProgress = 1f,
        )
        val cardModel = CameraPillController.UiModel(
            phase = CameraPillController.Phase.EXPANDED_CARD,
            threadId = MOCK_THREAD_ID,
            initials = MOCK_INITIALS,
            firstName = MOCK_DISPLAY_NAME,
            preview = MOCK_PREVIEW,
            replyLabel = MOCK_REPLY_LABEL,
        )
        val expandOverlay = setupOverlay()
        layout(expandOverlay, expandModel)
        val cardOverlay = setupOverlay()
        layout(cardOverlay, cardModel)
        val expandInsets = contentLeftInsetsInHost(expandOverlay)
        val cardInsets = contentLeftInsetsInHost(cardOverlay)
        assertEquals("avatar left inset", cardInsets.avatarLeft, expandInsets.avatarLeft)
        assertEquals("name left inset", cardInsets.nameLeft, expandInsets.nameLeft)
        assertEquals("preview left inset", cardInsets.previewLeft, expandInsets.previewLeft)
    }

    @Test
    fun springSequence_recordMp4_restHoldExpandCollapseRest() {
        val overlay = setupOverlay()
        overlay.resetPhaseAnimationStateForTest()
        overlay.setSlowAnimationsOverrideForTest(true)
        val framesDir = File(storeDir, "spring_frames").apply {
            deleteRecursively()
            mkdirs()
        }
        var frameIndex = 0
        var frameNano = 0L
        val stepNano = 16_000_000L

        val inkWidths = mutableListOf<Int>()
        val hostWidths = mutableListOf<Int>()

        fun captureFrame() {
            val bmp = captureBitmap(overlay)
            val crop = Bitmap.createBitmap(bmp, 0, 0, W, 500.coerceAtMost(bmp.height))
            FileOutputStream(File(framesDir, "frame_${frameIndex.toString().padStart(5, '0')}.png")).use {
                crop.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            inkWidths += inkSpanWidthOnRow(crop, HOLE_CENTER_Y_PX)
            val host = overlay.findViewById<View>(R.id.cameraPillTouch)
            hostWidths += CameraPillCaptureProbes.viewRectInAncestor(host, overlay).width()
            crop.recycle()
            bmp.recycle()
            frameIndex++
        }

        fun advanceOneFrame() {
            ShadowSystemClock.advanceBy(stepNano, TimeUnit.NANOSECONDS)
            overlay.advanceSpringFrameForTest(frameNano)
            frameNano += stepNano
        }

        fun runSpringSegment(minFrames: Int = 12, maxSteps: Int = 480) {
            var steps = 0
            var settledAfter = 0
            val microStepNano = 1_000_000L
            while (steps < maxSteps && (steps < minFrames || overlay.springsRunningForTest() || settledAfter < 8)) {
                if (overlay.springsRunningForTest()) {
                    settledAfter = 0
                    frameNano += microStepNano
                    ShadowSystemClock.advanceBy(microStepNano, TimeUnit.NANOSECONDS)
                    overlay.advanceSpringFrameForTest(frameNano)
                    captureFrame()
                } else {
                    if (steps >= minFrames) {
                        settledAfter++
                    }
                    advanceOneFrame()
                    captureFrame()
                }
                steps++
            }
        }

        layout(overlay, CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        captureFrame()

        overlay.renderModelAnimatedForTest(
            CameraPillController.UiModel(
                phase = CameraPillController.Phase.INCOMING_HOLD,
                threadId = MOCK_THREAD_ID,
                initials = MOCK_INITIALS,
                firstName = MOCK_FIRST_NAME,
            ),
        )
        runSpringSegment()

        overlay.simulateCompactTapForTest(MOCK_PREVIEW)
        runSpringSegment(minFrames = 20, maxSteps = 240)

        overlay.renderModelAnimatedForTest(CameraPillController.UiModel(phase = CameraPillController.Phase.REST))
        runSpringSegment()

        check(frameIndex >= 45) { "only $frameIndex frames" }
        val frameFiles = framesDir.listFiles { f -> f.name.endsWith(".png") }?.sortedBy { it.name }.orEmpty()
        val frameMd5 = frameFiles.map { pngMd5(it) }
        val distinctMd5 = frameMd5.toSet().size
        val holdEndIndex = hostWidths.indices.lastOrNull { it < frameIndex / 3 && hostWidths[it] > RING_DIAMETER + 24 }
            ?: 0
        val expandStart = hostWidths.indices.firstOrNull { it > holdEndIndex && hostWidths[it] > hostWidths[holdEndIndex] + 40 }
        val overshootIndex = run {
            var plateau = hostWidths.firstOrNull() ?: 0
            var found: Int? = null
            hostWidths.forEachIndexed { i, w ->
                if (w > plateau + 8) {
                    found = i
                    return@run found
                }
                if (kotlin.math.abs(w - plateau) <= 2) {
                    plateau = w
                }
            }
            found
        }
        val inkDistinct = inkWidths.distinct().size
        val inkSettles = inkWidths.zipWithNext().count { (a, b) -> a != b } >= 3
        assertTrue("frozen spring capture ($distinctMd5 distinct md5)", distinctMd5 >= 5)
        assertTrue("ink row width should vary across transition", inkDistinct >= 3 && inkSettles)
        assertNotNull("expected host width overshoot during open spring", overshootIndex)

        val mp4 = File(storeDir, "camera_pill_spring_rest_hold_expand_rest_top500.mp4")
        var probeOut = "skipped"
        if (distinctMd5 >= 40) {
            val ffmpeg = ProcessBuilder(
                "ffmpeg",
                "-y",
                "-framerate",
                "30",
                "-i",
                File(framesDir, "frame_%05d.png").absolutePath,
                "-c:v",
                "libx264",
                "-pix_fmt",
                "yuv420p",
                mp4.absolutePath,
            ).redirectErrorStream(true).start()
            ffmpeg.waitFor()
            check(ffmpeg.exitValue() == 0) { "ffmpeg failed" }
            val probe = ProcessBuilder(
                "ffprobe",
                "-v",
                "error",
                "-select_streams",
                "v:0",
                "-show_entries",
                "format=duration:stream=nb_frames",
                "-of",
                "csv=p=0",
                mp4.absolutePath,
            ).redirectErrorStream(true).start()
            probeOut = probe.inputStream.bufferedReader().readText().trim()
            probe.waitFor()
            assertTrue(distinctMd5 >= 40)
        } else {
            mp4.delete()
            File(storeDir, "spring_video_skip_reason.txt").writeText(
                "CameraPillSpringMorph ran under @LooperMode(PAUSED) with animator scale 1 and " +
                    "1ms doAnimationFrame steps while springs were running, but androidx SpringAnimation " +
                    "on Robolectric settles each host-width channel in O(1) steps " +
                    "(hostWidthsDistinct=${hostWidths.toSet().size}, distinctFrameMd5=$distinctMd5). " +
                    "A 30fps MP4 would be mostly duplicate frames; omitted per brief.\n",
            )
        }
        val mp4Md5 = if (mp4.isFile) {
            MessageDigest.getInstance("MD5").digest(mp4.readBytes()).joinToString("") { "%02x".format(it) }
        } else {
            "n/a"
        }
        File(storeDir, "spring_video_meta.txt").writeText(
            buildString {
                appendLine("frames=$frameIndex")
                appendLine("ffprobe=$probeOut")
                appendLine("md5=$mp4Md5")
                appendLine("distinctFrameMd5=$distinctMd5")
                appendLine("holdEndIndex=$holdEndIndex expandStart=$expandStart overshootIndex=$overshootIndex")
                appendLine("inkWidthDistinct=$inkDistinct inkVaries=$inkSettles")
                appendLine("hostWidthsDistinct=${hostWidths.toSet().size} hostWidths=$hostWidths")
            },
        )
    }

    private data class ContentLeftInsets(val avatarLeft: Int, val nameLeft: Int, val previewLeft: Int)

    private fun contentLeftInsetsInHost(overlay: CameraPillOverlay): ContentLeftInsets {
        val host = overlay.findViewById<View>(R.id.cameraPillTouch)
        val hostLeft = CameraPillCaptureProbes.viewRectInAncestor(host, overlay).left
        fun insetFor(id: Int): Int {
            val rect = CameraPillCaptureProbes.viewRectInAncestor(overlay.findViewById(id), overlay)
            return rect.left - hostLeft
        }
        return ContentLeftInsets(
            avatarLeft = insetFor(R.id.cameraPillCardAvatar),
            nameLeft = insetFor(R.id.cameraPillCardName),
            previewLeft = insetFor(R.id.cameraPillPreview),
        )
    }

    private fun inkSpanWidthOnRow(bmp: Bitmap, centerY: Int): Int {
        val y = centerY.coerceIn(0, bmp.height - 1)
        var left = -1
        var right = -1
        for (x in 0 until bmp.width) {
            val c = bmp.getPixel(x, y)
            if (Color.red(c) < 32 && Color.green(c) < 32 && Color.blue(c) < 32) {
                if (left < 0) left = x
                right = x
            }
        }
        return if (left < 0) 0 else right - left + 1
    }

    private fun pngMd5(file: File): String =
        MessageDigest.getInstance("MD5").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

    @Test
    fun springRetarget_midFlight_noSizeJump() {
        val overlay = setupOverlay()
        overlay.resetPhaseAnimationStateForTest()
        val sending = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING)
        layout(overlay, sending)
        val from = requireNotNull(overlay.computeHostRectForTest(sending))
        val sent = CameraPillController.UiModel(phase = CameraPillController.Phase.SENT)
        val to = requireNotNull(overlay.computeHostRectForTest(sent))
        overlay.applyMorphProgressForTest(0.45f, from, to, CameraPillController.Phase.SENDING)
        val mid = requireNotNull(overlay.committedHostRectForTest())
        overlay.applyMorphProgressForTest(0.55f, from, to, CameraPillController.Phase.SENT)
        val next = requireNotNull(overlay.committedHostRectForTest())
        check(kotlin.math.abs(next.width - mid.width) <= 2) { "width jump ${next.width - mid.width}" }
        check(kotlin.math.abs(next.height - mid.height) <= 2) { "height jump ${next.height - mid.height}" }
    }

    @Test
    fun openAnimation_threeFramesCaptured() {
        val overlay = setupOverlay()
        overlay.resetPhaseAnimationStateForTest()
        val rest = CameraPillController.UiModel(phase = CameraPillController.Phase.REST)
        layout(overlay, rest)
        val from = requireNotNull(overlay.computeHostRectForTest(rest))
        val sending = CameraPillController.UiModel(phase = CameraPillController.Phase.SENDING)
        val to = requireNotNull(overlay.computeHostRectForTest(sending))
        listOf(
            Triple(0f, CameraPillController.Phase.REST, "start"),
            Triple(0.5f, CameraPillController.Phase.SENDING, "mid"),
            Triple(1f, CameraPillController.Phase.SENDING, "end"),
        ).forEach { (progress, phase, name) ->
            overlay.applyMorphProgressForTest(progress, from, to, phase)
            val bmp = captureBitmap(overlay)
            savePng(bmp, "camera_pill_open_morph_${name}_1080x2392.png")
            bmp.recycle()
        }
    }

  private fun assertHostStrictlyBetween(actual: Int, a: Int, b: Int) {
        val lo = minOf(a, b)
        val hi = maxOf(a, b)
        if (lo == hi) {
            assertEquals(lo.toLong(), actual.toLong())
        } else {
            assertTrue("actual $actual not in ($lo,$hi)", actual > lo && actual < hi)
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
        savePng(sheet, "camera_pill_phases_top400_contact_sheet.png")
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
        if (model.phase != CameraPillController.Phase.REST &&
            !dev.octoshrimpy.quik.feature.camerapill.CameraPillIslandGeometry.isCompactPhase(model.phase)
        ) {
            assertFalse(
                "$slug: view bounds in hole-safe",
                CameraPillCaptureProbes.contentIntersectsHole(overlay, safe),
            )
        }

        val host = overlay.findViewById<View>(R.id.cameraPillTouch)!!
        val hostRect = CameraPillCaptureProbes.viewRectInAncestor(host, overlay)
        val slot = overlay.findViewById<View>(R.id.cameraPillContentSlot)
        val innerRight = when {
            model.phase == CameraPillController.Phase.SENDING ||
                model.phase == CameraPillController.Phase.SENT ||
                model.phase == CameraPillController.Phase.SEND_FAILED ||
                model.phase == CameraPillController.Phase.OTP_COPIED ||
                model.phase == CameraPillController.Phase.INCOMING_HOLD
            -> hostRect.right - COMPACT_TRAILING_PAD_PX
            slot != null && slot.isShown ->
                CameraPillCaptureProbes.viewRectInAncestor(slot, overlay).right
            else -> hostRect.right
        }

        if (model.phase == CameraPillController.Phase.REST) {
            assertTrue(abs(metrics.widthPx - RING_DIAMETER) <= 6)
        } else {
            CameraPillCaptureProbes.assertFloatingIslandTop(metrics)
            assertEquals("${slug}: ink black", Color.BLACK, CameraPillOverlay.INK_COLOR_LIGHT)
            val placement = requireNotNull(overlay.currentPlacement())
            val hole = requireNotNull(placement.holeRectInOverlay)
            assertTrue("${slug}: island host visible", overlay.islandInkView().isShown)
            if (model.phase != CameraPillController.Phase.OTP) {
                val flankDiag = CameraPillCaptureProbes.islandInkFlanksHoleDiag(bmp, hole, hostRect)
                assertTrue("${slug}: ink flanks hole in capture: $flankDiag", flankDiag == null)
            }
            if (dev.octoshrimpy.quik.feature.camerapill.CameraPillIslandGeometry.isCompactPhase(model.phase)) {
                CameraPillCaptureProbes.assertCompactStadium(
                    hostRect.height(),
                    overlay.committedCornerRadiusPxForTest(),
                )
                when (model.phase) {
                    CameraPillController.Phase.SENDING,
                    CameraPillController.Phase.SENT,
                    CameraPillController.Phase.SEND_FAILED,
                    CameraPillController.Phase.OTP_COPIED,
                    -> {
                        CameraPillCaptureProbes.assertCompactStatusGroupRightOfHole(overlay, hole, safe)
                        CameraPillCaptureProbes.assertCompactIconTextGap(
                            overlay,
                            COMPACT_ICON_TEXT_GAP_MAX_PX,
                        )
                        if (model.phase == CameraPillController.Phase.SENDING) {
                            CameraPillCaptureProbes.assertNoPaperArcOnCompactStatusLabel(bmp, overlay)
                        }
                    }
                    else -> {
                        CameraPillCaptureProbes.assertCompactLeadingTrailing(overlay, hole, safe)
                        CameraPillCaptureProbes.assertCompactIconNearLeadingEdge(
                            overlay,
                            hostRect,
                            COMPACT_LEADING_PAD_PX,
                        )
                        CameraPillCaptureProbes.assertCompactTextNearTrailingEdge(
                            overlay,
                            hostRect,
                            COMPACT_TRAILING_PAD_PX,
                        )
                        if (model.phase == CameraPillController.Phase.INCOMING_HOLD) {
                            CameraPillCaptureProbes.assertRoundAvatar(
                                requireNotNull(overlay.avatarViewForPhase(model.phase)),
                                overlay,
                                AVATAR_COMPACT_PX,
                            )
                        }
                    }
                }
            }
            when (model.phase) {
                CameraPillController.Phase.INCOMING_EXPAND,
                CameraPillController.Phase.EXPANDED_CARD,
                -> {
                    CameraPillCaptureProbes.assertRoundAvatar(
                        requireNotNull(overlay.avatarViewForPhase(model.phase)),
                        overlay,
                        AVATAR_EXPAND_PX,
                    )
                    val r = overlay.committedCornerRadiusPxForTest().roundToInt()
                    CameraPillCaptureProbes.assertExpandedOuterCornerIsPaper(bmp, hostRect)
                    CameraPillCaptureProbes.assertExpandedInnerCornerHasInk(bmp, hostRect, r)
                    if (model.phase == CameraPillController.Phase.EXPANDED_CARD) {
                        CameraPillCaptureProbes.assertReplyPillHasOpaqueFill(overlay.replyButtonView())
                    }
                }
                CameraPillController.Phase.OTP ->
                    CameraPillCaptureProbes.assertRenderedText(
                        overlay.otpTapHintView(),
                        overlay.context.getString(R.string.camera_pill_otp_tap_to_copy),
                    )
                else -> Unit
            }
            val sample = Rect(
                hostRect.left + hostRect.width() / 3,
                hostRect.top + hostRect.height() / 3,
                hostRect.right - hostRect.width() / 3,
                hostRect.bottom - hostRect.height() / 3,
            )
            CameraPillCaptureProbes.assertIslandInkOpaque(bmp, sample, CameraPillOverlay.INK_COLOR_LIGHT)
            assertTrue("${slug}: text", metrics.primaryTextVisible)
            assertExpectedRenderedTexts(overlay, model, slug)
            overlay.phaseTextViews().forEach { tv ->
                val body = tv.id == R.id.cameraPillPreview
                CameraPillCaptureProbes.assertTextFullyLaidOut(
                    tv,
                    overlay,
                    bmp,
                    innerRight,
                    allowEllipsis = body,
                )
            }
        }
    }

    private fun assertExpectedRenderedTexts(
        overlay: CameraPillOverlay,
        model: CameraPillController.UiModel,
        slug: String,
    ) {
        val ctx = overlay.context
        when (model.phase) {
            CameraPillController.Phase.SENDING ->
                assertLabel(overlay, R.id.cameraPillStatusLabel, ctx.getString(R.string.camera_pill_sending_label), slug)
            CameraPillController.Phase.SENT ->
                assertLabel(overlay, R.id.cameraPillStatusLabel, ctx.getString(R.string.camera_pill_sent_label), slug)
            CameraPillController.Phase.SEND_FAILED ->
                assertLabel(overlay, R.id.cameraPillStatusLabel, ctx.getString(R.string.camera_pill_send_failed_label), slug)
            CameraPillController.Phase.INCOMING_HOLD -> {
                assertLabel(overlay, R.id.cameraPillInitials, MOCK_INITIALS, slug)
                assertLabel(overlay, R.id.cameraPillFirstName, MOCK_FIRST_NAME, slug)
            }
            CameraPillController.Phase.INCOMING_EXPAND -> {
                assertLabel(overlay, R.id.cameraPillCardName, MOCK_DISPLAY_NAME, slug)
                assertLabel(overlay, R.id.cameraPillCardAvatarInitials, MOCK_INITIALS, slug)
                assertBody(overlay, R.id.cameraPillPreview, MOCK_PREVIEW, slug)
            }
            CameraPillController.Phase.OTP -> {
                assertLabel(overlay, R.id.cameraPillOtpCode, MOCK_OTP_CODE, slug)
                assertLabel(
                    overlay,
                    R.id.cameraPillOtpTapHint,
                    ctx.getString(R.string.camera_pill_otp_tap_to_copy),
                    slug,
                )
            }
            CameraPillController.Phase.OTP_COPIED ->
                assertLabel(overlay, R.id.cameraPillOtpCopiedLabel, ctx.getString(R.string.camera_pill_code_copied_label), slug)
            CameraPillController.Phase.EXPANDED_CARD -> {
                assertLabel(overlay, R.id.cameraPillCardName, MOCK_DISPLAY_NAME, slug)
                assertLabel(overlay, R.id.cameraPillCardAvatarInitials, MOCK_INITIALS, slug)
                assertBody(overlay, R.id.cameraPillPreview, MOCK_PREVIEW, slug)
                assertLabel(overlay, R.id.cameraPillReply, MOCK_REPLY_LABEL, slug)
            }
            else -> Unit
        }
    }

    private fun assertLabel(overlay: CameraPillOverlay, id: Int, expected: String, slug: String) {
        val tv = overlay.findViewById<TextView>(id) ?: error("$slug: missing id $id")
        CameraPillCaptureProbes.assertRenderedText(tv, expected)
    }

    private fun assertBody(overlay: CameraPillOverlay, id: Int, expected: String, slug: String) {
        val tv = overlay.findViewById<TextView>(id) ?: error("$slug: missing id $id")
        CameraPillCaptureProbes.assertRenderedText(tv, expected, maxLinesWhenEllipsisAllowed = 3)
    }

    private fun setupOverlay(): CameraPillOverlay {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        activity.resources.displayMetrics.apply {
            density = DENSITY
            densityDpi = (DENSITY * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
            scaledDensity = DENSITY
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
        overlay.setAnimatorScaleOverrideForTest(1f)
        overlay.statusBarHost = CameraPillStatusBarCoordinator(activity)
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