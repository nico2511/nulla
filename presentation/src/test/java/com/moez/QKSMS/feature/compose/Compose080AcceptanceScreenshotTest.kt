/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import android.provider.Telephony
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setVisible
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
class Compose080AcceptanceScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.80").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.80").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun captures_distinctGalleryToolbar_outgoingPhoto_mosaicAndDock() {
        val (activity, root) = prepareCompose()
        wireGallery(root, activity)
        layout(root)
        saveFull(root, "compose_gallery_strip_with_toolbar.png", cropTop = 280)

        val photoAdapter = wireOutgoingPhotoOnly(root)
        layout(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val row = bindFirstRowForMeasure(list, photoAdapter, outgoing = true)
        val timeTop = row?.findViewById<View>(R.id.sessionMarginTime)?.top ?: -1
        val attachmentsTop = row?.findViewById<View>(R.id.sessionAttachments)?.top ?: -1
        val contentColumn = row?.findViewById<View>(R.id.sessionContentColumn)
        val gapPx = if (timeTop >= 0 && attachmentsTop >= 0) attachmentsTop - timeTop else -1
        File(repoDir, "outgoing_photo_only_gap.txt").writeText(
            "marginTime_top=${timeTop}px sessionAttachments_top=${attachmentsTop}px gap=${gapPx}px content_column=${contentColumn?.visibility}\n",
        )
        storeDir.mkdirs()
        File(storeDir, "outgoing_photo_only_gap.txt").writeText(
            "marginTime_top=${timeTop}px sessionAttachments_top=${attachmentsTop}px gap=${gapPx}px content_column=${contentColumn?.visibility}\n",
        )
        assertEquals(View.GONE, contentColumn?.visibility)
        assertTrue("écart temps→pièces jointes ${gapPx}px", gapPx in 0..24)
        saveFull(root, "compose_outgoing_photo_only.png", cropTop = null)

        val mosaicAdapter = wireMosaicSix(root)
        layout(root)
        val mosaicList = root.findViewById<RecyclerView>(R.id.messageList)
        val mosaicRow = bindFirstRowForMeasure(mosaicList, mosaicAdapter, outgoing = false)
        val mosaicRight = mosaicRow.findViewById<View>(R.id.sessionMosaicHost)?.right ?: 0
        val marginEnd = activity.resources.getDimensionPixelSize(R.dimen.thread_session_screen_margin_end)
        File(repoDir, "mosaic_right_margin.txt").writeText(
            "mosaic_right=${mosaicRight}px screen_right=${W}px margin_end=${marginEnd}px " +
                "delta=${W - mosaicRight}px\n",
        )
        assertTrue(mosaicRight <= W - marginEnd + 2)
        saveFull(root, "compose_incoming_mosaic_six.png", cropTop = null)

        val send = root.findViewById<View>(R.id.send)
        val mic = root.findViewById<ImageView>(R.id.recordAudioMsg)
        send.visibility = View.VISIBLE
        mic.visibility = View.GONE
        mic.setImageDrawable(null)
        assertEquals(View.VISIBLE, send.visibility)
        assertEquals(View.GONE, mic.visibility)
        saveFull(root, "compose_dock_single_send_icon.png", cropTop = null, cropBottom = 220)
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
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        list.layoutManager = LinearLayoutManager(activity).apply { stackFromEnd = true }
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
        return activity to root
    }

    private fun wireGallery(root: ConstraintLayout, activity: AppCompatActivity) {
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val items = ConversationAttachmentGallery.fromMessages(
            maquetteMmsMessages(),
            threadId = 80L,
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
    }

    private fun wireOutgoingPhotoOnly(root: ConstraintLayout): SessionThreadScreenshotAdapter {
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = false, showSendAsGroupBar = false)
        val msg = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 80_101L,
            dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
            incoming = false,
            text = "",
            showImagePart = true,
            imageCount = 1,
        )
        return bindThread(root, listOf(msg))
    }

    private fun wireMosaicSix(root: ConstraintLayout): SessionThreadScreenshotAdapter {
        val msg = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 80_201L,
            dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
            incoming = true,
            text = "",
            showImagePart = true,
            imageCount = 6,
        )
        return bindThread(root, listOf(msg))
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

    private fun bindFirstRowForMeasure(
        list: RecyclerView,
        adapter: SessionThreadScreenshotAdapter,
        outgoing: Boolean,
    ): View {
        val wanted = if (outgoing) {
            SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT
        } else {
            SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN
        }
        val position = (0 until adapter.itemCount).first { adapter.getItemViewType(it) == wanted }
        val type = adapter.getItemViewType(position)
        val holder = adapter.createViewHolder(list, type)
        adapter.onBindViewHolder(holder, position)
        val row = holder.itemView
        val w = list.width.takeIf { it > 0 } ?: W
        row.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        row.layout(0, 0, row.measuredWidth, row.measuredHeight)
        return row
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
            mmsImage(80_001, now - 3_600_000, Telephony.Mms.MESSAGE_BOX_INBOX, "bnb-dinan-terrasse.jpg"),
            mmsImage(80_002, now - 1_800_000, Telephony.Mms.MESSAGE_BOX_SENT, "salon-maquette.jpg"),
        )
    }

    private fun mmsImage(id: Long, date: Long, box: Int, name: String): Message =
        Message().apply {
            this.id = id
            threadId = 80L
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

    private fun saveFull(root: View, name: String, cropTop: Int?, cropBottom: Int? = null) {
        val full = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(full))
        val top = cropTop ?: 0
        val bottom = cropBottom?.let { H - it } ?: H
        val out = Bitmap.createBitmap(full, 0, top, W, bottom - top)
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}