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
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowListLayout
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowRightMarginAssert
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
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
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Compose085AcceptanceScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.85").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.85").apply { mkdirs() }
        private val captureNames = mutableListOf<String>()

        @AfterClass
        @JvmStatic
        fun writeChecksumSidecars() {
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
                File(repoDir, "CHECKSUMS.md").writeText("# MD5 (fichiers finaux)\n\n| Fichier | MD5 |\n|---------|-----|\n$lines")
            }
        }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun maquetteOtpThread_layoutContained_copyPillFull() {
        val paper = 0xFFECEBE6.toInt()
        val accent = accentReadableOnPaper(AccentPresets.SIGNAL, paper)
        val (_, root) = prepareCompose(accent)
        bindThread(root, boutiqueMaquetteMessages(), accent)
        layout(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val adapter = list.adapter as SessionThreadScreenshotAdapter
        val otpPos = (0 until adapter.itemCount).last {
            adapter.getItemViewType(it) == SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN
        }
        val row = measureBoundRow(list, adapter, otpPos)
        SessionRowRightMarginAssert.assertOtpRowContainedInRow(row)
        val copyBtn = row.findViewById<TextView>(R.id.sessionDetectedAdd)
        assertEquals(root.context.getString(R.string.thread_detected_copy), copyBtn.text.toString())
        assertTrue("bouton Copier tronqué", copyBtn.width >= copyBtn.paint.measureText(copyBtn.text.toString()))
        val body = row.findViewById<TextView>(R.id.sessionRowBody)
        assertTrue("corps sur une seule ligne", body.lineCount > 1)
        saveFull(root, "compose_otp_maquette_thread.png")
    }

    @Test
    fun threadAccent_defaultThenCustom_blue() {
        val paper = 0xFFECEBE6.toInt()
        val defaultAccent = accentReadableOnPaper(AccentPresets.SIGNAL, paper)
        val customAccent = accentReadableOnPaper(AccentPresets.COBALT, paper)
        val (_, defaultRoot) = prepareCompose(defaultAccent)
        bindThread(defaultRoot, shortMaquetteMessages(), defaultAccent)
        layout(defaultRoot)
        val defaultList = defaultRoot.findViewById<RecyclerView>(R.id.messageList)
        val defaultAdapter = defaultList.adapter as SessionThreadScreenshotAdapter
        val outPos = (0 until defaultAdapter.itemCount).last { pos ->
            defaultAdapter.getItemViewType(pos) == SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT
        }
        SessionRowRightMarginAssert.assertContentColumnWithinMargin(
            measureBoundRow(defaultList, defaultAdapter, outPos),
            "bulle sortante défaut",
        )
        saveFull(defaultRoot, "compose_thread_accent_default.png")

        val (_, customRoot) = prepareCompose(customAccent)
        bindThread(customRoot, shortMaquetteMessages(), customAccent)
        layout(customRoot)
        assertEquals(
            customAccent,
            customRoot.findViewById<View>(R.id.toolbarAvatar).backgroundTintList?.defaultColor,
        )
        saveFull(customRoot, "compose_thread_accent_custom_blue.png")
    }

    @Test
    fun longIncomingAndOutgoing_wrapWithinMargins() {
        val paper = 0xFFECEBE6.toInt()
        val accent = accentReadableOnPaper(AccentPresets.SIGNAL, paper)
        val (_, root) = prepareCompose(accent)
        bindThread(root, longMaquetteMessages(), accent)
        layout(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val longAdapter = list.adapter as SessionThreadScreenshotAdapter
        val inPos = (0 until longAdapter.itemCount).first { pos ->
            longAdapter.getItemViewType(pos) == SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN
        }
        val inRow = measureBoundRow(list, longAdapter, inPos)
        SessionRowRightMarginAssert.assertContentColumnWithinMargin(inRow, "long reçu")
        assertTrue(inRow.findViewById<TextView>(R.id.sessionRowBody).lineCount >= 2)
        val outPos = (0 until longAdapter.itemCount).last { pos ->
            longAdapter.getItemViewType(pos) == SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_OUT
        }
        val outRow = measureBoundRow(list, longAdapter, outPos)
        SessionRowRightMarginAssert.assertContentColumnWithinMargin(outRow, "long envoyé")
        assertTrue(outRow.findViewById<TextView>(R.id.sessionRowBody).lineCount >= 2)
        saveFull(root, "compose_thread_long_messages.png")
    }

    private fun longMaquetteMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val now = System.currentTimeMillis()
        val incoming =
            "Bonjour, pour finaliser sur bnb-dinan.fr merci de confirmer avec le code reçu par SMS. " +
                "Le propriétaire de la Boutique Maquette pourra vous accueillir dès que c'est validé côté serveur."
        val outgoing =
            "Merci, je viens de saisir le code sur bnb-dinan.fr et j'ai bien reçu la confirmation par mail. " +
                "Je serai sur place en fin d'après-midi si vous avez besoin d'un échange supplémentaire."
        return listOf(
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 85_201L,
                dateMillis = now - 120_000,
                incoming = true,
                text = incoming,
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 85_202L,
                dateMillis = now - 60_000,
                incoming = false,
                text = outgoing,
            ),
        )
    }

    private fun boutiqueMaquetteMessages() = listOf(
        fakeIncoming(
            85_001L,
            System.currentTimeMillis() - 180_000,
            "847291 est votre code de vérification Boutique",
            "847291",
        ),
        fakeIncoming(
            85_002L,
            System.currentTimeMillis() - 90_000,
            "Your OTP is 562814",
            "562814",
        ),
        fakeIncoming(
            85_003L,
            System.currentTimeMillis() - 30_000,
            "G-918273 est votre code de validation",
            "918273",
        ),
    )

    private fun shortMaquetteMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val now = System.currentTimeMillis()
        return listOf(
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 85_101L,
                dateMillis = now - 120_000,
                incoming = true,
                text = "Bonjour, la chambre maquette sur bnb-dinan.fr est prête.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 85_102L,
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
        ThreadSessionAxisLineDecoration(activity.resources).also { decoration ->
            decoration.setThreadAccent(accent, night = false)
            list.addItemDecoration(decoration)
        }
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
        return activity to root
    }

    private fun bindThread(
        root: ConstraintLayout,
        messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
        accent: Int,
    ) {
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            messages,
            nowMillis = messages.maxOf { it.dateMillis },
            peerDisplayName = "Boutique Maquette",
            threadAccent = accent,
        )
        list.adapter = adapter
        ComposeThreadDockSnap.snapNow(list)
        ShadowLooper.idleMainLooper()
    }

    private fun measureBoundRow(
        list: RecyclerView,
        adapter: SessionThreadScreenshotAdapter,
        position: Int,
    ): View {
        val viewType = adapter.getItemViewType(position)
        val holder = adapter.createViewHolder(list, viewType)
        SessionRowListLayout.attachRecyclerContentWidth(holder.itemView, list)
        adapter.onBindViewHolder(holder, position)
        SessionRowListLayout.applyMessageRowWidth(holder.itemView)
        val w = SessionRowListLayout.recyclerContentWidth(list).takeIf { it > 0 } ?: W
        holder.itemView.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        holder.itemView.layout(0, 0, holder.itemView.measuredWidth, holder.itemView.measuredHeight)
        return holder.itemView
    }

    private fun layout(root: View) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)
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