/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.ImageView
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
import org.junit.Assert.assertEquals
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Compose078AcceptanceScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        val artifactDir = File("/opt/cursor/artifacts/0.2.78").apply { mkdirs() }
        val repoArtifactDir = File("/agent/repos/nulla/artifacts/0.2.78").apply { mkdirs() }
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
    fun dockGap_allItemsVisibleWhenFit_noDynamicPaddingTop() {
        val (activity, root) = prepare()
        val extraGap = activity.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)

        measureThread(root, listOf(outgoingPhotoOnly()), "thread_1_msg", extraGap)
        measureThread(root, CamilleRouxSessionFixture.messagesNoMemoryStrip(), "thread_3_msg", extraGap)
        measureThread(root, twentyMessages(), "thread_20_msg", extraGap)
    }

    private fun twentyMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val start = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip()
        return (1..20).map { i ->
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 78_000L + i,
                dateMillis = start + i * 60_000L,
                incoming = i % 3 == 0,
                text = if (i == 20) "Maquette fil long 20" else "Maquette fil long $i",
                showImagePart = i == 20,
                imageCount = if (i == 20) 1 else 0,
            )
        }
    }

    private fun outgoingPhotoOnly() = SessionThreadScreenshotAdapter.SessionFakeMessage(
        id = 78_101L,
        dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
        incoming = false,
        text = "",
        showImagePart = true,
        imageCount = 1,
    )

    private fun measureThread(
        root: ConstraintLayout,
        messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
        scenario: String,
        extraGap: Int,
    ) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val baseTop = list.resources.getDimensionPixelSize(R.dimen.thread_session_sticky_inset)
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            messages,
            nowMillis = messages.maxOf { it.dateMillis },
        )
        list.addItemDecoration(
            dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration(list.resources),
        )
        val lm = LinearLayoutManager(root.context).apply { stackFromEnd = true }
        list.layoutManager = lm
        list.adapter = adapter
        layoutFull(root)
        ComposeMemoryStripChrome.applyMessageListDockPadding(list, root)
        ShadowLooper.idleMainLooper()
        ComposeThreadDockSnap.snapNow(list)
        ShadowLooper.idleMainLooper()
        layoutFull(root)

        val dock = root.findViewById<View>(R.id.composeInputTray)
        val maxChildBottomRel = maxChildBottomInList(list)
        val contentBottomAbs = list.top + maxChildBottomRel
        val gapToDock = dock.top - contentBottomAbs
        val innerGapAboveDock = list.height - list.paddingBottom - maxChildBottomRel
        val positionTable = positionVisibilityTable(list, adapter, lm)

        val metrics = buildString {
            appendLine("scenario=$scenario")
            appendLine("itemCount=${adapter.itemCount}")
            appendLine("stackFromEnd=${lm.stackFromEnd}")
            appendLine("list_top=${list.top}px list_bottom=${list.bottom}px dock_top=${dock.top}px list_height=${list.height}px")
            appendLine("content_bottom_rel=${maxChildBottomRel}px content_bottom_abs=${contentBottomAbs}px")
            appendLine("last_content_bottom_to_dock_top=${gapToDock}px")
            appendLine("inner_gap_above_paddingBottom=${innerGapAboveDock}px")
            appendLine("messageList.paddingTop=${list.paddingTop}px paddingBottom=${list.paddingBottom}px (baseTop=$baseTop expectedBottom≈$extraGap)")
            appendLine(positionTable)
        }
        writeMetrics("dock_gap_measures_$scenario.txt", metrics)
        captureBottomCrop(root, "compose_${scenario}_above_dock.png")

        assertEquals("pas de paddingTop dynamique", baseTop, list.paddingTop)
        assertEquals("padding bas", extraGap, list.paddingBottom)
        assertTrue("stackFromEnd actif", lm.stackFromEnd)

        val tolerance = extraGap + 28
        assertTrue(
            "$scenario écart dock ${gapToDock}px inner=$innerGapAboveDock (attendu ≤$tolerance)",
            gapToDock in 0..tolerance && innerGapAboveDock in 0..tolerance,
        )

        if (adapter.itemCount <= 8) {
            assertTrue(
                "$scenario : premier item visible (pos=${lm.findFirstVisibleItemPosition()})",
                lm.findFirstVisibleItemPosition() == 0,
            )
            for (pos in 0 until adapter.itemCount) {
                assertTrue(
                    "pos $pos doit être visible (fil court)",
                    isPositionVisible(list, lm, pos),
                )
            }
            if (scenario == "thread_3_msg") {
                assertTrue(
                    "en-tête + 1er message Camille visibles",
                    findVisibleTextContaining(list, "Bonjour, petite visite"),
                )
            }
        } else {
            assertEquals(
                "dernier index visible",
                adapter.itemCount - 1,
                lm.findLastCompletelyVisibleItemPosition(),
            )
            assertTrue(
                "message 20 visible",
                findVisibleTextContaining(list, "Maquette fil long 20"),
            )
        }
    }

    private fun positionVisibilityTable(
        list: RecyclerView,
        adapter: SessionThreadScreenshotAdapter,
        lm: LinearLayoutManager,
    ): String = buildString {
        appendLine("positions_visibility:")
        for (pos in 0 until adapter.itemCount) {
            val visible = isPositionVisible(list, lm, pos)
            val view = lm.findViewByPosition(pos)
            val top = view?.top ?: -1
            val bottom = view?.bottom ?: -1
            appendLine("  pos=$pos type=${viewTypeLabel(adapter.getItemViewType(pos))} visible=$visible top=${top}px bottom=${bottom}px")
        }
    }

    private fun isPositionVisible(list: RecyclerView, lm: LinearLayoutManager, position: Int): Boolean {
        val view = lm.findViewByPosition(position) ?: return false
        val top = view.top
        val bottom = view.bottom
        return top < list.height && bottom > list.paddingTop
    }

    private fun viewTypeLabel(type: Int) = when (type) {
        SessionThreadScreenshotAdapter.VIEW_TYPE_SESSION_HEADER -> "SESSION_HEADER"
        SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN -> "MSG_IN"
        SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT -> "MSG_OUT"
        SessionThreadScreenshotAdapter.VIEW_TYPE_SESSION_SILENCE -> "SILENCE"
        SessionThreadScreenshotAdapter.VIEW_TYPE_SANS_REPONSE -> "SANS_REPONSE"
        else -> "OTHER($type)"
    }

    private fun findVisibleTextContaining(list: RecyclerView, needle: String): Boolean {
        for (i in 0 until list.childCount) {
            list.getChildAt(i).findViewById<TextView>(R.id.sessionRowBody)?.let { body ->
                if (body.text?.toString()?.contains(needle) == true) return true
            }
            list.getChildAt(i).findViewById<TextView>(R.id.sessionTitle)?.let { title ->
                if (title.text?.toString()?.contains(needle) == true) return true
            }
        }
        return false
    }

    private fun maxChildBottomInList(list: RecyclerView): Int {
        var maxBottom = 0
        for (i in 0 until list.childCount) {
            maxBottom = maxOf(maxBottom, list.getChildAt(i).bottom)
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
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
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
        val cropTop = list.top
        val height = (dock.bottom - cropTop).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(root.width, height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply {
            translate(0f, -cropTop.toFloat())
            root.draw(this)
        }
        savePng(bmp, fileName)
    }

    private fun writeMetrics(name: String, body: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            dir.resolve(name).writeText(body)
        }
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        bitmap.recycle()
    }
}