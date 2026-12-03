/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.provider.Telephony
import android.view.LayoutInflater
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
import dev.octoshrimpy.quik.feature.compose.sessions.SessionMessageRowBinder
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionStickyHeaderDecoration
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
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
class Compose075AcceptanceScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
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
    fun capture_galleryRealmPath_shortThread_longThread_outgoingPhotoOnly() {
        val (activity, root) = prepare()
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val galleryBinder = ConversationAttachmentGalleryBinder(activity)
        val realmLike = galleryMaquetteMessages()
        val fromData = ConversationAttachmentGallery.fromMessages(realmLike)
        assertEquals(2, fromData.size)
        galleryBinder.bind(strip, fromData) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
        assertTrue(strip.memoryCapsuleRow.childCount >= 2)

        val shortAdapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            CamilleRouxSessionFixture.messagesNoMemoryStrip(),
            nowMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
        )
        captureThread(root, shortAdapter, "compose_short_thread_top.png", "short_thread")
        val shortGap = gapStripToFirstHeader(root)
        assertTrue("fil court sans grand vide (${shortGap}px)", shortGap in 0..48)

        val longAdapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            CamilleRouxSessionFixture.messages(),
            nowMillis = CamilleRouxSessionFixture.captureNowMillis(),
            toolbarSubtitleOverride = CamilleRouxSessionFixture.TOOLBAR_SUBTITLE,
        )
        captureThread(root, longAdapter, "compose_long_thread_top.png", "long_thread", stackFromEnd = true)

        captureOutgoingPhotoOnlyRow(activity)
    }

    private fun galleryMaquetteMessages(): List<Message> {
        val incoming = Message().apply {
            id = 75_001
            threadId = 1
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            date = 1L
            attachmentType = Message.AttachmentType.IMAGE
            parts.add(MmsPart().apply { id = 75010; messageId = 75_001; type = "image/jpeg"; name = "salon-maquette.jpg" })
        }
        val outgoing = Message().apply {
            id = 75_002
            threadId = 1
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_SENT
            date = 2L
            attachmentType = Message.AttachmentType.IMAGE
            parts.add(MmsPart().apply { id = 75020; messageId = 75_002; type = "image/jpeg"; name = "terrasse-maquette.jpg" })
        }
        return listOf(outgoing, incoming)
    }

    private fun gapStripToFirstHeader(root: ConstraintLayout): Int {
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val hit = Rect()
        for (i in 0 until list.childCount) {
            val title = list.getChildAt(i).findViewById<TextView>(R.id.sessionTitle) ?: continue
            if (title.getGlobalVisibleRect(hit)) return hit.top - strip.bottom
        }
        return list.top - strip.bottom
    }

    private fun captureThread(
        root: ConstraintLayout,
        adapter: SessionThreadScreenshotAdapter,
        fileName: String,
        scenario: String,
        stackFromEnd: Boolean = false,
    ) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val lm = LinearLayoutManager(root.context)
        lm.stackFromEnd = stackFromEnd
        list.layoutManager = lm
        list.adapter = adapter
        ComposeThreadShortStackPolicy.apply(list, adapter.itemCount)
        if (stackFromEnd) {
            list.scrollToPosition(adapter.itemCount - 1)
        } else {
            lm.scrollToPositionWithOffset(0, 0)
        }
        layoutFull(root)
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val gap = gapStripToFirstHeader(root)
        val metrics = buildString {
            appendLine("scenario=$scenario")
            appendLine("stackFromEnd=$stackFromEnd itemCount=${adapter.itemCount}")
            appendLine("strip.bottom=${strip.bottom}px")
            appendLine("gap_strip_to_first_header=${gap}px")
            appendLine("messageList.paddingTop=${list.paddingTop}px")
        }
        artifactDir.resolve("compose_gap_measures_$scenario.txt").writeText(metrics)
        repoArtifactDir.resolve("compose_gap_measures_$scenario.txt").writeText(metrics)
        captureTopCrop(root, fileName)
    }

    private fun captureOutgoingPhotoOnlyRow(activity: AppCompatActivity) {
        val row = LayoutInflater.from(activity).inflate(R.layout.thread_session_message_row, null, false)
        SessionMessageRowBinder.bindChromeShell(
            row,
            dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.MessageChrome(
                marginLabel = "18:19",
                showAxisNode = true,
                axisIsMe = true,
                showOutgoingRule = true,
                showOutgoingShortDash = false,
                showIncomingGroupRule = false,
                showAuthorLabel = true,
                isFirstInSession = true,
                isLastInSession = true,
            ),
            isOutgoing = true,
            outgoingPaper = false,
        )
        SessionMessageRowBinder.bindAuthorLabel(row, activity.getString(R.string.thread_author_you), true)
        row.findViewById<TextView>(R.id.sessionRowBody).visibility = View.GONE
        SessionMessageRowBinder.bindAttachmentsVisible(row, true)
        val col = row.findViewById<View>(R.id.sessionContentColumn)
        assertEquals(null, col.background)
        row.measure(
            View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        row.layout(0, 0, row.measuredWidth, row.measuredHeight)
        val bmp = Bitmap.createBitmap(row.measuredWidth, row.measuredHeight, Bitmap.Config.ARGB_8888)
        row.draw(Canvas(bmp))
        savePng(bmp, "outgoing_photo_only_author.png")
        val colH = col.height
        val attachTop = row.findViewById<View>(R.id.sessionAttachments).top
        val metrics = "content_column_h=${colH}px attach_top=${attachTop}px col_bg_absent=true\n"
        artifactDir.resolve("outgoing_photo_only_measures_px.txt").writeText(metrics)
        repoArtifactDir.resolve("outgoing_photo_only_measures_px.txt").writeText(metrics)
        assertTrue("colonne sans fond gris", col.background == null)
        assertTrue("pj sous l'étiquette (attach=${attachTop} col=${col.bottom})", attachTop >= col.top)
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
        ComposeMemoryStripChrome.threadTopStackFixEnabled = true
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
        return activity to root
    }

    private fun layoutFull(root: ConstraintLayout) {
        val w = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val h = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
        root.measure(w, h)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        ShadowLooper.idleMainLooper()
    }

    private fun captureTopCrop(root: ConstraintLayout, fileName: String) {
        layoutFull(root)
        val strip = root.findViewById<View>(R.id.conversationMemory)
        val toolbar = root.findViewById<View>(R.id.toolbar)
        val cropTop = toolbar.bottom
        val cropBottom = (strip.bottom + 420 * root.resources.displayMetrics.density).toInt().coerceAtMost(root.height)
        val bmp = Bitmap.createBitmap(root.width, cropBottom - cropTop, Bitmap.Config.ARGB_8888)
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