/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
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
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Compose077AcceptanceScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        val artifactDir = File("/opt/cursor/artifacts/0.2.77").apply { mkdirs() }
        val repoArtifactDir = File("/agent/repos/nulla/artifacts/0.2.77").apply { mkdirs() }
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
    fun dockGap_stackFromEnd_sendSlotIcons() {
        val (activity, root) = prepare()
        val extraGap = activity.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)

        measureThread(root, activity, listOf(outgoingPhotoOnly()), "thread_1_msg", extraGap)
        measureThread(root, activity, CamilleRouxSessionFixture.messagesNoMemoryStrip(), "thread_3_msg", extraGap)
        measureThread(root, activity, twentyMessages(), "thread_20_msg", extraGap)

        captureDockSendState(root, activity, text = "", file = "dock_slot_mic.png")
        captureDockSendState(root, activity, text = "Texte maquette.", file = "dock_slot_send.png")
    }

    private fun twentyMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val start = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip()
        return (1..20).map { i ->
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 77_000L + i,
                dateMillis = start + i * 60_000L,
                incoming = i % 3 == 0,
                text = if (i == 20) "Maquette fil long 20" else "Maquette fil long $i",
                showImagePart = i == 20,
                imageCount = if (i == 20) 1 else 0,
            )
        }
    }

    private fun outgoingPhotoOnly() = SessionThreadScreenshotAdapter.SessionFakeMessage(
        id = 77_101L,
        dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
        incoming = false,
        text = "",
        showImagePart = true,
        imageCount = 1,
    )

    private fun measureThread(
        root: ConstraintLayout,
        activity: AppCompatActivity,
        messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
        scenario: String,
        extraGap: Int,
    ) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val baseTop = list.resources.getDimensionPixelSize(R.dimen.thread_session_sticky_inset)
        val bottomPad = list.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)
        list.setPadding(list.paddingLeft, baseTop, list.paddingRight, bottomPad)
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            messages,
            nowMillis = messages.maxOf { it.dateMillis },
        )
        attachDecorations(list, adapter)
        val lm = LinearLayoutManager(root.context).apply { stackFromEnd = true }
        list.layoutManager = lm
        list.adapter = adapter
        layoutFull(root)
        ComposeMemoryStripChrome.applyMessageListDockPadding(list, root)
        ShadowLooper.idleMainLooper()
        repeat(3) {
            ComposeThreadDockSnap.snapNow(list)
            adapter.notifyDataSetChanged()
            layoutFull(root)
        }

        val dock = root.findViewById<View>(R.id.composeInputTray)
        val contentBottom = lastContentBottom(list)
        val gapToDock = dock.top - contentBottom
        val metrics = buildString {
            appendLine("scenario=$scenario")
            appendLine("itemCount=${adapter.itemCount}")
            appendLine("stackFromEnd=${lm.stackFromEnd}")
            appendLine("list_top=${list.top}px list_bottom=${list.bottom}px dock_top=${dock.top}px")
            appendLine("content_bottom=${contentBottom}px")
            appendLine("last_content_bottom_to_dock_top=${gapToDock}px")
            appendLine("messageList.paddingTop=${list.paddingTop}px paddingBottom=${list.paddingBottom}px (expected≈$extraGap)")
            appendLine("visible_children=${list.childCount}")
            appendItemRows(list, adapter)
        }
        writeMetrics("dock_gap_measures_$scenario.txt", metrics)
        captureBottomCrop(root, "compose_${scenario}_above_dock.png")

        if (scenario == "thread_20_msg") {
            val lastChildText = findVisibleTextContaining(list, "Maquette fil long 20")
            assertTrue("message 20 visible en bas du fil", lastChildText)
        }

        val relativeBottomGap = list.height - list.paddingBottom - (contentBottom - list.top)
        appendMetrics(scenario, "relative_bottom_gap=${relativeBottomGap}px")
        assertEquals("padding bas du fil", extraGap, list.paddingBottom)
        val shortThread = adapter.itemCount <= 8
        if (shortThread) {
            assertTrue(
                "$scenario : vide poussé en haut (paddingTop=${list.paddingTop}px > $baseTop)",
                list.paddingTop > baseTop,
            )
            assertTrue(
                "$scenario : gap dock réduit (=${gapToDock}px, 0.2.76≈737)",
                gapToDock < 280,
            )
        } else {
            assertEquals(
                "dernier index visible",
                adapter.itemCount - 1,
                lm.findLastCompletelyVisibleItemPosition(),
            )
            assertTrue(
                "$scenario : fil long ancré (gap=${gapToDock}px, paddingTop=${list.paddingTop})",
                list.paddingTop == baseTop && gapToDock < 220,
            )
        }
    }

    private fun StringBuilder.appendItemRows(list: RecyclerView, adapter: SessionThreadScreenshotAdapter) {
        append("adapter_positions:\n")
        for (pos in 0 until adapter.itemCount) {
            val type = adapter.getItemViewType(pos)
            val vh = list.findViewHolderForAdapterPosition(pos)?.itemView
            append("  pos=$pos type=${viewTypeLabel(type)}($type) height_px=${vh?.height ?: -1}\n")
        }
        append("visible_layout:\n")
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            val pos = list.getChildAdapterPosition(child)
            val type = if (pos >= 0) adapter.getItemViewType(pos) else -1
            append(
                "  childIndex=$i adapterPos=$pos type=${viewTypeLabel(type)} top=${child.top}px bottom=${child.bottom}px h=${child.height}px\n",
            )
        }
    }

    private fun viewTypeLabel(type: Int) = when (type) {
        SessionThreadScreenshotAdapter.VIEW_TYPE_SESSION_HEADER -> "SESSION_HEADER"
        SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN -> "MSG_IN"
        SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT -> "MSG_OUT"
        SessionThreadScreenshotAdapter.VIEW_TYPE_SESSION_SILENCE -> "SILENCE"
        SessionThreadScreenshotAdapter.VIEW_TYPE_SANS_REPONSE -> "SANS_REPONSE"
        else -> "OTHER($type)"
    }

    private fun captureDockSendState(
        root: ConstraintLayout,
        activity: AppCompatActivity,
        text: String,
        file: String,
    ) {
        val send = root.findViewById<ImageView>(R.id.send)
        val micLegacy = root.findViewById<View>(R.id.recordAudioMsg)
        val message = root.findViewById<TextView>(R.id.message)
        micLegacy.visibility = View.GONE
        message.setText(text)
        val showSend = text.isNotBlank()
        val mic = !showSend
        send.visibility = View.VISIBLE
        send.setImageResource(
            if (mic) R.drawable.rams_ic_mic_stroke else R.drawable.ic_send_black_24dp,
        )
        layoutFull(root)
        val dock = root.findViewById<View>(R.id.composeInputTray)
        val crop = Rect(send.left - 24, dock.top, send.right + 24, dock.bottom)
        val bmp = Bitmap.createBitmap(crop.width(), crop.height(), Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply {
            translate(-crop.left.toFloat(), -crop.top.toFloat())
            root.draw(this)
        }
        savePng(bmp, file)
        assertEquals(View.GONE, micLegacy.visibility)
    }

    private fun attachDecorations(list: RecyclerView, @Suppress("UNUSED_PARAMETER") adapter: SessionThreadScreenshotAdapter) {
        list.addItemDecoration(
            dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration(
                list.resources,
            ),
        )
    }

    private fun findVisibleTextContaining(list: RecyclerView, needle: String): Boolean {
        for (i in 0 until list.childCount) {
            val body = list.getChildAt(i).findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.text?.toString()?.contains(needle) == true) return true
        }
        return false
    }

    private fun lastContentBottom(list: RecyclerView): Int {
        var maxBottom = list.top
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            maxBottom = maxOf(maxBottom, child.bottom)
        }
        return maxBottom
    }

    private fun prepare(activity: AppCompatActivity): Pair<AppCompatActivity, ConstraintLayout> {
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

    private fun prepare(): Pair<AppCompatActivity, ConstraintLayout> {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        return prepare(activity)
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

    private fun appendMetrics(scenario: String, line: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            val file = dir.resolve("dock_gap_measures_$scenario.txt")
            if (file.exists()) file.appendText("$line\n")
        }
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        bitmap.recycle()
    }
}