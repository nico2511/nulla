/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.app.Application
import android.content.Intent
import android.provider.CalendarContract
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.feature.compose.ConversationMemoryBinder
import dev.octoshrimpy.quik.feature.compose.ThreadDetectedCardBinder
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE, application = Application::class)
class SessionDetectedAppointmentAdd110Test {

    private fun themedContext() =
        ContextThemeWrapper(ApplicationProvider.getApplicationContext(), R.style.AppTheme)

    @Test
    fun appointmentAddButton_startsCalendarInsertWithResolvedWednesdayAtFour() {
        val context = themedContext()
        val app = ApplicationProvider.getApplicationContext<Application>()
        val reference = Calendar.getInstance(Locale.FRANCE).apply {
            set(2026, Calendar.DECEMBER, 2, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val message = "On se retrouve mercredi à 4h au café avec Julien"
        val entity = OnDeviceFrenchRules.detect(message, reference).first { it.kind == Kind.APPOINTMENT }
        val card = requireNotNull(OnDeviceDetectionEngine.threadCard(42L, listOf(entity)))
        val binder = ThreadDetectedCardBinder(context, ConversationMemoryBinder(context))
        val host = LayoutInflater.from(context).inflate(R.layout.thread_session_detected_compact, null)
        SessionDetectedCompact.bind(host, card) { action, c, payload ->
            binder.performAction(action, c, payload)
        }
        host.findViewById<View>(R.id.sessionDetectedAdd).performClick()
        val started = shadowOf(app).nextStartedActivity
        assertNotNull(started)
        assertEquals(Intent.ACTION_INSERT, started!!.action)
        assertEquals(CalendarContract.Events.CONTENT_URI, started.data)
        val begin = started.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, -1L)
        val end = started.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, -1L)
        assertEquals(entity.calendarStartMillis, begin)
        assertEquals(begin + 60 * 60 * 1000, end)
        val title = started.getStringExtra(CalendarContract.Events.TITLE)
        assertEquals(entity.calendarTitle, title)
        val expectedCal = Calendar.getInstance(Locale.FRANCE).apply { timeInMillis = begin }
        assertEquals(Calendar.WEDNESDAY, expectedCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(4, expectedCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, expectedCal.get(Calendar.MINUTE))
    }

    @Test
    fun addressCard_itineraryButton_startsMapsIntent() {
        val context = themedContext()
        val app = ApplicationProvider.getApplicationContext<Application>()
        val entity = OnDeviceFrenchRules.detect("Retrouvez-nous 12 rue de la Paix 75002 Paris")
            .first { it.kind == Kind.ADDRESS }
        val card = requireNotNull(OnDeviceDetectionEngine.threadCard(8L, listOf(entity)))
        val binder = ThreadDetectedCardBinder(context, ConversationMemoryBinder(context))
        val host = LayoutInflater.from(context).inflate(R.layout.thread_session_detected_compact, null)
        SessionDetectedCompact.bind(host, card) { action, c, payload ->
            binder.performAction(action, c, payload)
        }
        host.findViewById<View>(R.id.sessionDetectedAdd).performClick()
        val started = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started!!.action)
        assertEquals("geo", started.data!!.scheme)
    }
}