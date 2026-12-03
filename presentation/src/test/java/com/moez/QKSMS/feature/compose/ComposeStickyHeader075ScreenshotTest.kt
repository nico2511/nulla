/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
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
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeStickyHeader075ScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        private const val DARK_LUMINANCE_MAX = 95
        private const val MIN_DARK_PIXELS_MID = 180
        val artifactDir = File("/opt/cursor/artifacts/0.2.75").apply { mkdirs() }
        val repoArtifactDir = File("/agent/repos/nulla/artifacts/0.2.75").apply { mkdirs() }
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
    fun capture_stickyHeader_flushTopAndPinnedMid_withPixelProbe() {
        val (activity, root) = prepare()
        val adapter = wireConversation(activity, root)
        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        val lm = messageList.layoutManager as LinearLayoutManager
        val strip = root.findViewById<View>(R.id.conversationMemory)

        val firstHeader = adapter.sessionRows.indexOfFirst {
            it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader
        }
        lm.scrollToPositionWithOffset(firstHeader, 0)
        ShadowLooper.idleMainLooper()
        layoutFull(root)

        val topBmp = renderCrop(root)
        val topMetrics = measureAndWrite(root, messageList, "top_of_list", topBmp)
        savePng(topBmp, "compose_sticky_top_of_list.png")
        assertTrue(
            "en-tête juste sous le bandeau (écart=${topMetrics.gapStripToHeaderText}px)",
            topMetrics.gapStripToHeaderText in 0..24,
        )
        assertEquals("un seul en-tête visible", 1, topMetrics.headerTitlesInBand)
        assertEquals(0, topMetrics.bodyBetweenStripAndHeader)
        assertTrue("padding collant vide absent", messageList.paddingTop == 0)

        val headers = adapter.sessionRows.mapIndexedNotNull { i, row ->
            if (row is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader) i else null
        }
        val marHeader = headers.getOrElse(1) { headers.first() }
        lm.scrollToPositionWithOffset(marHeader + 6, 0)
        ShadowLooper.idleMainLooper()
        layoutFull(root)

        val midBmp = renderCrop(root)
        val stickyZoneTop = strip.bottom
        val stickyZoneBottom = strip.bottom + (72 * root.resources.displayMetrics.density).toInt()
        val darkCount = countDarkPixelsInRootBand(midBmp, root, stickyZoneTop, stickyZoneBottom)
        val midMetrics = measureAndWrite(root, messageList, "mid_session", midBmp)
        midMetrics.writeExtra("dark_pixels_sticky_zone=$darkCount")
        savePng(midBmp, "compose_sticky_mid_session.png")

        assertTrue(
            "en-tête liste recyclé (collant requis)",
            messageList.findViewHolderForAdapterPosition(marHeader) == null ||
                messageList.findViewHolderForAdapterPosition(marHeader)!!.itemView.top < 0,
        )
        assertTrue(
            "pixels sombres (texte collant) dans la zone bandeau→message, count=$darkCount",
            darkCount >= MIN_DARK_PIXELS_MID,
        )
    }

    private data class Metrics(
        val stripBottom: Int,
        val gapStripToHeaderText: Int,
        val stickyOrHeaderTop: Int,
        val headerTitlesInBand: Int,
        val bodyBetweenStripAndHeader: Int,
    ) {
        fun writeExtra(line: String) {
            for (dir in listOf(artifactDir, repoArtifactDir)) {
                val path = dir.resolve("compose_sticky_measures_mid_session.txt")
                path.appendText(line + "\n")
            }
        }
    }

    private fun measureAndWrite(
        root: ConstraintLayout,
        messageList: RecyclerView,
        scenario: String,
        cropBmp: Bitmap,
    ): Metrics {
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val density = root.resources.displayMetrics.density
        val bandTop = strip.bottom
        val bandBottom = bandTop + (120 * density).toInt()
        val headerTop = findFirstHeaderTextTop(messageList, bandTop, bandBottom)
        val bodies = countVisibleBodiesBetween(messageList, strip.bottom, headerTop ?: bandBottom)
        val metrics = Metrics(
            stripBottom = strip.bottom,
            gapStripToHeaderText = (headerTop ?: bandBottom) - strip.bottom,
            stickyOrHeaderTop = headerTop ?: bandBottom,
            headerTitlesInBand = countSessionTitlesInBand(messageList, bandTop, bandBottom),
            bodyBetweenStripAndHeader = bodies,
        )
        val text = buildString {
            appendLine("scenario=$scenario")
            appendLine("strip.bottom=${metrics.stripBottom}px")
            appendLine("header_text.top=${metrics.stickyOrHeaderTop}px")
            appendLine("gap_strip_to_header=${metrics.gapStripToHeaderText}px")
            appendLine("header_titles_in_band=${metrics.headerTitlesInBand}")
            appendLine("body_lines_between=${metrics.bodyBetweenStripAndHeader}")
            appendLine("messageList.paddingTop=${messageList.paddingTop}px")
            appendLine("crop_h=${cropBmp.height}px crop_w=${cropBmp.width}px")
        }
        artifactDir.resolve("compose_sticky_measures_${scenario}.txt").writeText(text)
        repoArtifactDir.resolve("compose_sticky_measures_${scenario}.txt").writeText(text)
        return metrics
    }

    private fun countDarkPixelsInRootBand(
        cropBmp: Bitmap,
        root: ConstraintLayout,
        rootBandTop: Int,
        rootBandBottom: Int,
    ): Int {
        val toolbar = root.findViewById<View>(R.id.toolbar)
        val cropTop = toolbar.bottom
        val yStart = (rootBandTop - cropTop).coerceIn(0, cropBmp.height - 1)
        val yEnd = min(rootBandBottom - cropTop, cropBmp.height)
        if (yEnd <= yStart) return 0
        var dark = 0
        for (y in yStart until yEnd) {
            for (x in 0 until cropBmp.width) {
                val p = cropBmp.getPixel(x, y)
                val lum = (Color.red(p) * 0.299 + Color.green(p) * 0.587 + Color.blue(p) * 0.114).toInt()
                if (lum <= DARK_LUMINANCE_MAX) dark++
            }
        }
        return dark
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

    private fun findFirstHeaderTextTop(list: RecyclerView, bandTop: Int, bandBottom: Int): Int? {
        val hit = Rect()
        for (i in 0 until list.childCount) {
            val title = list.getChildAt(i).findViewById<TextView>(R.id.sessionTitle) ?: continue
            if (!title.getGlobalVisibleRect(hit)) continue
            if (hit.top < bandBottom && hit.bottom > bandTop) return hit.top
        }
        return null
    }

    private fun firstVisibleBodyTop(list: RecyclerView): Int {
        val hit = Rect()
        return (0 until list.childCount)
            .mapNotNull { i ->
                list.getChildAt(i).findViewById<TextView>(R.id.sessionRowBody)?.takeIf {
                    it.visibility == View.VISIBLE && !it.text.isNullOrBlank()
                }
            }
            .mapNotNull { body ->
                if (body.getGlobalVisibleRect(hit)) hit.top else null
            }
            .minOrNull() ?: Int.MAX_VALUE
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
        ConversationAttachmentGalleryBinder(activity).bind(
            strip,
            listOf(
                dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                    1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                    "photo", System.currentTimeMillis(), null,
                ),
            ),
        ) { }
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
        return adapter
    }

    private fun layoutFull(root: ConstraintLayout) {
        val w = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val h = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
        root.measure(w, h)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        messageList.invalidate()
        ShadowLooper.idleMainLooper()
    }

    private fun renderCrop(root: ConstraintLayout): Bitmap {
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
        return bmp
    }

    private fun savePng(bitmap: Bitmap, fileName: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(fileName)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        bitmap.recycle()
    }
}