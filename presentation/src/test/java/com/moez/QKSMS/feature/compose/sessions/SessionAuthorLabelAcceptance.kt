/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Rect
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

object SessionAuthorLabelAcceptance {

    fun findVisibleAuthorLabel(messageList: RecyclerView, textHint: String? = null): TextView? {
        for (i in 0 until messageList.childCount) {
            val row = messageList.getChildAt(i)
            val label = row.findViewById<TextView>(R.id.sessionAuthorLabel) ?: continue
            if (label.visibility != View.VISIBLE) continue
            if (label.height <= 0 || label.text.isNullOrBlank()) continue
            if (textHint != null && !label.text.toString().contains(textHint, ignoreCase = true)) continue
            val r = Rect()
            if (!label.getGlobalVisibleRect(r) || r.height() <= 0) continue
            return label
        }
        return null
    }

    fun assertAuthorLabelVisibleInCapture(messageList: RecyclerView, textHint: String? = null) {
        val label = findVisibleAuthorLabel(messageList, textHint)
        assertNotNull("libellé auteur absent ou non dessiné", label)
        assertTrue("libellé auteur hauteur=${label!!.height}", label.height > 0)
        val paintRect = Rect()
        assertTrue(
            "libellé auteur non visible dans la capture",
            label.getGlobalVisibleRect(paintRect) && paintRect.height() > 0,
        )
    }
}