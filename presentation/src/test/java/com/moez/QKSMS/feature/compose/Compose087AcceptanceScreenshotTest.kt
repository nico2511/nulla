/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.Context
import android.view.View
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.FossStyleEnforcement
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.feature.compose.sessions.SessionMessageRowBinder
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.ConversationThemePicker
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import dev.octoshrimpy.quik.util.textColorOnAccent
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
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
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = Application::class, manifest = Config.NONE)
class Compose087AcceptanceScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.87").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.87").apply { mkdirs() }
        private val captureNames = mutableListOf<String>()

        @BeforeClass
        @JvmStatic
        fun enableThreadChromePadding() {
            ComposeMemoryStripChrome.threadTopStackFixEnabled = true
        }

        @AfterClass
        @JvmStatic
        fun writeArtifactsMeta() {
            val lines = StringBuilder()
            for (name in captureNames) {
                val file = File(repoDir, name)
                if (!file.isFile) continue
                val md5 = MessageDigest.getInstance("MD5")
                    .digest(file.readBytes())
                    .joinToString("") { "%02x".format(it) }
                File(repoDir, "$name.md5").writeText(md5)
                File(storeDir, "$name.md5").writeText(md5)
                lines.append("| `$name` | `$md5` |\n")
            }
            if (lines.isNotEmpty()) {
                File(repoDir, "CHECKSUMS.md").writeText(
                    "# MD5 (fichiers finaux 0.2.87)\n\n| Fichier | MD5 |\n|---------|-----|\n$lines",
                )
            }
        }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun maquetteOtp_noCopyButton_tapCardOnly() {
        val paper = 0xFFECEBE6.toInt()
        val accent = Colors(
            ApplicationProvider.getApplicationContext(),
            freshPrefs(),
            ProBillingHook(freshPrefs(), FossStyleEnforcement()),
        ).threadRamsAccent(0)
        val (_, root) = prepareCompose(accent)
        bindThread(root, boutiqueMaquetteMessages(), accent)
        layoutAndSnap(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val otpPos = (0 until list.adapter!!.itemCount).last {
            (list.adapter as SessionThreadScreenshotAdapter).getItemViewType(it) ==
                SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN
        }
        list.scrollToPosition(otpPos)
        ShadowLooper.idleMainLooper()
        layoutAndSnap(root)
        val row = list.findViewHolderForAdapterPosition(otpPos)!!.itemView
        val host = SessionMessageRowBinder.detectedHost(row)!!
        assertEquals(View.GONE, host.findViewById<View>(R.id.sessionDetectedAdd).visibility)
        saveFull(root, "compose_otp_maquette_thread.png")
    }

    @Test
    fun colisMaquette_noDetectedEventCard() {
        val paper = 0xFFECEBE6.toInt()
        val colors = Colors(
            ApplicationProvider.getApplicationContext(),
            freshPrefs(),
            ProBillingHook(freshPrefs(), FossStyleEnforcement()),
        )
        val accent = colors.threadRamsAccent(0)
        val (_, root) = prepareCompose(accent)
        val text =
            "Votre colis Boutique Maquette arrive, répondez ici : https://exemple-maquette.fr/d/AbC123"
        assertNull(OnDeviceDetectionEngine.threadCard(87_100L, OnDeviceDetectionEngine.detectInText(text)))
        bindThread(
            root,
            listOf(
                SessionThreadScreenshotAdapter.SessionFakeMessage(
                    id = 87_100L,
                    dateMillis = System.currentTimeMillis(),
                    incoming = true,
                    text = text,
                ),
            ),
            accent,
        )
        layoutAndSnap(root)
        saveFull(root, "compose_colis_maquette_no_event_card.png")
    }

    @Test
    fun threadAccent_fromThemePickerPersistence() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = freshPrefs()
        val threadId = 87_200L
        val recipientId = 87_300L
        ConversationThemePicker.persistAccent(prefs, recipientId, threadId, AccentPresets.COBALT)
        val colors = Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
        val accent = colors.threadRamsAccent(threadId)
        val (_, root) = prepareCompose(accent)
        assertEquals(accent, root.findViewById<View>(R.id.send).backgroundTintList?.defaultColor)
        assertEquals(accent, root.findViewById<View>(R.id.toolbarAvatar).backgroundTintList?.defaultColor)
        bindThread(
            root,
            listOf(
                SessionThreadScreenshotAdapter.SessionFakeMessage(
                    id = 1L,
                    dateMillis = System.currentTimeMillis(),
                    incoming = true,
                    text = "Bonjour Boutique Maquette",
                ),
            ),
            accent,
        )
        layoutAndSnap(root)
        saveFull(root, "compose_thread_accent_custom_blue.png")
    }

    private fun freshPrefs(): Preferences {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "compose_087_${System.nanoTime()}"
        val shared = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        return Preferences(context, RxSharedPreferences.create(shared), shared)
    }

    private fun boutiqueMaquetteMessages() = listOf(
        fakeIncoming(87_001L, System.currentTimeMillis() - 180_000, "847291 est votre code Boutique", "847291"),
    )

    private fun fakeIncoming(id: Long, date: Long, text: String, code: String) =
        SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = id,
            dateMillis = date,
            incoming = true,
            text = text,
            threadCard = OnDeviceDetectionEngine.threadCard(
                id,
                listOf(
                    dev.octoshrimpy.quik.model.ondevice.DetectionEntity(
                        kind = Kind.OTP,
                        labelKey = "code",
                        displayValue = code,
                        copyPayload = code,
                        showInThread = true,
                        score = 86,
                    ),
                ),
            )!!,
        )

    private fun prepareCompose(accent: Int): Pair<AppCompatActivity, ConstraintLayout> {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        activity.setContentView(root)
        ThreadSessionToolbar.applySessionsChrome(
            avatar = root.findViewById(R.id.toolbarAvatar),
            title = root.findViewById(R.id.toolbarTitle),
            subtitle = root.findViewById(R.id.toolbarSubtitle),
            displayName = "Boutique Maquette",
            sessionsSubtitle = "1 séance",
            initials = "BM",
            accent = accent,
        )
        root.findViewById<View>(R.id.send)?.setBackgroundTint(accent)
        (root.findViewById<View>(R.id.send) as? ImageView)?.setTint(textColorOnAccent(accent))
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        list.layoutManager = LinearLayoutManager(activity).apply { stackFromEnd = true }
        ThreadSessionAxisLineDecoration(activity.resources).also {
            it.setThreadAccent(accent, night = false)
            list.addItemDecoration(it)
        }
        ComposeMemoryStripChrome.applyMessageListDockPadding(list, root)
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
        return activity to root
    }

    private fun bindThread(
        root: ConstraintLayout,
        messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
        accent: Int,
    ) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        list.adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            messages,
            nowMillis = messages.maxOf { it.dateMillis },
            peerDisplayName = "Boutique Maquette",
            threadAccent = accent,
        )
        ComposeThreadDockSnap.snapNow(list)
        ShadowLooper.idleMainLooper()
    }

    private fun layoutAndSnap(root: View) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)
        val list = (root as ConstraintLayout).findViewById<RecyclerView>(R.id.messageList)
        ComposeThreadDockSnap.snapToBottom(list)
        ShadowLooper.idleMainLooper()
    }

    private fun saveFull(root: View, name: String) {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply { root.draw(this) }
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        captureNames.add(name)
    }
}