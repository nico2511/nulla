/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.graphics.Bitmap
import com.f2prateek.rx.preferences2.RxSharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import dev.octoshrimpy.quik.common.widget.BubbleImageView
import android.provider.Telephony
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.base.QkViewHolder
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.feature.compose.part.AudioBinder
import dev.octoshrimpy.quik.feature.compose.part.FileBinder
import dev.octoshrimpy.quik.feature.compose.part.ImageBinder
import dev.octoshrimpy.quik.feature.compose.part.PartsAdapter
import dev.octoshrimpy.quik.feature.compose.part.VCardBinder
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import dev.octoshrimpy.quik.billing.FossStyleEnforcement
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class SessionOutgoingMmsPartsScreenshotTest {

    companion object {
        private const val SCREEN_W = 1080
        val artifactDir: File = File("/opt/cursor/artifacts/0.2.72").apply { mkdirs() }
    }

    private lateinit var activity: AppCompatActivity

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            dev.octoshrimpy.quik.injection.appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
        activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        applyCaptureDensity(activity.resources.displayMetrics)
    }

  private fun applyCaptureDensity(dm: android.util.DisplayMetrics) {
        dm.density = SCREEN_W / 412f
        dm.densityDpi = (dm.density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
        dm.scaledDensity = dm.density
        dm.widthPixels = SCREEN_W
    }

    @Test
    fun capture_outgoingAndIncomingMmsPhotoParts_visibleInSessionRow() {
        val colors = testColors(activity)
        fun newPartsAdapter() = PartsAdapter(
            colors,
            FileBinder(colors, activity),
            ImageBinder(colors, activity),
            AudioBinder(colors, activity),
            VCardBinder(colors, activity),
        ).apply { theme = colors.theme() }

        val stack = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F3EE"))
        }

        val incoming = bindMmsRow(
            newPartsAdapter(),
            incomingMms(),
            isOutgoing = false,
            caption = "Je t'envoie la terrasse.",
        )
        val outgoing = bindMmsRow(
            newPartsAdapter(),
            outgoingMms(Telephony.Mms.MESSAGE_BOX_SENT),
            isOutgoing = true,
            caption = "",
        )

        paintMmsThumbnail(incoming, startColor = Color.parseColor("#2E7D6B"), endColor = Color.parseColor("#8FD6C3"))
        paintMmsThumbnail(outgoing, startColor = Color.parseColor("#C45C26"), endColor = Color.parseColor("#F2B56B"))

        stack.addView(incoming)
        stack.addView(outgoing)

        val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        stack.measure(wSpec, hSpec)
        stack.layout(0, 0, stack.measuredWidth, stack.measuredHeight)
        ShadowLooper.idleMainLooper()

        val metricsFile = File(artifactDir, "mms_vignette_measures_px.txt")
        val density = activity.resources.displayMetrics.density
        val expectedW = (104f * density).toInt()
        val expectedH = (74f * density).toInt()
        val partChild = outgoing.findViewById<RecyclerView>(R.id.sessionParts).getChildAt(0)
        metricsFile.writeText(
            buildString {
                appendLine("density=${density}")
                appendLine("vignette_attendue=${expectedW}x${expectedH}px (104x74dp Rams)")
                appendLine("sortant_part_enfant=${partChild?.measuredWidth}x${partChild?.measuredHeight}px")
                appendLine("entrant_part_enfant=" +
                    incoming.findViewById<RecyclerView>(R.id.sessionParts).getChildAt(0)?.let {
                        "${it.measuredWidth}x${it.measuredHeight}"
                    })
            },
        )

        assertNotNull(partChild)
        assertTrue(kotlin.math.abs(partChild!!.measuredWidth - expectedW) <= 2)
        assertTrue(kotlin.math.abs(partChild.measuredHeight - expectedH) <= 2)

        val bmp = Bitmap.createBitmap(stack.measuredWidth, stack.measuredHeight, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply { stack.draw(this) }
        val png = File(artifactDir, "conversation_mms_outgoing_incoming.png")
        FileOutputStream(png).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val repoArtifact = File("/agent/repos/nulla/artifacts/0.2.72/conversation_mms_outgoing_incoming.png")
        repoArtifact.parentFile?.mkdirs()
        png.copyTo(repoArtifact, overwrite = true)
        bmp.recycle()
    }

    private fun paintMmsThumbnail(row: View, startColor: Int, endColor: Int) {
        val partsRv = row.findViewById<RecyclerView>(R.id.sessionParts)
        val child = partsRv.getChildAt(0) ?: return
        val thumb = child.findViewById<BubbleImageView>(R.id.thumbnail) ?: return
        val w = thumb.measuredWidth.coerceAtLeast((104 * row.resources.displayMetrics.density).toInt())
        val h = thumb.measuredHeight.coerceAtLeast((74 * row.resources.displayMetrics.density).toInt())
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), startColor, endColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        thumb.setImageBitmap(bmp)
    }

    private fun bindMmsRow(
        partsAdapter: PartsAdapter,
        message: Message,
        isOutgoing: Boolean,
        caption: String,
    ): View {
        val row = LayoutInflater.from(activity).inflate(R.layout.thread_session_message_row, null, false)
        SessionRowListLayout.applyMessageRowWidth(row)
        val chrome = ThreadSessionEngine.MessageChrome(
            marginLabel = if (isOutgoing) "18:14" else "18:12",
            showAxisNode = true,
            axisIsMe = isOutgoing,
            showOutgoingRule = isOutgoing,
            showOutgoingShortDash = false,
            showIncomingGroupRule = !isOutgoing,
            showAuthorLabel = true,
            isFirstInSession = false,
            isLastInSession = false,
        )
        SessionMessageRowBinder.bindChromeShell(row, chrome, isOutgoing)
        val author = if (isOutgoing) activity.getString(R.string.thread_author_you) else "Camille Roux"
        SessionMessageRowBinder.bindAuthorLabel(row, author, show = true)
        val body = row.findViewById<TextView>(R.id.sessionRowBody)
        SessionMessageRowBinder.styleBody(body, isOutgoing)
        body.text = caption
        body.setVisible(caption.isNotBlank())
        SessionMessageRowBinder.bindAttachmentsVisible(row, true)
        row.findViewById<View>(R.id.sessionMosaicHost).setVisible(false)

        val holder = QkViewHolder(row)
        partsAdapter.setData(message, null, null, holder, null)
        val partsRv = row.findViewById<RecyclerView>(R.id.sessionParts)
        partsRv.layoutManager = LinearLayoutManager(activity)
        partsRv.adapter = partsAdapter
        partsAdapter.notifyDataSetChanged()
        ShadowLooper.idleMainLooper()
        partsRv.measure(
            View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        partsRv.layout(0, 0, partsRv.measuredWidth, partsRv.measuredHeight)
        return row
    }

    private fun outgoingMms(box: Int) = Message().apply {
        id = 72_001
        threadId = 1
        type = Message.TYPE_MMS
        boxId = box
        date = System.currentTimeMillis()
        parts.add(part(72001))
    }

    private fun incomingMms() = Message().apply {
        id = 72_002
        threadId = 1
        type = Message.TYPE_MMS
        boxId = Telephony.Mms.MESSAGE_BOX_INBOX
        address = "+33611112222"
        date = System.currentTimeMillis()
        parts.add(part(72002))
    }

    private fun part(id: Long) = MmsPart().apply {
        this.id = id
        type = "image/jpeg"
        name = "bnb-dinan-terrasse.jpg"
    }

    private fun testColors(context: Context): Colors {
        val sharedPrefs = context.getSharedPreferences("mms_capture_test", Context.MODE_PRIVATE)
        val rxPrefs = RxSharedPreferences.create(sharedPrefs)
        val prefs = Preferences(context, rxPrefs, sharedPrefs)
        return Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
    }
}