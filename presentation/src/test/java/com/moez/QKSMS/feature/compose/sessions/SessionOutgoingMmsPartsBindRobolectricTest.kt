/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.app.Activity
import android.content.Context
import android.provider.Telephony
import com.f2prateek.rx.preferences2.RxSharedPreferences
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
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
import dev.octoshrimpy.quik.feature.compose.part.VCardBinder
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import dev.octoshrimpy.quik.feature.compose.part.PartsAdapter
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.billing.FossStyleEnforcement
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import dev.octoshrimpy.quik.model.MmsPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class SessionOutgoingMmsPartsBindRobolectricTest {

    private lateinit var activity: Activity
  private lateinit var partsAdapter: PartsAdapter

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        dev.octoshrimpy.quik.injection.AppComponentManager.init(app)
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val colors = testColors(activity)
        partsAdapter = PartsAdapter(
            colors,
            FileBinder(colors, activity),
            ImageBinder(colors, activity),
            AudioBinder(colors, activity),
            VCardBinder(colors, activity),
        )
        partsAdapter.theme = colors.theme()
    }

    @Test
    fun sessionRow_outgoingMmsImage_partAdapterBinds_withoutClassicBubbleBinding() {
        assertTrue(ThreadChrome.SESSIONS_LAYOUT)
        val message = outgoingMmsPhoto(statusBox = Telephony.Mms.MESSAGE_BOX_OUTBOX)
        val row = LayoutInflater.from(activity).inflate(R.layout.thread_session_message_row, null, false)
        SessionRowListLayout.applyMessageRowWidth(row)
        prepareSessionMmsRow(row, message, isOutgoing = true, caption = "La terrasse ce soir.")

        val holder = QkViewHolder(row)
        partsAdapter.setData(message, null, null, holder, null)
        assertEquals(1, partsAdapter.itemCount)

        val partsRv = row.findViewById<RecyclerView>(R.id.sessionParts)
        partsRv.layoutManager = LinearLayoutManager(activity)
        partsRv.adapter = partsAdapter
        partsAdapter.notifyDataSetChanged()
        ShadowLooper.idleMainLooper()
        partsRv.measure(
            View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        partsRv.layout(0, 0, partsRv.measuredWidth, partsRv.measuredHeight)

        assertTrue(row.findViewById<View>(R.id.sessionAttachments).visibility == View.VISIBLE)
        val child = partsRv.getChildAt(0)
        assertTrue(child != null && child.visibility == View.VISIBLE)
        val density = activity.resources.displayMetrics.density
        val expectedW = (104f * density).toInt()
        val expectedH = (74f * density).toInt()
        child.measure(
            View.MeasureSpec.makeMeasureSpec(expectedW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(expectedH, View.MeasureSpec.EXACTLY),
        )
        assertEquals(expectedW, child.measuredWidth)
        assertEquals(expectedH, child.measuredHeight)
    }

    @Test
    fun sessionRow_outgoingMmsImage_sendingThenSent_bothShowThumbnail() {
        for (box in listOf(Telephony.Mms.MESSAGE_BOX_OUTBOX, Telephony.Mms.MESSAGE_BOX_SENT)) {
            val message = outgoingMmsPhoto(statusBox = box)
            val row = LayoutInflater.from(activity).inflate(R.layout.thread_session_message_row, null, false)
            prepareSessionMmsRow(row, message, isOutgoing = true, caption = "")
            val holder = QkViewHolder(row)
            partsAdapter.setData(message, null, null, holder, null)
            assertEquals("box=$box", 1, partsAdapter.itemCount)
        }
    }

    @Test
    fun sessionRow_incomingMmsImage_forComparison() {
        val message = incomingMmsPhoto()
        val row = LayoutInflater.from(activity).inflate(R.layout.thread_session_message_row, null, false)
        prepareSessionMmsRow(row, message, isOutgoing = false, caption = "Voici la mosaïque.")
        val holder = QkViewHolder(row)
        partsAdapter.setData(message, null, null, holder, null)
        assertEquals(1, partsAdapter.itemCount)
    }

    private fun prepareSessionMmsRow(
        row: View,
        message: Message,
        isOutgoing: Boolean,
        caption: String,
    ) {
        val chrome = ThreadSessionEngine.MessageChrome(
            marginLabel = if (isOutgoing) "18:04" else "18:02",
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
        val author = if (isOutgoing) {
            activity.getString(R.string.thread_author_you)
        } else {
            "Camille Roux"
        }
        SessionMessageRowBinder.bindAuthorLabel(row, author, show = true)
        val body = row.findViewById<TextView>(R.id.sessionRowBody)
        SessionMessageRowBinder.styleBody(body, isOutgoing)
        body.text = caption
        body.setVisible(caption.isNotBlank())
        SessionMessageRowBinder.bindAttachmentsVisible(row, true)
        row.findViewById<View>(R.id.sessionMosaicHost).setVisible(false)
    }

    private fun outgoingMmsPhoto(statusBox: Int): Message {
        return Message().apply {
            id = 42_072_001
            threadId = 7
            type = Message.TYPE_MMS
            boxId = statusBox
            date = System.currentTimeMillis()
            parts.add(imagePart(id = 9001))
        }
    }

    private fun incomingMmsPhoto(): Message {
        return Message().apply {
            id = 42_072_002
            threadId = 7
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            address = "+33612345678"
            date = System.currentTimeMillis()
            parts.add(imagePart(id = 9002))
        }
    }

    private fun imagePart(id: Long): MmsPart = MmsPart().apply {
        this.id = id
        messageId = 0
        type = "image/jpeg"
        name = "maquette.jpg"
    }

    private fun testColors(context: Context): Colors {
        val sharedPrefs = context.getSharedPreferences("mms_bind_test", Context.MODE_PRIVATE)
        val rxPrefs = RxSharedPreferences.create(sharedPrefs)
        val prefs = Preferences(context, rxPrefs, sharedPrefs)
        return Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
    }
}