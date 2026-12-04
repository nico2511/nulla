/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Telephony
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import io.realm.RealmResults
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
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
class Compose082AcceptanceScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.82").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.82").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun fullScreen_galleryStrip_maquetteThread() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val binder = ConversationAttachmentGalleryBinder(activity)
        val threadId = 82_901L
        val message = Message().apply {
            id = 82_902L
            this.threadId = threadId
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            date = 1_700_000_200_000L
            parts.add(
                MmsPart().apply {
                    id = 82_903L
                    messageId = 82_902L
                    type = "image/jpeg"
                    name = "bnb-dinan-terrasse.jpg"
                },
            )
        }
        val results = mockRealmResults(listOf(message))
        val bind = ConversationAttachmentGalleryStrip.bindFromResults(
            strip, binder, threadId, results, loading = false, {},
        )
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = bind.show, showSendAsGroupBar = false)
        layout(root)
        save(root, "compose_full_gallery_strip.png")
    }

    @Test
    fun fullScreen_galleryViewer_statusBarInset() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.gallery_activity, null, false)
        val density = activity.resources.displayMetrics.density
        val statusBar = (24 * density).toInt()
        val toolbarH = (56 * density).toInt()
        val pager = root.findViewById<View>(R.id.pager)
        pager.setPadding(0, statusBar + toolbarH, 0, 0)
        layoutSized(root)
        save(root, "gallery_full_status_inset.png")
    }

    @Suppress("UNCHECKED_CAST")
    private fun mockRealmResults(messages: List<Message>): RealmResults<Message> {
        val results = mock(RealmResults::class.java) as RealmResults<Message>
        `when`(results.isValid).thenReturn(true)
        `when`(results.isLoaded).thenReturn(true)
        `when`(results.size).thenReturn(messages.size)
        `when`(results.iterator()).thenAnswer { messages.iterator() }
        `when`(results.toArray()).thenAnswer { messages.toTypedArray() }
        for (i in messages.indices) {
            `when`(results[i]).thenReturn(messages[i])
        }
        return results
    }

    private fun layout(root: View) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)
        ShadowLooper.idleMainLooper()
    }

    private fun layoutSized(root: View) = layout(root)

    private fun save(root: View, name: String) {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}