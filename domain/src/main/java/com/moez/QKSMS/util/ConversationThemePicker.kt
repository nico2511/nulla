/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.util

import com.f2prateek.rx.preferences2.Preference

/** Même cible de persistance que [dev.octoshrimpy.quik.feature.themepicker.ThemePickerPresenter]. */
object ConversationThemePicker {

    fun accentPreference(prefs: Preferences, recipientId: Long, conversationThreadId: Long): Preference<Int> =
        if (conversationThreadId != 0L) {
            prefs.threadTheme(conversationThreadId)
        } else {
            prefs.theme(recipientId)
        }

    fun migrateRecipientAccentIfNeeded(prefs: Preferences, recipientId: Long, conversationThreadId: Long) {
        if (conversationThreadId == 0L || prefs.hasThreadTheme(conversationThreadId)) return
        if (recipientId == 0L) return
        val legacy = prefs.theme(recipientId)
        if (legacy.isSet) {
            prefs.threadTheme(conversationThreadId).set(legacy.get())
        }
    }

    fun persistAccent(prefs: Preferences, recipientId: Long, conversationThreadId: Long, color: Int) {
        migrateRecipientAccentIfNeeded(prefs, recipientId, conversationThreadId)
        accentPreference(prefs, recipientId, conversationThreadId).set(color)
    }
}