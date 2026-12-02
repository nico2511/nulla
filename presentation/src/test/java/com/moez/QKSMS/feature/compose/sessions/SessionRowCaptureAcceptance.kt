/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

/** Mesures sur les enfants réels du RecyclerView (sans re-layout). */
object SessionRowCaptureAcceptance {

    fun assertVcardCoordonneesRowColumn(messageList: RecyclerView, minColPx: Int) {
        val row = findRowWithText(messageList, "Je t'envoie ses coordonnées.")
        assertNotNull("rangée vCard absente de la capture visible", row)
        val colL = SessionRowLayoutMetrics.contentColumnLeftInRow(row!!)
        assertTrue("colL=$colL attendu ≥ $minColPx (vue capture réelle)", colL >= minColPx - 2)
    }

    fun assertMosaicVisible(messageList: RecyclerView) {
        for (i in 0 until messageList.childCount) {
            val child = messageList.getChildAt(i)
            val body = child.findViewById<TextView>(R.id.sessionRowBody)
            if (body?.text?.contains("mosaïque", ignoreCase = true) == true) {
                val mosaic = child.findViewById<android.view.View>(R.id.sessionMosaicHost)
                assertTrue("mosaïque attendue visible", mosaic?.visibility == android.view.View.VISIBLE)
                return
            }
        }
        assertTrue("message mosaïque non visible dans la liste", false)
    }

    private fun findRowWithText(list: RecyclerView, text: String): android.view.View? {
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            val body = child.findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.text?.contains(text) == true) return child
        }
        return null
    }
}