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
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import android.provider.Telephony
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
class Compose079AcceptanceScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        val artifactDir = File("/agent/repos/nulla/artifacts/0.2.79").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun gallery_fullScreen_withToolbar_and_outgoingPhotoOnlyNoEmptyAuthor() {
        val (activity, root) = prepare()
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val binder = ConversationAttachmentGalleryBinder(activity)
        val mmsItems = ConversationAttachmentGallery.fromMessages(maquetteMmsMessages(), threadId = 79L)
        binder.bind(strip, mmsItems) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
        bindPhotoOnlyThread(root)
        layoutFull(root)
        savePng(render(root), "compose_gallery_fullscreen_toolbar.png")

        assertEquals(View.VISIBLE, strip.root.visibility)
        assertTrue(strip.root.height > 0)

        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val author = list.getChildAt(0)?.findViewById<TextView>(R.id.sessionAuthorLabel)
        assertTrue(author == null || author.visibility != View.VISIBLE)

        layoutFull(root)
        savePng(render(root), "compose_thread_outgoing_photo_only.png")
    }

    private fun bindPhotoOnlyThread(root: ConstraintLayout) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val msg = SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = 79_501L,
            dateMillis = CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
            incoming = false,
            text = "",
            showImagePart = true,
            imageCount = 1,
        )
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            listOf(msg),
            nowMillis = msg.dateMillis,
        )
        list.layoutManager = LinearLayoutManager(root.context).apply { stackFromEnd = true }
        list.adapter = adapter
        ComposeMemoryStripChrome.applyMessageListDockPadding(list, root)
        ComposeThreadDockSnap.snapNow(list)
        ShadowLooper.idleMainLooper()
    }

    private fun prepare(): Pair<AppCompatActivity, ConstraintLayout> {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        activity.setContentView(root)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        toolbar.title = "Camille Roux"
        return activity to root
    }

    private fun layoutFull(root: View) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, SCREEN_W, SCREEN_H)
        ShadowLooper.idleMainLooper()
    }

    private fun render(root: View): Bitmap {
        val bmp = Bitmap.createBitmap(SCREEN_W, SCREEN_H, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        return bmp
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        FileOutputStream(File(artifactDir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun maquetteMmsMessages(): List<Message> {
        val now = System.currentTimeMillis()
        return listOf(
            mmsImage(79_001, now - 3_600_000, Telephony.Mms.MESSAGE_BOX_INBOX, "bnb-dinan-terrasse.jpg"),
            mmsImage(79_002, now - 1_800_000, Telephony.Mms.MESSAGE_BOX_SENT, "salon-maquette.jpg"),
        )
    }

    private fun mmsImage(id: Long, date: Long, box: Int, name: String): Message =
        Message().apply {
            this.id = id
            threadId = 79L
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
}