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
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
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
class Compose084AcceptanceScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.84").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.84").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun maquetteOtpThread_copyPillVisible() {
        val paper = 0xFFECEBE6.toInt()
        val accent = accentReadableOnPaper(AccentPresets.SIGNAL, paper)
        val (_, root) = prepareCompose(accent)
        bindThread(root, boutiqueMaquetteMessages(), accent)
        layout(root)
        val list = root.findViewById<RecyclerView>(R.id.messageList)
        val adapter = list.adapter as SessionThreadScreenshotAdapter
        val cardHost = bindFirstOtpRow(list, adapter)
        assertEquals(View.VISIBLE, cardHost.visibility)
        assertEquals(
            root.context.getString(R.string.thread_detected_copy),
            cardHost.findViewById<TextView>(R.id.sessionDetectedAdd).text.toString(),
        )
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
        saveFull(defaultRoot, "compose_thread_accent_default.png")

        val (_, customRoot) = prepareCompose(customAccent)
        bindThread(customRoot, shortMaquetteMessages(), customAccent)
        layout(customRoot)
        val avatarBg = customRoot.findViewById<View>(R.id.toolbarAvatar).backgroundTintList?.defaultColor
        assertEquals(customAccent, avatarBg)
        saveFull(customRoot, "compose_thread_accent_custom_blue.png")
    }

    private fun boutiqueMaquetteMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val now = System.currentTimeMillis()
        return listOf(
            fakeIncoming(
                84_001L,
                now - 180_000,
                "847291 est votre code de vérification Boutique",
                "847291",
            ),
            fakeIncoming(
                84_002L,
                now - 90_000,
                "Your OTP is 562814",
                "562814",
            ),
            fakeIncoming(
                84_003L,
                now - 30_000,
                "G-918273 est votre code de validation",
                "918273",
            ),
        )
    }

    private fun shortMaquetteMessages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val now = System.currentTimeMillis()
        return listOf(
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 84_101L,
                dateMillis = now - 120_000,
                incoming = true,
                text = "Bonjour, la chambre maquette sur bnb-dinan.fr est prête.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                id = 84_102L,
                dateMillis = now - 60_000,
                incoming = false,
                text = "Parfait, merci !",
            ),
        )
    }

    private fun fakeIncoming(
        id: Long,
        date: Long,
        text: String,
        code: String,
    ) = SessionThreadScreenshotAdapter.SessionFakeMessage(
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
        val decoration = ThreadSessionAxisLineDecoration(activity.resources)
        decoration.setThreadAccent(accent, night = false)
        list.addItemDecoration(decoration)
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
        return activity to root
    }

    private fun bindThread(
        root: ConstraintLayout,
        messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
        accent: Int,
    ) {
        val adapter = SessionThreadScreenshotAdapter(
            root.context,
            DateFormatter(root.context),
            messages,
            nowMillis = messages.maxOf { it.dateMillis },
            peerDisplayName = "Boutique Maquette",
            threadAccent = accent,
        )
        root.findViewById<RecyclerView>(R.id.messageList).adapter = adapter
        ComposeThreadDockSnap.snapNow(root.findViewById(R.id.messageList))
        ShadowLooper.idleMainLooper()
    }

    private fun bindFirstOtpRow(list: RecyclerView, adapter: SessionThreadScreenshotAdapter): View {
        val position = (adapter.itemCount - 1 downTo 0).first {
            adapter.getItemViewType(it) == SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN
        }
        val holder = adapter.createViewHolder(list, SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN)
        adapter.onBindViewHolder(holder, position)
        val host = holder.itemView.findViewById<View>(R.id.sessionDetectedCardHost)
        check(host.visibility == View.VISIBLE) { "Pastille OTP attendue sur la rangée entrante" }
        return host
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
        val md5 = MessageDigest.getInstance("MD5")
            .digest(File(repoDir, name).readBytes())
            .joinToString("") { "%02x".format(it) }
        File(repoDir, "$name.md5").writeText(md5)
        File(storeDir, "$name.md5").writeText(md5)
    }
}