/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.provider.Telephony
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
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.widget.BubbleImageView
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.sessions.CamilleRouxSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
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
class Compose081AcceptanceScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.81").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.81").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun gallery_fullScreen_toolbarCamille_threadWithPhoto() {
        val (activity, root) = prepareCompose()
        wireGallery(root, activity)
        val incomingPhoto = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 81_301L,
            dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
            incoming = true,
            text = "",
            showImagePart = true,
            imageCount = 1,
        )
        val text = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 81_302L,
            dateMillis = incomingPhoto.dateMillis + 60_000,
            incoming = true,
            text = "La terrasse est prête pour la mise en ligne sur bnb-dinan.fr.",
        )
        bindThread(root, listOf(incomingPhoto, text))
        layout(root)
        saveFull(root, "compose_gallery_strip_with_toolbar.png")
        assertEquals("Camille Roux", root.findViewById<TextView>(R.id.toolbarTitle).text.toString())
    }

    @Test
    fun outgoingPhotoOnly_visibleWidthHeightAndGap() {
        val (_, root) = prepareCompose()
        val textOnly = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 81_401L,
            dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
            incoming = false,
            text = "OK pour jeudi, je passe vers dix-huit heures avec les clés du gîte.",
        )
        val textAdapter = bindThread(root, listOf(textOnly))
        layout(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val textRow = bindMessageRow(list, textAdapter, SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT)
        val textColWidth = textRow.findViewById<View>(R.id.sessionContentColumn).width

        val photoMsg = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 81_402L,
            dateMillis = textOnly.dateMillis + 120_000,
            incoming = false,
            text = "",
            showImagePart = true,
            imageCount = 1,
        )
        val photoAdapter = bindThread(root, listOf(photoMsg))
        layout(root)
        val photoRow = bindMessageRow(list, photoAdapter, SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT)

        val column = photoRow.findViewById<View>(R.id.sessionContentColumn)
        val attachments = photoRow.findViewById<View>(R.id.sessionAttachments)
        val parts = photoRow.findViewById<View>(R.id.sessionParts)
        val thumb = findThumbnail(photoRow)

        val timeTop = photoRow.findViewById<View>(R.id.sessionMarginTime).top
        val photoTop = attachments.top
        val gapPx = photoTop - timeTop

        val metrics = """
            text_column_width=${textColWidth}px
            attachments_w=${attachments.width}px attachments_h=${attachments.height}px
            parts_visibility=${parts.visibility} thumbnail_visible=${thumb.visibility}
            marginTime_top=${timeTop}px attachments_top=${photoTop}px gap=${gapPx}px
            content_column_visibility=${column.visibility}
        """.trimIndent() + "\n"
        repoDir.mkdirs()
        File(repoDir, "outgoing_photo_only_gap.txt").writeText(metrics)
        File(storeDir, "outgoing_photo_only_gap.txt").writeText(metrics)

        assertEquals(View.VISIBLE, column.visibility)
        assertTrue("largeur PJ >= 50% colonne texte", attachments.width >= textColWidth / 2)
        assertTrue("hauteur PJ > 0", attachments.height > 0)
        assertEquals(View.VISIBLE, parts.visibility)
        assertEquals(View.VISIBLE, thumb.visibility)
        assertTrue(thumb.width > 0 && thumb.height > 0)
        assertTrue("écart temps→photo ${gapPx}px", gapPx in 0..24)

        saveFull(root, "compose_outgoing_photo_only.png")
    }

    @Test
    fun outgoingPhotoWithText_showsBodyAndAttachment() {
        val (_, root) = prepareCompose()
        val msg = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 81_501L,
            dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
            incoming = false,
            text = "Voici la photo du salon.",
            showImagePart = true,
            imageCount = 1,
        )
        val adapter = bindThread(root, listOf(msg))
        layout(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val row = bindMessageRow(list, adapter, SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT)
        val body = row.findViewById<TextView>(R.id.sessionRowBody)
        val attachments = row.findViewById<View>(R.id.sessionAttachments)
        assertEquals(View.VISIBLE, body.visibility)
        assertTrue(body.text.isNotBlank())
        assertTrue(attachments.height > 0)
        saveFull(root, "compose_outgoing_photo_and_text.png")
    }

    private fun prepareCompose(): Pair<AppCompatActivity, ConstraintLayout> {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        activity.setContentView(root)
        root.findViewById<TextView>(R.id.toolbarTitle).apply {
            setVisible(true)
            text = "Camille Roux"
        }
        root.findViewById<TextView>(R.id.toolbarSubtitle).apply {
            setVisible(true)
            text = "SMS"
        }
        root.findViewById<RecyclerView>(R.id.messageList).layoutManager =
            LinearLayoutManager(activity).apply { stackFromEnd = true }
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
        return activity to root
    }

    private fun wireGallery(root: ConstraintLayout, activity: AppCompatActivity) {
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val items = ConversationAttachmentGallery.fromMessages(maquetteMmsMessages(), threadId = 81L)
        ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
    }

    private fun bindThread(
        root: ConstraintLayout,
        messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
    ): SessionThreadScreenshotAdapter {
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            messages,
            nowMillis = messages.maxOf { it.dateMillis },
            peerDisplayName = "Camille Roux",
        )
        root.findViewById<RecyclerView>(R.id.messageList).adapter = adapter
        ComposeMemoryStripChrome.applyMessageListDockPadding(root.findViewById(R.id.messageList), root)
        ComposeThreadDockSnap.snapNow(root.findViewById(R.id.messageList))
        ShadowLooper.idleMainLooper()
        return adapter
    }

    private fun bindMessageRow(
        list: RecyclerView,
        adapter: SessionThreadScreenshotAdapter,
        viewType: Int,
    ): View {
        val position = (0 until adapter.itemCount).first { adapter.getItemViewType(it) == viewType }
        val holder = adapter.createViewHolder(list, viewType)
        adapter.onBindViewHolder(holder, position)
        val row = holder.itemView
        val w = list.width.takeIf { it > 0 } ?: W
        row.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        row.layout(0, 0, row.measuredWidth, row.measuredHeight)
        layoutSessionParts(row, w)
        return row
    }

    private fun layoutSessionParts(row: View, listWidth: Int) {
        val parts = row.findViewById<RecyclerView>(R.id.sessionParts)
        if (parts.visibility != View.VISIBLE) return
        parts.measure(
            View.MeasureSpec.makeMeasureSpec(listWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        parts.layout(0, 0, parts.measuredWidth, parts.measuredHeight.coerceAtLeast(1))
        ShadowLooper.idleMainLooper()
    }

    private fun findThumbnail(row: View): BubbleImageView {
        val parts = row.findViewById<RecyclerView>(R.id.sessionParts)
        val host = if (parts.childCount > 0) parts.getChildAt(0) else row
        return host.findViewById(R.id.thumbnail)
    }

    private fun layout(root: View) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)
        ShadowLooper.idleMainLooper()
    }

    private fun maquetteMmsMessages(): List<Message> {
        val now = System.currentTimeMillis()
        return listOf(
            mmsImage(81_001, now - 3_600_000, Telephony.Mms.MESSAGE_BOX_INBOX, "bnb-dinan-terrasse.jpg"),
            mmsImage(81_002, now - 1_800_000, Telephony.Mms.MESSAGE_BOX_SENT, "salon-maquette.jpg"),
        )
    }

    private fun mmsImage(id: Long, date: Long, box: Int, name: String): Message =
        Message().apply {
            this.id = id
            threadId = 81L
            type = Message.TYPE_MMS
            boxId = box
            this.date = date
            parts.add(
                MmsPart().apply {
                    this.id = id * 10
                    messageId = id
                    type = "image/jpeg"
                    this.name = name
                },
            )
        }

    private fun saveFull(root: View, name: String) {
        val full = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(full))
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { full.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}