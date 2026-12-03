/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.databinding.ThreadDetectedCardRamsBinding
import dev.octoshrimpy.quik.feature.compose.sessions.CamilleRouxSessionFixture
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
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
import android.provider.Telephony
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
class ComposeGalleryStrip073ScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        private const val SCREEN_H = 2400
        val artifactDir: File = File("/opt/cursor/artifacts/0.2.73").apply { mkdirs() }
        val repoArtifactDir: File = File("/agent/repos/nulla/artifacts/0.2.73").apply { mkdirs() }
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
    fun capture_galleryTop_noAttachments_detectedCard() {
        val (activity, root) = prepare()
        wireThread(activity, root)

        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val galleryBinder = ConversationAttachmentGalleryBinder(activity)
        val messages = maquetteMmsMessages()
        val items = ConversationAttachmentGallery.fromMessages(messages)
        galleryBinder.bind(strip, items) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
        paintGalleryThumbs(strip)
        layoutFull(root)

        assertEquals(View.VISIBLE, strip.root.visibility)
        assertTrue(strip.memoryCapsuleRow.childCount >= 2)

        val topCrop = cropBitmap(renderToBitmap(root), 0, strip.root.top.coerceAtLeast(0), SCREEN_W, strip.root.bottom + 8)
        savePng(topCrop, "conversation_top_gallery.png")
        writeGalleryMetrics(strip)

        galleryBinder.bind(strip, emptyList()) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = false, showSendAsGroupBar = false)
        layoutFull(root)
        assertEquals(View.GONE, strip.root.visibility)
        val noStrip = cropBitmap(renderToBitmap(root), 0, 0, SCREEN_W, root.findViewById<View>(R.id.toolbar).bottom + 24)
        savePng(noStrip, "conversation_top_no_attachments.png")
        writeNoGalleryMetrics(strip, root)

        val rdvText = "Rendez-vous jeudi 10 h au 5 rue du Thabor 22000 Dinan"
        captureDetectedCard(activity, rdvText, "message_detected_card.png")
    }

    private fun writeGalleryMetrics(strip: ConversationMemoryStripBinding) {
        for (i in 0 until strip.memoryCapsuleRow.childCount) {
            strip.memoryCapsuleRow.getChildAt(i).let { cell ->
                cell.measure(
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                )
            }
        }
        val thumb = strip.memoryCapsuleRow.getChildAt(0)
        val galleryThumb = thumb?.findViewById<ImageView>(R.id.galleryThumb)
        val density = strip.root.resources.displayMetrics.density
        val expectedThumb = (52f * density).toInt()
        val text = buildString {
            appendLine("strip.top=${strip.root.top}px strip.bottom=${strip.root.bottom}px height=${strip.root.height}px")
            appendLine("gallery_child_count=${strip.memoryCapsuleRow.childCount}")
            appendLine("thumb_attendu=${expectedThumb}x${expectedThumb}px (52dp)")
            appendLine(
                "first_thumb=${galleryThumb?.measuredWidth}x${galleryThumb?.measuredHeight}px " +
                    "cell=${thumb?.measuredWidth}x${thumb?.measuredHeight}px",
            )
        }
        artifactDir.resolve("gallery_measures_px.txt").writeText(text)
        repoArtifactDir.resolve("gallery_measures_px.txt").writeText(text)
    }

    private fun writeNoGalleryMetrics(strip: ConversationMemoryStripBinding, root: ConstraintLayout) {
        val list = root.findViewById<View>(R.id.messageList)
        val toolbar = root.findViewById<View>(R.id.toolbar)
        val text = buildString {
            appendLine("strip.visibility=${strip.root.visibility} (GONE=${View.GONE})")
            appendLine("strip.height=${strip.root.height}px measured=${strip.root.measuredHeight}px")
            appendLine("messageList.top=${list.top}px toolbar.bottom=${toolbar.bottom}px gap=${list.top - toolbar.bottom}px")
        }
        artifactDir.resolve("no_attachments_measures_px.txt").writeText(text)
        repoArtifactDir.resolve("no_attachments_measures_px.txt").writeText(text)
    }

    private fun maquetteMmsMessages(): List<Message> {
        val now = System.currentTimeMillis()
        return listOf(
            mmsImage(73_001, now - 3600_000, Telephony.Mms.MESSAGE_BOX_INBOX, "bnb-terrasse.jpg"),
            mmsImage(73_002, now - 1800_000, Telephony.Mms.MESSAGE_BOX_SENT, "salon-maquette.jpg"),
            mmsVcard(73_003, now - 600_000),
        )
    }

    private fun mmsImage(id: Long, date: Long, box: Int, name: String): Message =
        Message().apply {
            this.id = id
            threadId = 7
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

    private fun mmsVcard(id: Long, date: Long): Message =
        Message().apply {
            this.id = id
            threadId = 7
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            this.date = date
            parts.add(
                MmsPart().apply {
                    this.id = id * 10
                    messageId = id
                    type = "text/vcard"
                    name = "julien-moreau.vcf"
                },
            )
        }

    private fun paintGalleryThumbs(strip: ConversationMemoryStripBinding) {
        val colors = listOf(
            Color.parseColor("#2E7D6B") to Color.parseColor("#8FD6C3"),
            Color.parseColor("#C45C26") to Color.parseColor("#F2B56B"),
        )
        for (i in 0 until strip.memoryCapsuleRow.childCount) {
            val cell = strip.memoryCapsuleRow.getChildAt(i)
            val thumb = cell.findViewById<ImageView>(R.id.galleryThumb) ?: continue
            if (thumb.visibility != View.VISIBLE) continue
            val (start, end) = colors.getOrElse(i) { colors[0] }
            val density = strip.root.resources.displayMetrics.density
            val w = (52f * density).toInt().coerceAtLeast(1)
            val h = (52f * density).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), start, end, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            thumb.setImageBitmap(bmp)
        }
    }

    private fun captureDetectedCard(activity: AppCompatActivity, messageText: String, fileName: String) {
        val entities = OnDeviceFrenchRules.detect(messageText)
        val card = OnDeviceDetectionEngine.threadCard(1L, entities)
        assertTrue("expected at least one entity for $messageText", entities.isNotEmpty())
        val binding = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
        ThreadDetectedCardBinder(activity, ConversationMemoryBinder(activity)).bind(binding, card!!)
        val widthSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W - 120, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        binding.root.measure(widthSpec, heightSpec)
        binding.root.layout(0, 0, binding.root.measuredWidth, binding.root.measuredHeight)
        val bitmap = Bitmap.createBitmap(binding.root.width, binding.root.height, Bitmap.Config.ARGB_8888)
        binding.root.draw(Canvas(bitmap))
        savePng(bitmap, fileName)
        val measures = "card.measured=${binding.root.measuredWidth}x${binding.root.measuredHeight}px\n"
        artifactDir.resolve("detected_card_measures_px.txt").writeText(measures)
        repoArtifactDir.resolve("detected_card_measures_px.txt").writeText(measures)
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

    private fun wireThread(activity: AppCompatActivity, root: ConstraintLayout) {
        ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)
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
        messageList.layoutManager = LinearLayoutManager(root.context).apply { stackFromEnd = true }
        messageList.adapter = adapter
        val last = adapter.itemCount - 1
        if (last >= 0) {
            messageList.scrollToPosition(last)
            (messageList.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(last, 0)
        }
        ShadowLooper.idleMainLooper()
    }

    private fun layoutFull(root: ConstraintLayout) {
        val w = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val h = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
        root.measure(w, h)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        ShadowLooper.idleMainLooper()
    }

    private fun renderToBitmap(root: View): Bitmap {
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        return bmp
    }

    private fun cropBitmap(src: Bitmap, x: Int, y: Int, w: Int, h: Int): Bitmap {
        val safeH = h.coerceAtMost(src.height - y).coerceAtLeast(1)
        val safeW = w.coerceAtMost(src.width - x).coerceAtLeast(1)
        return Bitmap.createBitmap(src, x.coerceAtLeast(0), y.coerceAtLeast(0), safeW, safeH)
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        FileOutputStream(artifactDir.resolve(name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileOutputStream(repoArtifactDir.resolve(name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}