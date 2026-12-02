/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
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

    fun maxContentRightInScreenPx(screenWidthPx: Int, resources: android.content.res.Resources): Int {
        val margin = resources.getDimensionPixelSize(R.dimen.thread_session_screen_margin_end)
        return screenWidthPx - margin
    }

    fun measureMosaicAndVcardAddRightInScreen(messageList: RecyclerView): Map<String, Int> {
        val out = mutableMapOf<String, Int>()
        for (i in 0 until messageList.childCount) {
            val child = messageList.getChildAt(i)
            val base = messageList.left + child.left
            val mosaicHost = child.findViewById<View>(R.id.sessionMosaicHost)
            if (mosaicHost?.visibility == android.view.View.VISIBLE) {
                val mosaicRoot = mosaicHost.findViewById<View>(R.id.sessionMosaicRoot) ?: mosaicHost
                out["mosaic_right_px"] = base + mosaicRoot.right
            }
            val add = child.findViewById<View>(R.id.sessionVcardAdd)
                ?: child.findViewById<View>(R.id.sessionVcardHost)?.findViewById(R.id.sessionVcardAdd)
            if (add?.visibility == android.view.View.VISIBLE) {
                out["vcard_add_right_px"] = base + add.right
            }
        }
        return out
    }

    fun assertMosaicAndVcardWithinScreenEdge(messageList: RecyclerView, screenWidthPx: Int) {
        val maxRight = maxContentRightInScreenPx(screenWidthPx, messageList.resources)
        val measured = measureMosaicAndVcardAddRightInScreen(messageList)
        measured["mosaic_right_px"]?.let { right ->
            assertTrue("mosaïque right=$right > max $maxRight", right <= maxRight)
        }
        measured["vcard_add_right_px"]?.let { right ->
            assertTrue("Ajouter right=$right > max $maxRight", right <= maxRight)
        }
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

    fun measureVcardAddRightForRowText(messageList: RecyclerView, rowText: String): Int? {
        val row = findRowWithText(messageList, rowText) ?: return null
        val add = row.findViewById<View>(R.id.sessionVcardAdd)
            ?: row.findViewById<View>(R.id.sessionVcardHost)?.findViewById(R.id.sessionVcardAdd)
            ?: return null
        return messageList.left + row.left + add.right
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