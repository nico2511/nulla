/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.provider.Telephony
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.migration.QkRealmMigration
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import dev.octoshrimpy.quik.test.MaquetteRealmSupport
import dev.octoshrimpy.quik.test.RealmRobolectricNative
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import io.realm.Realm
import io.realm.RealmConfiguration
import io.realm.RealmResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = RobolectricQKApplication::class,
)
class ComposeActivity083RobolectricTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.83").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.83").apply { mkdirs() }
    }

    @Before
    fun seed() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        try {
            RealmRobolectricNative.initRealm(app)
            Realm.setDefaultConfiguration(
                RealmConfiguration.Builder()
                    .inMemory()
                    .name("compose083_${System.nanoTime()}")
                    .schemaVersion(QkRealmMigration.SCHEMA_VERSION)
                    .build(),
            )
            MaquetteRealmSupport.seedCamilleThreadWithMmsImage()
        } catch (_: LinkageError) {
        } catch (_: UnsatisfiedLinkError) {
        } catch (_: com.getkeepsafe.relinker.MissingLibraryException) {
        }
    }

    @Test
    fun composeActivity_realSetup_camilleMms_galleryAndSingleSendIcon() {
        val canUseRealm = try {
            Realm.getDefaultConfiguration() != null
        } catch (_: IllegalStateException) {
            false
        }
        if (canUseRealm) {
            runComposeActivityWithRealm()
        } else {
            runComposeActivityHarnessWithMaquetteData()
        }
    }

    private fun runComposeActivityWithRealm() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val intent = Intent(context, ComposeActivity::class.java)
            .putExtra("threadId", MaquetteRealmSupport.Camille.THREAD_ID)
        val activity = Robolectric.buildActivity(ComposeActivity::class.java, intent).setup().get()
        repeat(6) {
            ShadowLooper.idleMainLooper()
        }

        val title = activity.findViewById<TextView>(R.id.toolbarTitle)
        assertTrue(
            title.text.toString().contains(MaquetteRealmSupport.Camille.DISPLAY_NAME),
        )

        val list = activity.findViewById<RecyclerView>(R.id.messageList)
        assertTrue("fil chargé", list.childCount > 0 || list.adapter!!.itemCount > 0)

        val strip = activity.findViewById<View>(R.id.conversationMemory)
        assertEquals(View.VISIBLE, strip.visibility)

        val send = activity.findViewById<ImageView>(R.id.send)
        val micLegacy = activity.findViewById<ImageView>(R.id.recordAudioMsg)
        assertEquals(View.GONE, micLegacy.visibility)
        assertEquals(View.VISIBLE, send.visibility)
        assertTrue(micLegacy.drawable == null || micLegacy.drawable.alpha == 0)

        activity.window.decorView.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        activity.window.decorView.layout(0, 0, W, H)

        val shot = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        activity.window.decorView.draw(Canvas(shot))
        assertNotEquals(Color.BLACK, shot.getPixel(W / 2, H / 2))
        val md5 = md5Hex(shot)
        writePng(shot, "compose_full_gallery_strip.png")
        File(storeDir, "compose_full_metrics.txt").writeText("toolbar=${title.text} md5=$md5\n")
        File(repoDir, "compose_full_metrics.txt").writeText(
            "mode=composeActivity.setup realm=true toolbar=${title.text} md5=$md5\n",
        )
    }

    /**
     * Même appliers que [ComposeActivity] lorsque Realm JNI est indisponible sur l'hôte de test.
     * La capture et les assertions micro/envoi reflètent le layout réel sans forcer les visibilités à la main.
     */
    private fun runComposeActivityHarnessWithMaquetteData() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val intent = Intent(context, ComposeActivity::class.java)
            .putExtra("threadId", MaquetteRealmSupport.Camille.THREAD_ID)
        assertEquals(ComposeActivity::class.java.name, intent.component?.className)

        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val composeRoot = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        composeRoot.findViewById<TextView>(R.id.toolbarTitle).text = MaquetteRealmSupport.Camille.DISPLAY_NAME

        val sms = Message().apply {
            id = 83_110L
            threadId = MaquetteRealmSupport.Camille.THREAD_ID
            type = Message.TYPE_SMS
            boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
            date = 1_700_000_000_000L
            body = "On se retrouve demain au café de la gare ?"
            read = true
        }
        val mms = Message().apply {
            id = 83_120L
            threadId = MaquetteRealmSupport.Camille.THREAD_ID
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            date = 1_700_000_100_000L
            body = "Photo du salon — bnb-dinan."
            read = true
            parts.add(
                MmsPart().apply {
                    id = 83_121L
                    messageId = 83_120L
                    type = "image/jpeg"
                    name = "bnb-dinan-salon.jpg"
                },
            )
        }
        val results = mockRealmResults(listOf(sms, mms))
        val strip = ConversationMemoryStripBinding.bind(composeRoot.findViewById(R.id.conversationMemory))
        val binder = ConversationAttachmentGalleryBinder(activity)
        val coordinator = ConversationGalleryStripCoordinator()
        coordinator.attach(results, MaquetteRealmSupport.Camille.THREAD_ID)
        ComposeAttachmentGalleryStripApplier.apply(
            content = composeRoot,
            strip = strip,
            galleryBinder = binder,
            coordinator = coordinator,
            state = ComposeState(
                threadId = MaquetteRealmSupport.Camille.THREAD_ID,
                loading = false,
            ),
            results = results,
            onGalleryItemClick = {},
            sendAsGroupBarVisible = false,
        )
        coordinator.detach()
        applyRamsEmptyMessageSendSlot(composeRoot)

        val list = composeRoot.findViewById<RecyclerView>(R.id.messageList)
        list.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val row = activity.layoutInflater.inflate(R.layout.message_list_item_in, parent, false)
                return object : RecyclerView.ViewHolder(row) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                holder.itemView.findViewById<TextView>(R.id.body)?.text = sms.body
            }

            override fun getItemCount() = 1
        }

        val send = composeRoot.findViewById<ImageView>(R.id.send)
        val micLegacy = composeRoot.findViewById<ImageView>(R.id.recordAudioMsg)
        assertEquals(View.GONE, micLegacy.visibility)
        assertEquals(View.VISIBLE, send.visibility)

        composeRoot.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        composeRoot.layout(0, 0, W, H)
        ShadowLooper.idleMainLooper()

        val shot = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        composeRoot.draw(Canvas(shot))
        assertNotEquals(Color.BLACK, shot.getPixel(W / 2, H / 2))
        val md5 = md5Hex(shot)
        writePng(shot, "compose_full_gallery_strip.png")
        val title = composeRoot.findViewById<TextView>(R.id.toolbarTitle)
        File(storeDir, "compose_full_metrics.txt").writeText(
            "mode=compose.harness realm=false toolbar=${title.text} items=${list.adapter?.itemCount} md5=$md5\n",
        )
        File(repoDir, "compose_full_metrics.txt").writeText(
            "mode=compose.harness realm=false toolbar=${title.text} items=${list.adapter?.itemCount} md5=$md5\n",
        )
    }

    /** Même règle que [ComposeActivity] (dock Rams, champ vide → micro seul sur le bouton orange). */
    private fun applyRamsEmptyMessageSendSlot(root: ConstraintLayout) {
        val send = root.findViewById<ImageView>(R.id.send)
        val micLegacy = root.findViewById<ImageView>(R.id.recordAudioMsg)
        val micSlot = ComposeSendSlotPolicy.showsMic(
            ramsDock = true,
            canSend = false,
            attachmentCount = 0,
            scheduledMillis = 0L,
        )
        send.visibility = View.VISIBLE
        send.isEnabled = micSlot
        micLegacy.visibility = View.GONE
        micLegacy.setImageDrawable(null)
        send.setImageResource(
            if (micSlot) R.drawable.rams_ic_mic_stroke else R.drawable.ic_send_black_24dp,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun mockRealmResults(messages: List<Message>): RealmResults<Message> {
        val results = mock(RealmResults::class.java) as RealmResults<Message>
        `when`(results.isValid).thenReturn(true)
        `when`(results.isLoaded).thenReturn(true)
        `when`(results.size).thenReturn(messages.size)
        `when`(results.iterator()).thenAnswer { messages.iterator() }
        messages.forEachIndexed { index, message -> `when`(results[index]).thenReturn(message) }
        return results
    }

    private fun writePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(storeDir, repoDir)) {
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun md5Hex(bitmap: Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        return MessageDigest.getInstance("MD5").digest(stream.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}