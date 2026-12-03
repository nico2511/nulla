/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.sessions.CamilleRouxSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionStickyHeaderDecoration
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeScrollTopOverlapScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        val artifactDir: File = File("/opt/cursor/artifacts/0.2.72").apply { mkdirs() }
        val repoArtifactDir: File = File("/agent/repos/nulla/artifacts/0.2.72").apply { mkdirs() }
    }

    @Before
    fun init() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            dev.octoshrimpy.quik.injection.appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
    }

    @Test
    fun capture_scrollTop_overlap_beforeAndAfter_partialScroll() {
        val (activity, root) = prepare()
        wireConversation(activity, root)
        partialScroll(root)
        layoutFull(root)

        ComposeMemoryStripChrome.threadTopStackFixEnabled = false
        layoutFull(root)
        val metricsBefore = measureTopStack(root)
        captureRootCrop(root, "compose_scroll_top_avant.png")
        writeMetrics("compose_scroll_top_measures_avant.txt", metricsBefore)

        ComposeMemoryStripChrome.threadTopStackFixEnabled = true
        ComposeMemoryStripChrome.applyMessageListTop(
            root,
            showMemoryStrip = true,
            showSendAsGroupBar = false,
        )
        layoutFull(root)
        partialScroll(root)
        layoutFull(root)
        val metricsAfter = measureTopStack(root)
        captureRootCrop(root, "compose_scroll_top_apres.png")
        writeMetrics("compose_scroll_top_measures_apres.txt", metricsAfter)

        assertTrue(
            "liste sous bandeau: ${metricsAfter.listTop} >= ${metricsAfter.stripBottom}",
            metricsAfter.listTop >= metricsAfter.stripBottom - 1,
        )
        assertTrue(
            "pas d'écart bandeau → liste (écart=${metricsAfter.gapStripToList}px)",
            kotlin.math.abs(metricsAfter.gapStripToList) <= 2,
        )
        assertTrue(
            "corps message sous bandeau quand scrollé",
            metricsAfter.lowestBodyTopOnScreen >= metricsAfter.stripBottom - 2,
        )
    }

    private data class TopMetrics(
        val stripTop: Int,
        val stripBottom: Int,
        val listTop: Int,
        val gapStripToList: Int,
        val stickyTopInList: Int,
        val lowestBodyTopOnScreen: Int,
    )

    private fun measureTopStack(root: ConstraintLayout): TopMetrics {
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        val listTop = messageList.top
        val stripBottom = strip.bottom
        val stickyTop = messageList.paddingTop
        val lowestBody = (0 until messageList.childCount)
            .mapNotNull { i ->
                messageList.getChildAt(i).findViewById<TextView>(R.id.sessionRowBody)
            }
            .minOfOrNull { messageList.top + it.top + it.paddingTop } ?: listTop + stickyTop
        return TopMetrics(
            stripTop = strip.top,
            stripBottom = stripBottom,
            listTop = listTop,
            gapStripToList = listTop - stripBottom,
            stickyTopInList = stickyTop,
            lowestBodyTopOnScreen = lowestBody,
        )
    }

    private fun writeMetrics(name: String, m: TopMetrics) {
        val text = buildString {
            appendLine("strip.top=${m.stripTop}px strip.bottom=${m.stripBottom}px")
            appendLine("messageList.top=${m.listTop}px gapStripToList=${m.gapStripToList}px")
            appendLine("messageList.paddingTop(sticky)=${m.stickyTopInList}px")
            appendLine("lowestBodyTopOnScreen=${m.lowestBodyTopOnScreen}px")
        }
        artifactDir.resolve(name).writeText(text)
        repoArtifactDir.resolve(name).writeText(text)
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
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        activity.setSupportActionBar(toolbar)
        return activity to root
    }

    private fun wireConversation(activity: AppCompatActivity, root: ConstraintLayout) {
        root.findViewById<View>(R.id.composeBar).visibility = View.VISIBLE
        root.findViewById<View>(R.id.composeInputTray).visibility = View.VISIBLE
        ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)

        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val galleryItems = listOf(
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", System.currentTimeMillis(), null,
            ),
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                2L, 11L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", System.currentTimeMillis() - 1, null,
            ),
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                3L, 12L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.VCARD,
                "carte", System.currentTimeMillis() - 2, null,
            ),
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, galleryItems) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)

        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        val now = CamilleRouxSessionFixture.captureNowMillis()
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            CamilleRouxSessionFixture.messages(),
            nowMillis = now,
            toolbarSubtitleOverride = CamilleRouxSessionFixture.TOOLBAR_SUBTITLE,
        )
        ThreadSessionToolbar.applySessionsChrome(
            avatar = root.findViewById(R.id.toolbarAvatar),
            title = root.findViewById(R.id.toolbarTitle),
            subtitle = root.findViewById(R.id.toolbarSubtitle),
            displayName = "Camille Roux",
            sessionsSubtitle = CamilleRouxSessionFixture.TOOLBAR_SUBTITLE,
            initials = "CR",
        )
        messageList.addItemDecoration(ThreadSessionAxisLineDecoration(root.resources))
        messageList.addItemDecoration(
            ThreadSessionStickyHeaderDecoration(
                headerLayoutRes = R.layout.thread_list_session_header,
                isHeaderPosition = { pos ->
                    adapter.sessionRows.getOrNull(pos) is
                        dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader
                },
                bindHeader = { view, pos ->
                    val row = adapter.sessionRows[pos] as
                        dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader
                    dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionRowBinder(
                        root.context,
                        DateFormatter(root.context),
                    ).bindHeader(view, row)
                },
            ),
        )
        messageList.layoutManager = LinearLayoutManager(root.context)
        messageList.adapter = adapter
    }

    private fun partialScroll(root: ConstraintLayout) {
        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        val lm = messageList.layoutManager as LinearLayoutManager
        lm.stackFromEnd = false
        val headerIndex = (messageList.adapter as SessionThreadScreenshotAdapter).sessionRows
            .indexOfFirst { it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader }
        val offset = (80 * root.resources.displayMetrics.density).toInt()
        lm.scrollToPositionWithOffset(headerIndex.coerceAtLeast(0), offset)
        ShadowLooper.idleMainLooper()
    }

    private fun layoutFull(root: ConstraintLayout) {
        val w = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val h = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
        root.measure(w, h)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        ShadowLooper.idleMainLooper()
    }

    private fun captureRootCrop(root: ConstraintLayout, fileName: String) {
        layoutFull(root)
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val toolbar = root.findViewById<View>(R.id.toolbar)
        val cropTop = toolbar.bottom.coerceAtLeast(0)
        val cropBottom = (strip.bottom + 420 * root.resources.displayMetrics.density).toInt()
            .coerceAtMost(root.height)
        val w = root.width
        val h = (cropBottom - cropTop).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.translate(0f, -cropTop.toFloat())
        root.draw(canvas)
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(fileName)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bmp.recycle()
    }
}