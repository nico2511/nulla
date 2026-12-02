/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Rect
import android.view.View
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

/** Mesures et asserts sur la capture réelle (RecyclerView + compose). */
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

    fun assertSansReponseFullyAboveDock(messageList: RecyclerView, dockTopPx: Int) {
        val row = findSansReponseRow(messageList)
        assertNotNull("rangée sans réponse absente en bas de liste", row)
        val label = row!!.findViewById<TextView>(R.id.sansReponseWait)
        assertNotNull("texte sans réponse absent", label)
        val r = Rect()
        assertTrue("sans réponse sans rect", label.getGlobalVisibleRect(r) && r.height() > 0)
        assertTrue("sans réponse bottom=${r.bottom} ≥ dock top=$dockTopPx", r.bottom <= dockTopPx)
        val layout = label.layout
        assertNotNull("layout sans réponse absent", layout)
        assertTrue("sans réponse ellipsé", layout!!.getEllipsisCount(0) == 0)
    }

    fun formatDockAndLastLineMeasures(contentRoot: ConstraintLayout, messageList: RecyclerView): String {
        val send = contentRoot.findViewById<View>(R.id.send)
        val tray = contentRoot.findViewById<View>(R.id.composeInputTray)
        val dockTop = minOf(send.top, tray.top)
        val row = findSansReponseRow(messageList)
        val label = row?.findViewById<TextView>(R.id.sansReponseWait)
        val lastBottom = Rect().also { label?.getGlobalVisibleRect(it) }.bottom
        return buildString {
            appendLine("dock_tray_top_px=$dockTop")
            appendLine("send_top_px=${send.top}")
            appendLine("message_list_padding_bottom_px=${messageList.paddingBottom}")
            appendLine("last_sans_reponse_bottom_px=$lastBottom")
            appendLine("frame_height_px=${contentRoot.height}")
        }
    }

    fun assertComposeDockVisibleInCapture(contentRoot: ConstraintLayout, screenHeightPx: Int) {
        val tray = contentRoot.findViewById<View>(R.id.composeInputTray)
        val send = contentRoot.findViewById<View>(R.id.send)
        val attach = contentRoot.findViewById<View>(R.id.attach)
        val message = contentRoot.findViewById<View>(R.id.message)
        assertTrue("composeInputTray invisible", tray.visibility == View.VISIBLE)
        assertTrue("send invisible", send.visibility == View.VISIBLE)
        assertTrue("composeInputTray.top=${tray.top} ≥ $screenHeightPx", tray.top < screenHeightPx)
        assertTrue("send.top=${send.top} ≥ $screenHeightPx", send.top < screenHeightPx)
        assertTrue("attach.top=${attach.top} ≥ $screenHeightPx", attach.top < screenHeightPx)
        assertTrue("champ message absent du dock", message.visibility == View.VISIBLE && message.top < screenHeightPx)
        val dockRect = Rect()
        assertTrue("send hors écran", send.getGlobalVisibleRect(dockRect) && dockRect.width() > 0)
    }

    fun contentMaxRightInScreen(messageList: RecyclerView, screenWidthPx: Int): Int {
        val list = Rect()
        messageList.getGlobalVisibleRect(list)
        val margin = messageList.resources.getDimensionPixelSize(R.dimen.thread_session_screen_margin_end)
        val padEnd = messageList.paddingRight
        return minOf(screenWidthPx - margin, list.right - padEnd)
    }

    fun assertVisibleSessionContentWithinScreen(messageList: RecyclerView, screenWidthPx: Int) {
        val maxRight = contentMaxRightInScreen(messageList, screenWidthPx)
        val failures = mutableListOf<String>()
        val interestIds = setOf(
            R.id.sessionRowBody,
            R.id.sessionQuoteExcerpt,
            R.id.sessionVcardAdd,
            R.id.sessionDetectedAdd,
            R.id.duration,
            R.id.sessionMosaicRoot,
            R.id.sessionVcardRoot,
            R.id.sessionDetectedRoot,
            R.id.sessionAudioRoot,
            R.id.silenceLabel,
            R.id.sansReponseWait,
            R.id.sessionTitle,
        )
        for (i in 0 until messageList.childCount) {
            val row = messageList.getChildAt(i)
            if (row.visibility != View.VISIBLE) continue
            val rowRect = Rect()
            row.getGlobalVisibleRect(rowRect)
            if (rowRect.right > maxRight) {
                failures += "row$i right=${rowRect.right} > $maxRight"
            }
            collectViewsWithIds(row, interestIds) { view ->
                val r = Rect()
                if (!view.getGlobalVisibleRect(r) || r.isEmpty) return@collectViewsWithIds
                if (r.right > maxRight) {
                    failures += "${view.resources.getResourceEntryName(view.id)} right=${r.right} > $maxRight"
                }
                if (view is TextView && view.text.isNotBlank()) {
                    val layout = view.layout ?: return@collectViewsWithIds
                    val inner = view.width - view.paddingLeft - view.paddingRight
                    if (inner <= 0) return@collectViewsWithIds
                    for (line in 0 until layout.lineCount) {
                        if (layout.getEllipsisCount(line) > 0) {
                            failures += "ellipsis ${view.resources.getResourceEntryName(view.id)} «${view.text.take(20)}»"
                        }
                        val slack = 4f * view.resources.displayMetrics.density
                        if (layout.getLineWidth(line) > inner + slack) {
                            failures += "clip ${view.resources.getResourceEntryName(view.id)} line=$line w=${layout.getLineWidth(line)} inner=$inner"
                        }
                    }
                }
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    fun measureMosaicAndVcardAddGlobalRight(messageList: RecyclerView, screenRoot: View): Map<String, Int> {
        val out = mutableMapOf<String, Int>()
        for (i in 0 until messageList.childCount) {
            val child = messageList.getChildAt(i)
            val mosaicHost = child.findViewById<View>(R.id.sessionMosaicHost)
            if (mosaicHost?.visibility == View.VISIBLE) {
                val r = Rect()
                mosaicHost.getGlobalVisibleRect(r)
                out["mosaic_right_px"] = r.right
            }
            val add = child.findViewById<View>(R.id.sessionVcardAdd)
                ?: child.findViewById<View>(R.id.sessionVcardHost)?.findViewById(R.id.sessionVcardAdd)
            if (add?.visibility == View.VISIBLE) {
                val r = Rect()
                add.getGlobalVisibleRect(r)
                out["vcard_add_right_px"] = r.right
            }
            val detectedAdd = child.findViewById<View>(R.id.sessionDetectedAdd)
            if (detectedAdd?.visibility == View.VISIBLE) {
                val r = Rect()
                detectedAdd.getGlobalVisibleRect(r)
                out["detected_add_right_px"] = r.right
            }
        }
        if (out["vcard_add_right_px"] == null) {
            measureVcardAddGlobalRightForRowText(messageList, "Je t'envoie ses coordonnées.")?.let {
                out["vcard_add_right_px"] = it
            }
        }
        return out
    }

    fun assertMosaicVisible(messageList: RecyclerView) {
        for (i in 0 until messageList.childCount) {
            val child = messageList.getChildAt(i)
            val body = child.findViewById<TextView>(R.id.sessionRowBody)
            if (body?.text?.contains("mosaïque", ignoreCase = true) == true) {
                val mosaic = child.findViewById<View>(R.id.sessionMosaicHost)
                assertTrue("mosaïque attendue visible", mosaic?.visibility == View.VISIBLE)
                return
            }
        }
        assertTrue("message mosaïque non visible dans la liste", false)
    }

    fun assertVcardAddVisibleWhenRowPresent(messageList: RecyclerView, rowText: String) {
        val row = findRowWithText(messageList, rowText)
        if (row == null) return
        val host = row.findViewById<View>(R.id.sessionVcardHost)
        if (host?.visibility != View.VISIBLE) return
        val add = row.findViewById<View>(R.id.sessionVcardAdd)
            ?: host.findViewById(R.id.sessionVcardAdd)
        assertNotNull("bouton Ajouter absent sur la rangée vCard visible", add)
        assertTrue("bouton Ajouter non visible", add!!.visibility == View.VISIBLE)
        val r = Rect()
        assertTrue("Ajouter sans rect global", add.getGlobalVisibleRect(r) && r.width() > 0)
        assertTrue("libellé tronqué : «${(add as TextView).text}»", add.text == add.resources.getString(R.string.thread_vcard_add))
    }

    fun measureVcardAddGlobalRightForRowText(messageList: RecyclerView, rowText: String): Int? {
        val row = findRowWithText(messageList, rowText) ?: return null
        val add = row.findViewById<View>(R.id.sessionVcardAdd)
            ?: row.findViewById<View>(R.id.sessionVcardHost)?.findViewById(R.id.sessionVcardAdd)
            ?: return null
        val r = Rect()
        return if (add.getGlobalVisibleRect(r)) r.right else null
    }

    private fun collectViewsWithIds(root: View, ids: Set<Int>, visit: (View) -> Unit) {
        if (root.visibility != View.VISIBLE) return
        if (root.id in ids) visit(root)
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) {
                collectViewsWithIds(root.getChildAt(i), ids, visit)
            }
        }
    }

    private fun findSansReponseRow(list: RecyclerView): View? {
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            if (child.findViewById<View>(R.id.sansReponseWait) != null) return child
        }
        return null
    }

    private fun findRowWithText(list: RecyclerView, text: String): View? {
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            val body = child.findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.text?.contains(text) == true) return child
        }
        return null
    }
}