/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.util

import android.app.Application
import android.content.Context
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.FossStyleEnforcement
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Même persistance que le sélecteur ([ConversationThemePicker] / [ThemePickerPresenter]).
 * Échouait avant 0.2.87 quand seul `theme_$recipientId` était écrit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = Application::class, manifest = Config.NONE)
class ConversationThemePickerIntegrationTest {

    private val threadId = 87_001L
    private val recipientId = 87_101L

    private fun freshPrefs(): Preferences {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "theme_picker_int_${System.nanoTime()}"
        val shared = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        return Preferences(context, RxSharedPreferences.create(shared), shared)
    }

    @Test
    fun legacyRecipientOnlyKey_doesNotPaintThread() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = freshPrefs()
        val colors = Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
        prefs.theme(recipientId).set(AccentPresets.COBALT)
        assertFalse(prefs.hasThreadTheme(threadId))
        assertEquals(colors.threadRamsAccent(0), colors.threadRamsAccent(threadId))
    }

    @Test
    fun pickerPersist_setsThreadTheme_andThreadRamsAccentDiffersFromGlobal() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = freshPrefs()
        ConversationThemePicker.persistAccent(prefs, recipientId, threadId, AccentPresets.COBALT)
        assertTrue(prefs.hasThreadTheme(threadId))
        val colors = Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
        val expected = colors.threadRamsAccent(threadId)
        assertNotEquals(colors.threadRamsAccent(0), expected)
        assertEquals(AccentPresets.COBALT, colors.accentForThread(threadId))
    }
}