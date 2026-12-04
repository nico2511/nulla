/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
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
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.feature.compose.sessions.PngRightMarginBand
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowListLayout
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadWidthDiagnostic
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.ondevice.DetectionEntity
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.accentReadableOnPaper
import dev.octoshrimpy.quik.util.textColorOnAccent
import org.junit.AfterClass
import org.junit.Assert.assertEquals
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
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Compose086AcceptanceScreenshotTest {

    companion object {
        private const val W = PngRightMarginBand.SCREEN_W
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.86").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.86").apply { mkdirs() }
        private val captureNames = mutableListOf<String>()
        private val widthLog = StringBuilder()

        @BeforeClass
        @JvmStatic
        fun enableThreadChromePadding() {
            ComposeMemoryStripChrome.threadTopStackFixEnabled = true
        }

        @AfterClass
        @JvmStatic
        fun writeArtifactsMeta() {
            File(repoDir, "WIDTH_LOG.txt").writeText(widthLog.toString())
            File(storeDir, "WIDTH_LOG.txt").writeText(widthLog.toString())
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
                    "# MD5 (fichiers finaux 0.2.86)\n\n| Fichier | MD5 |\n|---------|-----|\n$lines",
                )
            }
        }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun maquetteOtpThread_pngRightBandClean() {
        val paper = 0xFFECEBE6.toInt()
        val accent = accentReadableOnPaper(AccentPresets.SIGNAL, paper)
        val (_, root) = prepareCompose(accent)
        bindThread(root, boutiqueMaquetteMessages(), accent)
        layoutAndSnap(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val adapter = list.adapter as SessionThreadScreenshotAdapter
        val otpPos = (0 until adapter.itemCount).last {
            adapter.getItemViewType(it) == SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN
        }
        list.scrollToPosition(otpPos)
        ShadowLooper.idleMainLooper()
        layoutAndSnap(root)
        list.findViewHolderForAdapterPosition(otpPos)?.itemView?.let { row ->
            logWidths("otp", root, list, row)
            assertOnScreenWithinMargin(root, row)
        }
        saveFull(root, "compose_otp_maquette_thread.png")
    }

    @Test
    fun threadAccent_defaultAndBlue_pngRightBandClean() {
        val paper = 0xFFECEBE6.toInt()
        val defaultAccent = accentReadableOnPaper(AccentPresets.SIGNAL, paper)
        val customAccent = accentReadableOnPaper(AccentPresets.COBALT, paper)
        val (_, defaultRoot) = prepareCompose(defaultAccent)
        bindThread(defaultRoot, shortMaquetteMessages(), defaultAccent)
        layoutAndSnap(defaultRoot)
        saveFull(defaultRoot, "compose_thread_accent_default.png")

        val (_, customRoot) = prepareCompose(customAccent)
        bindThread(customRoot, shortMaquetteMessages(), customAccent)
        layoutAndSnap(customRoot)
        saveFull(customRoot, "compose_thread_accent_custom_blue.png")
    }

    @Test
    fun longMessages_pngRightBandClean() {
        val accent = accentReadableOnPaper(AccentPresets.SIGNAL, 0xFFECEBE6.toInt())
        val (_, root) = prepareCompose(accent)
        bindThread(root, longMaquetteMessages(), accent)
        layoutAndSnap(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val adapter = list.adapter as SessionThreadScreenshotAdapter
        val inPos = (0 until adapter.itemCount).first {
            adapter.getItemViewType(it) == SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN
        }
        list.scrollToPosition(inPos)
        ShadowLooper.idleMainLooper()
        layoutAndSnap(root)
        list.findViewHolderForAdapterPosition(inPos)?.itemView?.let { row ->
            logWidths("long-in", root, list, row)
            assertOnScreenWithinMargin(root, row)
        }
        saveFull(root, "compose_thread_long_messages.png")
    }

    private fun assertOnScreenWithinMargin(root: View, row: View) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val margin = root.resources.getDimensionPixelSize(R.dimen.thread_session_screen_margin_end)
        val snap = SessionThreadWidthDiagnostic.capture(W, root, list, row)
        assertTrue(snap.exceedsScreen(margin).joinToString(), snap.exceedsScreen(margin).isEmpty())
        assertTrue(snap.rowRightPx <= W)
        assertTrue(snap.bodyRightPx <= W - margin)
    }

    private fun logWidths(label: String, root: View, list: RecyclerView, row: View) {
        val margin = root.resources.getDimensionPixelSize(R.dimen.thread_session_screen_margin_end)
        val snap = SessionThreadWidthDiagnostic.capture(W, root, list, row)
        widthLog.appendLine("## $label").appendLine(snap.toReport(margin)).appendLine()
    }

    private fun longMaquetteMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val now = System.currentTimeMillis()
        return listOf(
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 86_201L,
                dateMillis = now - 120_000,
                incoming = true,
                text =
                    "Bonjour, pour finaliser sur bnb-dinan.fr merci de confirmer avec le code reçu par SMS. " +
                        "Le propriétaire de la Boutique Maquette pourra vous accueillir dès que c'est validé côté serveur.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 86_202L,
                dateMillis = now - 60_000,
                incoming = false,
                text =
                    "Merci, je viens de saisir le code sur bnb-dinan.fr et j'ai bien reçu la confirmation par mail. " +
                        "Je serai sur place en fin d'après-midi si vous avez besoin d'un échange supplémentaire.",
            ),
        )
    }

    private fun boutiqueMaquetteMessages() = listOf(
        fakeIncoming(86_001L, System.currentTimeMillis() - 180_000, "847291 est votre code de vérification Boutique", "847291"),
        fakeIncoming(86_002L, System.currentTimeMillis() - 90_000, "Your OTP is 562814", "562814"),
        fakeIncoming(86_003L, System.currentTimeMillis() - 30_000, "G-918273 est votre code de validation", "918273"),
    )

    private fun shortMaquetteMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val now = System.currentTimeMillis()
        return listOf(
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 86_101L,
                dateMillis = now - 120_000,
                incoming = true,
                text = "Bonjour, la chambre maquette sur bnb-dinan.fr est prête.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 86_102L,
                dateMillis = now - 60_000,
                incoming = false,
                text = "Parfait, merci !",
            ),
        )
    }

    private fun fakeIncoming(id: Long, date: Long, text: String, code: String) =
        SessionThreadScreenshotAdapter.SessionFakeMessage(
            id = id,
            dateMillis = date,
            incoming = true,
            text = text,
            threadCard = otpCard(id, code),
        )

    private fun otpCard(messageId: Long, code: String) = OnDeviceDetectionEngine.threadCard(
        messageId,
        listOf(
            DetectionEntity(
                kind = Kind.OTP,
                labelKey = "code",
                displayValue = code,
                copyPayload = code,
                showInThread = true,
                score = 86,
            ),
        ),
    )!!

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
            sessionsSubtitle = "3 séances · 1 sem.",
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
        val violations = PngRightMarginBand.violationsOnTextRows(bmp)
        assertTrue(
            "PNG $name : bande droite sale ${violations.take(3)}",
            violations.isEmpty(),
        )
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        captureNames.add(name)
    }
}