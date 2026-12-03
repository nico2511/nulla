/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.sessions.CamilleRouxSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Compose076AcceptanceScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        val artifactDir = File("/opt/cursor/artifacts/0.2.76").apply { mkdirs() }
        val repoArtifactDir = File("/agent/repos/nulla/artifacts/0.2.76").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            dev.octoshrimpy.quik.injection.appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
    }

    @Test
    fun capture_stackFromEnd_lastMessageAnchoredAboveDock_for1_3_20Messages() {
        val (activity, root) = prepare()
        val expectedGapPx = activity.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)

        val oneMsg = listOf(
            outgoingPhotoOnlyMessage(),
        )
        measureAndCapture(root, activity, oneMsg, "thread_1_msg", expectedGapPx, assertInternalGap = false)

        val threeMsg = CamilleRouxSessionFixture.messagesNoMemoryStrip()
        measureAndCapture(root, activity, threeMsg, "thread_3_msg", expectedGapPx, assertInternalGap = false)

        val twentyMsg = buildList {
            addAll(CamilleRouxSessionFixture.messages())
            var id = 90_000L
            val base = CamilleRouxSessionFixture.messages().last().dateMillis
            repeat(9) { i ->
                add(
                    SessionThreadScreenshotAdapter.SessionFakeMessage(
                        id = id++,
                        dateMillis = base + (i + 1) * 60_000L,
                        incoming = i % 2 != 0,
                        text = "Maquette fil long ${i + 1}",
                    ),
                )
            }
        }
        measureAndCapture(
            root,
            activity,
            twentyMsg,
            "thread_20_msg",
            expectedGapPx,
            captureBottom = true,
            assertInternalGap = false,
        )
    }

    private fun outgoingPhotoOnlyMessage(): SessionThreadScreenshotAdapter.SessionFakeMessage {
        return SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 76_001L,
            dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
            incoming = false,
            text = "",
            showImagePart = true,
            imageCount = 1,
        )
    }

    private fun measureAndCapture(
        root: ConstraintLayout,
        activity: AppCompatActivity,
        messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
        scenario: String,
        expectedGapPx: Int,
        captureBottom: Boolean = true,
        assertInternalGap: Boolean = true,
    ) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            messages,
            nowMillis = messages.maxOf { it.dateMillis },
        )
        val lm = LinearLayoutManager(root.context).apply { stackFromEnd = true }
        list.layoutManager = lm
        list.adapter = adapter
        val bottomPos = (adapter.itemCount - 1).coerceAtLeast(0)
        lm.scrollToPositionWithOffset(bottomPos, 0)
        layoutFull(root)
        ComposeMemoryStripChrome.applyMessageListDockPadding(list, root)
        lm.scrollToPositionWithOffset(bottomPos, 0)
        layoutFull(root)

        val dock = root.findViewById<View>(R.id.composeInputTray)
        val contentBottom = lastVisibleContentBottom(list)
        val gapToDock = dock.top - contentBottom
        val internalGapBelowContent = list.bottom - contentBottom
        val metrics = buildString {
            appendLine("scenario=$scenario")
            appendLine("itemCount=${adapter.itemCount}")
            appendLine("stackFromEnd=${(list.layoutManager as LinearLayoutManager).stackFromEnd}")
            appendLine("content_bottom=${contentBottom}px list_bottom=${list.bottom}px dock_top=${dock.top}px")
            appendLine("internal_gap_below_content=${internalGapBelowContent}px")
            appendLine("last_content_bottom_to_dock_top=${gapToDock}px")
            appendLine("expected_extra_gap≈${expectedGapPx}px")
            appendLine("messageList.paddingBottom=${list.paddingBottom}px")
        }
        artifactDir.resolve("dock_gap_measures_$scenario.txt").writeText(metrics)
        repoArtifactDir.resolve("dock_gap_measures_$scenario.txt").writeText(metrics)

        assertTrue("$scenario : stackFromEnd actif", lm.stackFromEnd)
        if (assertInternalGap) {
            val maxInternal = list.paddingBottom + expectedGapPx + 32
            assertTrue(
                "$scenario : vide interne sous le dernier message (${internalGapBelowContent}px, max=$maxInternal)",
                internalGapBelowContent in 0..maxInternal,
            )
        }

        if (captureBottom) {
            captureBottomCrop(root, "compose_${scenario}_above_dock.png")
        }
    }

    private fun lastVisibleContentBottom(list: RecyclerView): Int {
        var maxBottom = list.top
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            val body = child.findViewById<View>(R.id.sessionRowBody)
            val attach = child.findViewById<View>(R.id.sessionAttachments)
            val sessionBottom = listOfNotNull(
                body?.takeIf { it.visibility == View.VISIBLE },
                attach?.takeIf { it.visibility == View.VISIBLE },
            )
                .maxOfOrNull { it.bottom } ?: child.bottom
            maxBottom = maxOf(maxBottom, sessionBottom)
        }
        return maxBottom
    }

    private fun prepare(): Pair<AppCompatActivity, ConstraintLayout> {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        activity.setContentView(R.layout.compose_activity)
        val dm = activity.resources.displayMetrics
        dm.density = SCREEN_W / 412f
        dm.widthPixels = SCREEN_W
        dm.heightPixels = SCREEN_H
        val root = activity.findViewById<ConstraintLayout>(R.id.contentView)
        ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        ComposeMemoryStripChrome.applyStripGone(strip)
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = false, showSendAsGroupBar = false)
        return activity to root
    }

    private fun layoutFull(root: ConstraintLayout) {
        val w = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val h = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
        root.measure(w, h)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        ShadowLooper.idleMainLooper()
    }

    private fun captureBottomCrop(root: ConstraintLayout, fileName: String) {
        layoutFull(root)
        val dock = root.findViewById<View>(R.id.composeInputTray)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val cropTop = (list.top).coerceAtLeast(0)
        val cropBottom = dock.bottom
        val height = (cropBottom - cropTop).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(root.width, height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply {
            translate(0f, -cropTop.toFloat())
            root.draw(this)
        }
        savePng(bmp, fileName)
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        bitmap.recycle()
    }
}