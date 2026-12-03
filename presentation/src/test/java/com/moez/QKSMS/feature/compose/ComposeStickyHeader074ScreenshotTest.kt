/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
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
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeStickyHeader074ScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        val artifactDir = File("/opt/cursor/artifacts/0.2.74").apply { mkdirs() }
        val repoArtifactDir = File("/agent/repos/nulla/artifacts/0.2.74").apply { mkdirs() }
    }

    private lateinit var stickyDecoration: ThreadSessionStickyHeaderDecoration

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
    fun capture_stickyHeader_noDuplicate_atListTop_andVisible_midSession() {
        val (activity, root) = prepare()
        val adapter = wireConversation(activity, root)

        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        val lm = messageList.layoutManager as LinearLayoutManager
        val firstHeader = adapter.sessionRows.indexOfFirst {
            it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader
        }
        val padTop = messageList.paddingTop
        lm.scrollToPositionWithOffset(firstHeader, padTop)
        ShadowLooper.idleMainLooper()
        layoutFull(root)

        val metricsTop = measureStickyBand(root, messageList, "top_of_list")
        captureTopCrop(root, "compose_sticky_top_of_list.png")
        assertEquals(
            "un seul titre de séance sous le bandeau (haut de liste)",
            1,
            countSessionTitlesInBand(messageList, metricsTop.bandTop, metricsTop.bandBottom),
        )
        assertTrue(
            "aucun corps de message entre bandeau et en-tête (${metricsTop.gapStripToHeaderText}px)",
            metricsTop.gapStripToHeaderText >= -2,
        )
        assertTrue(
            "aucun texte parasite (corps) entre bandeau et collant",
            metricsTop.bodyBetweenStripAndHeader == 0,
        )

        val headers = adapter.sessionRows.mapIndexedNotNull { i, row ->
            if (row is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader) i else null
        }
        val marHeader = headers.getOrElse(1) { headers.first() }
        lm.scrollToPositionWithOffset(marHeader + 6, 0)
        ShadowLooper.idleMainLooper()
        layoutFull(root)

        val metricsMid = measureStickyBand(root, messageList, "mid_session")
        captureTopCrop(root, "compose_sticky_mid_session.png")
        val anchor = messageList.findViewHolderForAdapterPosition(marHeader)?.itemView
        assertTrue(
            "en-tête liste hors zone collante (top=${anchor?.top} padTop=$padTop)",
            anchor == null || anchor.top < padTop,
        )
        assertTrue(
            "collant affiché sous le bandeau",
            metricsMid.stickyOrHeaderTop >= metricsMid.stripBottom - 2,
        )
    }

    private fun countSessionTitlesInBand(list: RecyclerView, bandTop: Int, bandBottom: Int): Int {
        val hit = Rect()
        var count = 0
        for (i in 0 until list.childCount) {
            val title = list.getChildAt(i).findViewById<TextView>(R.id.sessionTitle) ?: continue
            if (!title.getGlobalVisibleRect(hit)) continue
            if (hit.top < bandBottom && hit.bottom > bandTop) count++
        }
        return count
    }

    private data class StickyBandMetrics(
        val stripBottom: Int,
        val bandTop: Int,
        val bandBottom: Int,
        val stickyOrHeaderTop: Int,
        val gapStripToHeaderText: Int,
        val bodyBetweenStripAndHeader: Int,
    )

    private fun measureStickyBand(
        root: ConstraintLayout,
        messageList: RecyclerView,
        scenario: String,
    ): StickyBandMetrics {
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val density = root.resources.displayMetrics.density
        val bandTop = strip.bottom
        val bandBottom = bandTop + (120 * density).toInt()
        val headerTop = findFirstHeaderTextTop(messageList, bandTop, bandBottom)
        val bodies = countVisibleBodiesBetween(messageList, strip.bottom, headerTop ?: bandBottom)
        val metrics = StickyBandMetrics(
            stripBottom = strip.bottom,
            bandTop = bandTop,
            bandBottom = bandBottom,
            stickyOrHeaderTop = headerTop ?: bandBottom,
            gapStripToHeaderText = (headerTop ?: bandBottom) - strip.bottom,
            bodyBetweenStripAndHeader = bodies,
        )
        val text = buildString {
            appendLine("scenario=$scenario")
            appendLine("strip.bottom=${metrics.stripBottom}px")
            appendLine("bandTop=${metrics.bandTop}px bandBottom=${metrics.bandBottom}px")
            appendLine("header_or_sticky.top=${metrics.stickyOrHeaderTop}px")
            appendLine("gap_strip_to_header=${metrics.gapStripToHeaderText}px")
            appendLine("body_lines_between=${metrics.bodyBetweenStripAndHeader}")
            appendLine("messageList.paddingTop=${messageList.paddingTop}px")
        }
        artifactDir.resolve("compose_sticky_measures_${scenario}.txt").writeText(text)
        repoArtifactDir.resolve("compose_sticky_measures_${scenario}.txt").writeText(text)
        return metrics
    }

    private fun findFirstHeaderTextTop(list: RecyclerView, bandTop: Int, bandBottom: Int): Int? {
        val hit = Rect()
        var best: Int? = null
        for (i in 0 until list.childCount) {
            val title = list.getChildAt(i).findViewById<TextView>(R.id.sessionTitle) ?: continue
            if (!title.getGlobalVisibleRect(hit)) continue
            if (hit.top < bandBottom && hit.bottom > bandTop) {
                best = hit.top
                break
            }
        }
        return best
    }

    private fun countVisibleBodiesBetween(list: RecyclerView, fromY: Int, toY: Int): Int {
        if (toY <= fromY) return 0
        val hit = Rect()
        var n = 0
        for (i in 0 until list.childCount) {
            val body = list.getChildAt(i).findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.visibility != View.VISIBLE || body.text.isNullOrBlank()) continue
            if (!body.getGlobalVisibleRect(hit)) continue
            if (hit.top < toY && hit.bottom > fromY && hit.top >= fromY - 2) n++
        }
        return n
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
        activity.setSupportActionBar(root.findViewById(R.id.toolbar))
        return activity to root
    }

    private fun wireConversation(
        activity: AppCompatActivity,
        root: ConstraintLayout,
    ): SessionThreadScreenshotAdapter {
        ComposeMemoryStripChrome.threadTopStackFixEnabled = true
        root.findViewById<View>(R.id.composeBar).visibility = View.VISIBLE
        root.findViewById<View>(R.id.composeInputTray).visibility = View.VISIBLE
        ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)

        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val gallery = listOf(
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", System.currentTimeMillis(), null,
            ),
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, gallery) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)

        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            CamilleRouxSessionFixture.messages(),
            nowMillis = CamilleRouxSessionFixture.captureNowMillis(),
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
        stickyDecoration = ThreadSessionStickyHeaderDecoration(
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
        )
        messageList.addItemDecoration(stickyDecoration)
        messageList.layoutManager = LinearLayoutManager(root.context)
        messageList.adapter = adapter
        return adapter
    }

    private fun layoutFull(root: ConstraintLayout) {
        val w = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val h = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
        root.measure(w, h)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        root.findViewById<RecyclerView>(R.id.messageList).invalidate()
        ShadowLooper.idleMainLooper()
    }

    private fun captureTopCrop(root: ConstraintLayout, fileName: String) {
        layoutFull(root)
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val toolbar = root.findViewById<View>(R.id.toolbar)
        val cropTop = toolbar.bottom.coerceAtLeast(0)
        val cropBottom = (strip.bottom + 480 * root.resources.displayMetrics.density).toInt()
            .coerceAtMost(root.height)
        val w = root.width
        val h = (cropBottom - cropTop).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply {
            translate(0f, -cropTop.toFloat())
            root.draw(this)
        }
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(fileName)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bmp.recycle()
    }
}